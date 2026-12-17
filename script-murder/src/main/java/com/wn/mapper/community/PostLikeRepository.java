package com.wn.mapper.community;

import com.wn.entity.community.PostLikePO;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PostLikeRepository extends JpaRepository<PostLikePO, Long> {

    /** 查询某个用户对某篇帖子的点赞 */
    Optional<PostLikePO> findByUserIdAndPostId(Long userId, Long postId);

    /** 查询某篇帖子的所有点赞 */
    List<PostLikePO> findByPostId(Long postId);

    /** 查询某篇帖子的点赞数 */
    long countByPostId(Long postId);

    /** 查询用户是否点赞了某篇帖子 */
    boolean existsByUserIdAndPostId(Long userId, Long postId);
}
