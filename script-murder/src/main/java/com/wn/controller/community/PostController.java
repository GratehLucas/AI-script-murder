package com.wn.controller.community;

import com.wn.entity.R;
import com.wn.service.community.PostService;
import com.wn.service.community.dto.CreatePostDTO;
import com.wn.service.community.vo.PostResp;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 帖子控制器
 */
@RestController
@RequestMapping("/community")
@RequiredArgsConstructor
@Slf4j
public class PostController {

    private final PostService postService;

    /**
     * 发布帖子
     */
    @PostMapping("/post")
    public R createPost(@RequestBody CreatePostDTO dto,
                        @RequestHeader("userId") Long userId) {
        PostResp resp = postService.createPost(userId, dto.getTitle(), dto.getContent(), dto.getImages());
        return R.success(resp);
    }

    /**
     * 获取帖子列表（分页，按时间倒序）
     */
    @GetMapping("/posts")
    public R getPosts(@RequestParam(defaultValue = "0") int page,
                      @RequestParam(defaultValue = "20") int size,
                      @RequestHeader(value = "userId", required = false) Long userId) {
        Page<PostResp> posts = postService.getPosts(page, size, userId);
        return R.success(posts);
    }

    /**
     * 删除自己的帖子
     */
    @DeleteMapping("/post/{id}")
    public R deletePost(@PathVariable Long id,
                        @RequestHeader("userId") Long userId) {
        postService.deletePost(id, userId);
        return R.SUCCESS;
    }

    /**
     * 获取帖子详情
     */
    @GetMapping("/post/{id}")
    public R getPostDetail(@PathVariable Long id,
                           @RequestHeader(value = "userId", required = false) Long userId) {
        return R.success(postService.getPostById(id, userId));
    }

    /**
     * 点赞/取消点赞
     */
    @PostMapping("/post/{id}/like")
    public R toggleLike(@PathVariable Long id,
                        @RequestHeader("userId") Long userId) {
        Map<String, Object> result = postService.toggleLike(id, userId);
        return R.success(result);
    }

    /**
     * 获取帖子评论列表（分页）
     */
    @GetMapping("/post/{id}/comments")
    public R getComments(@PathVariable Long id,
                         @RequestParam(defaultValue = "0") int page,
                         @RequestParam(defaultValue = "20") int size) {
        return R.success(postService.getComments(id, page, size));
    }

    /**
     * 添加评论
     */
    @PostMapping("/comment")
    public R addComment(@RequestParam Long postId,
                        @RequestHeader("userId") Long userId,
                        @RequestBody Map<String, String> body) {
        String content = body.get("content");
        return R.success(postService.addComment(postId, userId, content));
    }

    /**
     * 删除自己的评论
     */
    @DeleteMapping("/comment/{id}")
    public R deleteComment(@PathVariable Long id,
                           @RequestHeader("userId") Long userId) {
        postService.deleteComment(id, userId);
        return R.SUCCESS;
    }
}
