package com.wn.service.script;

import com.wn.entity.clue.ScriptCluePO;
import com.wn.entity.dm.ScriptHintPO;
import com.wn.entity.dm.ScriptReviewPO;
import com.wn.entity.script.*;
import com.wn.entity.script.stage.ScriptStagePO;
import org.springframework.data.domain.Page;

import java.util.List;

public interface ScriptService {
    void addScript(ScriptDto scriptDto);

    ScriptPO addScriptAndReturn(ScriptDto scriptDto);

    Page<ScriptPO> searchScript(ScriptSearchDTO scriptSearchDTO);

    void updataScript(ScriptDto scriptDto);

    void deleteScript(Long id);

    ScriptPO getById(Long id);

    // 创作者更新已提交的剧本（全量替换子表数据）
    ScriptPO fullUpdate(Long scriptId, ScriptFullUploadReq req);

    // 获取当前创作者的所有剧本
    List<ScriptPO> getMyScripts(Long creatorId);

    // 审核后台分页查询（不过滤 status，可按 status 筛选）
    Page<ScriptPO> adminList(ScriptSearchDTO dto);

    // 获取剧本完整详情（聚合所有子表）
    ScriptDetailVO getScriptDetail(Long scriptId);

    // 修改剧本状态（审核通过/驳回）
    void updateStatus(Long scriptId, Byte status);

    // 修改单个线索
    void updateClue(ScriptCluePO clue);

    // 修改单个扶车提示
    void updateHint(ScriptHintPO hint);

    // 修改复盘信息
    void updateReview(ScriptReviewPO review);

    // 查询剧本所有分幕
    List<ScriptStagePO> getStagesByScriptId(Long scriptId);

    // 查询剧本所有角色（含分幕内容）
    List<ScriptDetailVO.ScriptRoleVO> getRolesWithContent(Long scriptId);

    // 查询剧本所有线索
    List<ScriptCluePO> getCluesByScriptId(Long scriptId);

    // 查询剧本所有扶车提示
    List<ScriptHintPO> getHintsByScriptId(Long scriptId);

    // 查询剧本复盘
    ScriptReviewPO getReviewByScriptId(Long scriptId);
    // 新增/更新复盘（创建模式用，无reviewId时新增）
    ScriptReviewPO addReview(ScriptReviewPO review);
    // 新增扶车提示（创建模式用）
    ScriptHintPO addHint(ScriptHintPO hint);
}
