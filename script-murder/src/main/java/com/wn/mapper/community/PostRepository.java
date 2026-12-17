package com.wn.mapper.community;

import com.wn.entity.community.PostPO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PostRepository extends JpaRepository<PostPO, Long> {

    /** 按时间倒序分页查询 */
    Page<PostPO> findAllByOrderByCreatedAtDesc(Pageable pageable);

    /** 查询某个用户的帖子 */
    Page<PostPO> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);
}
