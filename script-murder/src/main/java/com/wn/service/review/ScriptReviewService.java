/**
 * @Author: 弗
 * @Description:剧本标准复盘模板业务接口
 * @DateTime: 2026/6/29 17:06
 * 职责：读取剧本固定案件解析全文，对局复盘阶段实时读取推送
 **/
package com.wn.service.review;

import com.wn.entity.review.ScriptReview;
import java.util.Optional;

public interface ScriptReviewService {

    /**
     * 根据剧本ID查询完整标准复盘文本
     * @param scriptId 剧本主键ID
     * @return 剧本复盘实体（包含完整案件解析）
     */
    Optional<ScriptReview> getScriptReviewByScriptId(Long scriptId);
    /**
     * 新增/更新剧本复盘（存在则更新，不存在新增）
     */
    void saveScriptReview(ScriptReview scriptReview);

    /**
     * 根据剧本id删除复盘记录
     */
    void deleteByScriptId(Long scriptId);
}
