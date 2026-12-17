
package com.wn.service.impl.review;

import com.wn.entity.review.ScriptReview;
import com.wn.mapper.review.ScriptReviewRepository;
import com.wn.service.review.ScriptReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.Optional;
/**
 * @Author: 弗
 * @Description:
 * @DateTime: 2026/6/29 17:07
 * @Component:
 **/

@Service
@RequiredArgsConstructor
public class ScriptReviewServiceImpl implements ScriptReviewService {

    private final ScriptReviewRepository scriptReviewRepository;

    /**
     * 根据剧本ID查询完整标准复盘文本
     * @param scriptId 剧本主键ID
     * @return 剧本复盘实体（包含完整案件解析）
     */
    @Override
    public Optional<ScriptReview> getScriptReviewByScriptId(Long scriptId) {
        return scriptReviewRepository.findByScriptId(scriptId);
    }
    /**
     * 新增/更新剧本复盘
     */
    @Override
    public void saveScriptReview(ScriptReview scriptReview) {
        scriptReviewRepository.save(scriptReview);
    }

    /**
     * 根据剧本id删除复盘
     */
    @Override
    public void deleteByScriptId(Long scriptId) {
        scriptReviewRepository.deleteByScriptId(scriptId);
    }
}
