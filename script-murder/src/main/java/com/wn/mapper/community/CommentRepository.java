package com.wn.mapper.community;

import com.wn.entity.community.CommentPO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CommentRepository extends JpaRepository<CommentPO, Long> {

    /** 按时间倒序分页查询某篇帖子的评论 */
    Page<CommentPO> findByPostIdOrderByCreatedAtDesc(Long postId, Pageable pageable);

    /** 查询某篇帖子的评论数 */
    long countByPostId(Long postId);
}
