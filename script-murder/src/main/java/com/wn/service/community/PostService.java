package com.wn.service.community;

import com.wn.service.community.vo.CommentResp;
import com.wn.service.community.vo.PostResp;
import org.springframework.data.domain.Page;

import java.util.Map;

public interface PostService {

    /** 创建帖子 */
    PostResp createPost(Long userId, String title, String content, String images);

    /** 分页获取帖子列表（带当前用户点赞状态） */
    Page<PostResp> getPosts(int page, int size, Long currentUserId);

    /** 删除自己的帖子 */
    void deletePost(Long postId, Long userId);

    /** 获取单个帖子详情（带当前用户点赞状态） */
    PostResp getPostById(Long postId, Long currentUserId);

    /** 点赞/取消点赞，返回 { liked: boolean, likes: long } */
    Map<String, Object> toggleLike(Long postId, Long userId);

    /** 获取帖子评论列表（分页） */
    Page<CommentResp> getComments(Long postId, int page, int size);

    /** 添加评论 */
    CommentResp addComment(Long postId, Long userId, String content);

    /** 删除自己的评论 */
    void deleteComment(Long commentId, Long userId);
}
