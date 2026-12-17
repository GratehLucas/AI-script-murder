package com.wn.entity.script;

import com.wn.entity.clue.ScriptCluePO;
import com.wn.entity.dm.ScriptHintPO;
import com.wn.entity.dm.ScriptReviewPO;
import com.wn.entity.script.questions.vo.QuestionDetailVO;
import com.wn.entity.script.stage.RoleStageContentPO;
import com.wn.entity.script.stage.ScriptStagePO;
import lombok.Data;

import java.util.List;

/**
 * [NEW] 剧本完整详情VO，用于审核后台展示
 */
@Data
public class ScriptDetailVO {
    private ScriptPO scriptInfo;
    private List<ScriptStagePO> stages;
    private List<ScriptRoleVO> roles;
    private List<ScriptCluePO> clues;
    private List<ScriptHintPO> hints;
    private List<QuestionDetailVO> questions;
    private ScriptReviewPO review;

    @Data
    public static class ScriptRoleVO {
        private ScriptRolePO roleInfo;
        private List<RoleStageContentPO> stageContents;
    }
}
