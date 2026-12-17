package com.wn.service.impl.community;

import com.wn.entity.community.CommentPO;
import com.wn.entity.community.PostLikePO;
import com.wn.entity.community.PostPO;
import com.wn.entity.user.Userinfo;
import com.wn.mapper.auth.UserinfoMapper;
import com.wn.mapper.community.CommentRepository;
import com.wn.mapper.community.PostLikeRepository;
import com.wn.mapper.community.PostRepository;
import com.wn.service.community.PostService;
import com.wn.service.community.vo.CommentResp;
import com.wn.service.community.vo.PostResp;
import com.wn.service.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 帖子服务实现类
 *
 * 存储策略：
 * - MySQL：帖子、评论、点赞记录（唯一约束防重复），帖子表 likes 字段做持久化备份
 * - Redis：点赞计数用 INCR/DECR 原子操作（community:like:count:{postId}），帖子详情缓存（community:post:{id}，TTL 5分钟）
 * - 列表不缓存，直接查 DB（分页数据量小，MySQL 足够快）
 * - 管理员（userType=3）可删除任意帖子
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PostServiceImpl implements PostService {

    private final PostRepository postRepository;
    private final UserinfoMapper userinfoMapper;
    private final PostLikeRepository postLikeRepository;
    private final CommentRepository commentRepository;
    private final RedisTemplate<String, Object> redisTemplate;

    /** 帖子详情缓存前缀 */
    private static final String POST_CACHE_PREFIX = "community:post:";
    /** 点赞计数 Redis Key 前缀（原子自增/自减） */
    private static final String LIKE_COUNT_PREFIX = "community:like:count:";
    /** 详情缓存 TTL（分钟） */
    private static final long CACHE_TTL_MINUTES = 5;

    @Override
    public PostResp createPost(Long userId, String title, String content, String images) {
        if (content == null || content.isBlank()) {
            throw new BusinessException("帖子内容不能为空");
        }
        PostPO post = PostPO.builder()
                .userId(userId)
                .title(title != null ? title.trim() : null)
                .content(content.trim())
                .images(images)
                .likes(0)
                .comments(0)
                .build();
        post = postRepository.save(post);

        // 初始化 Redis 点赞计数为 0
        redisTemplate.opsForValue().set(LIKE_COUNT_PREFIX + post.getId(), 0);

        return toResp(post, false);
    }

    @Override
    public Page<PostResp> getPosts(int page, int size, Long currentUserId) {
        // 列表不缓存，直接查 DB（分页查询量小，MySQL 足够快）
        Page<PostPO> postPage = postRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size));
        return postPage.map(post -> toResp(post, isLiked(currentUserId, post.getId())));
    }

    @Override
    public void deletePost(Long postId, Long userId) {
        PostPO post = postRepository.findById(postId)
                .orElseThrow(() -> new BusinessException("帖子不存在"));

        // 只有作者和 admin（userType=3）可以删除
        Userinfo user = userinfoMapper.findById(userId).orElse(null);
        boolean isAdmin = user != null && user.getUserType() != null && user.getUserType() == 3;

        if (!post.getUserId().equals(userId) && !isAdmin) {
            throw new BusinessException("只能删除自己的帖子");
        }

        postRepository.delete(post);

        // 清理 Redis 缓存和计数
        redisTemplate.delete(POST_CACHE_PREFIX + postId);
        redisTemplate.delete(LIKE_COUNT_PREFIX + postId);
    }

    @Override
    public PostResp getPostById(Long postId, Long currentUserId) {
        String cacheKey = POST_CACHE_PREFIX + postId;

        // 尝试从缓存获取
        PostResp cached = (PostResp) redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            // 更新点赞状态（每次实时查，不缓存）
            cached.setLiked(isLiked(currentUserId, postId));
            // 从 Redis 读取最新点赞计数
            refreshLikesFromRedis(cached);
            return cached;
        }

        // 缓存未命中，查 DB
        PostPO post = postRepository.findById(postId)
                .orElseThrow(() -> new BusinessException("帖子不存在"));
        PostResp resp = toResp(post, isLiked(currentUserId, postId));

        // 尝试从 Redis 读取点赞计数；若 Redis 无此键（如重启后丢失），用 DB 值初始化
        refreshLikesFromRedis(resp);

        // 写入缓存
        redisTemplate.opsForValue().set(cacheKey, resp, CACHE_TTL_MINUTES, TimeUnit.MINUTES);

        return resp;
    }

    @Override
    @Transactional
    public Map<String, Object> toggleLike(Long postId, Long userId) {
        // 确保帖子存在
        postRepository.findById(postId)
                .orElseThrow(() -> new BusinessException("帖子不存在"));

        String countKey = LIKE_COUNT_PREFIX + postId;
        boolean liked;

        if (postLikeRepository.existsByUserIdAndPostId(userId, postId)) {
            // 取消点赞：删记录 + Redis 原子减
            postLikeRepository.findByUserIdAndPostId(userId, postId)
                    .ifPresent(postLikeRepository::delete);
            redisTemplate.opsForValue().decrement(countKey);
            liked = false;
        } else {
            // 点赞：插记录（唯一约束防重复） + Redis 原子加
            postLikeRepository.save(PostLikePO.builder()
                    .userId(userId)
                    .postId(postId)
                    .build());
            redisTemplate.opsForValue().increment(countKey);
            liked = true;
        }

        // 从 Redis 读取最新计数
        Object countObj = redisTemplate.opsForValue().get(countKey);
        long likes = countObj != null ? ((Number) countObj).longValue() : 0L;

        // 同步到 MySQL 的 likes 字段（供列表展示 + Redis 丢失时做持久化备份）
        postRepository.findById(postId).ifPresent(post -> {
            post.setLikes((int) likes);
            postRepository.save(post);
        });

        // 清除详情缓存（点赞数变了）
        redisTemplate.delete(POST_CACHE_PREFIX + postId);

        Map<String, Object> result = new HashMap<>();
        result.put("liked", liked);
        result.put("likes", likes);
        return result;
    }

    @Override
    public Page<CommentResp> getComments(Long postId, int page, int size) {
        if (!postRepository.existsById(postId)) {
            throw new BusinessException("帖子不存在");
        }
        Page<CommentPO> commentPage = commentRepository.findByPostIdOrderByCreatedAtDesc(postId, PageRequest.of(page, size));
        return commentPage.map(this::toCommentResp);
    }

    @Override
    @Transactional
    public CommentResp addComment(Long postId, Long userId, String content) {
        if (content == null || content.isBlank()) {
            throw new BusinessException("评论内容不能为空");
        }
        PostPO post = postRepository.findById(postId)
                .orElseThrow(() -> new BusinessException("帖子不存在"));

        CommentPO comment = CommentPO.builder()
                .postId(postId)
                .userId(userId)
                .content(content.trim())
                .build();
        comment = commentRepository.save(comment);

        // 更新评论计数
        post.setComments(post.getComments() + 1);
        postRepository.save(post);

        // 评论数变了，清除详情缓存
        redisTemplate.delete(POST_CACHE_PREFIX + postId);

        return toCommentResp(comment);
    }

    @Override
    @Transactional
    public void deleteComment(Long commentId, Long userId) {
        CommentPO comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new BusinessException("评论不存在"));
        if (!comment.getUserId().equals(userId)) {
            throw new BusinessException("只能删除自己的评论");
        }
        commentRepository.delete(comment);

        postRepository.findById(comment.getPostId()).ifPresent(post -> {
            post.setComments(Math.max(0, post.getComments() - 1));
            postRepository.save(post);
        });

        // 评论数变了，清除详情缓存
        redisTemplate.delete(POST_CACHE_PREFIX + comment.getPostId());
    }

    // ==================== 私有方法 ====================

    /**
     * 从 Redis 读取代点赞计数；若 Redis 中不存在（如重启后丢失），用 DB 值初始化
     */
    private void refreshLikesFromRedis(PostResp resp) {
        String countKey = LIKE_COUNT_PREFIX + resp.getId();
        Object countObj = redisTemplate.opsForValue().get(countKey);
        if (countObj != null) {
            resp.setLikes(((Number) countObj).intValue());
        } else {
            // Redis 丢失计数，用 DB 值初始化
            redisTemplate.opsForValue().set(countKey, resp.getLikes());
        }
    }

    private boolean isLiked(Long userId, Long postId) {
        return userId != null && postLikeRepository.existsByUserIdAndPostId(userId, postId);
    }

    private PostResp toResp(PostPO post, boolean liked) {
        Userinfo user = userinfoMapper.findById(post.getUserId()).orElse(null);
        return PostResp.builder()
                .id(post.getId())
                .userId(post.getUserId())
                .nickname(user != null ? user.getNickname() : "未知用户")
                .avatar(user != null ? user.getAvatar() : "")
                .title(post.getTitle())
                .content(post.getContent())
                .images(post.getImages())
                .likes(post.getLikes())
                .comments(post.getComments())
                .liked(liked)
                .createdAt(post.getCreatedAt())
                .build();
    }

    private CommentResp toCommentResp(CommentPO comment) {
        Userinfo user = userinfoMapper.findById(comment.getUserId()).orElse(null);
        return CommentResp.builder()
                .id(comment.getId())
                .userId(comment.getUserId())
                .nickname(user != null ? user.getNickname() : "未知用户")
                .avatar(user != null ? user.getAvatar() : "")
                .content(comment.getContent())
                .createdAt(comment.getCreatedAt())
                .build();
    }
}
