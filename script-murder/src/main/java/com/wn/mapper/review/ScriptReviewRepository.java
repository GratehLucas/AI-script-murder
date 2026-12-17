
package com.wn.mapper.review;

import com.wn.entity.review.ScriptReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
/**
 * @Author: 弗
 * @Description:复盘表操作方法
 * @DateTime: 2026/6/29 17:01
 * @Component:
 **/
@Repository
public interface ScriptReviewRepository extends JpaRepository<ScriptReview, Long> {
    /** 根据剧本ID查询完整案件复盘解析 */
    Optional<ScriptReview> findByScriptId(Long scriptId);
    void deleteByScriptId(Long scriptId);
}
