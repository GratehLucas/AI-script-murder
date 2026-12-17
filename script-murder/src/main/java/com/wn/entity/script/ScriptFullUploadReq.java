package com.wn.entity.script;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class ScriptFullUploadReq {

    /** 剧本基本信息 */
    private ScriptDto scriptInfo;

    /** 分幕列表 */
    private List<ActItem> acts;

    /** 角色列表 */
    private List<RoleItem> roles;

    /** 线索列表 */
    private List<ClueItem> clues;

    /** 扶车提示列表 */
    private List<HintItem> hints;

    /** 问题列表 */
    private List<QuestionItem> questions;

    /** 复盘 */
    private ReviewItem review;

    @Data
    public static class ActItem {
        private String actName;
        private String actDescription;
        private Integer durationMinutes;
        private String unlockStage;
    }

    @Data
    public static class RoleItem {
        private String roleName;
        private String gender;
        private Integer age;
        private String characterStory;
        private String secretInfo;
        private List<RoleStageItem> stages;
    }

    @Data
    public static class RoleStageItem {
        private String mainContent;
        private String hintContent;
        private String unlockStage;
    }

    @Data
    public static class ClueItem {
        private String clueName;
        private String clueDescription;
        private Integer roleId;       // 前端传 roles 数组索引
        private Integer scence;
        private Boolean isPublic;
        private Integer importanceLevel;
    }

    @Data
    public static class HintItem {
        private Byte hintLevel;
        private String hintContent;
        private String triggerCondition;
        private Integer actOrder;
        private Integer targetRoleId;  // 前端传 roles 数组索引
    }

    @Data
    public static class ReviewItem {
        private Integer murdererRoleId;  // 前端传 roles 数组索引
        private String fullReview;
        private String correctEnding;
        private String wrongEnding;
        private String trickExplanation;
        private String timeline;
        private String motivation;
    }
    // 问题列表
    @Data
    public static class QuestionItem {
        private Integer roleId;          // 前端传 roles 数组索引
        private String questionTitle;
        private Integer sortNum;
        private String analysis;
        private List<QuestionOptionItem> options;
    }
    // 问题选项列表
    @Data
    public static class QuestionOptionItem {
        private String optionCode;
        private String optionContent;
        private Integer isCorrect;
        private Integer score;
    }
}
