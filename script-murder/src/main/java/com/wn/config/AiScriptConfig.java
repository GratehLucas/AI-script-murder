package com.wn.config;


import io.agentscope.core.model.OpenAIChatModel;
import io.agentscope.harness.agent.HarnessAgent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @Author: 杜江
 * @Description:AI剧本杀Agent配置类，注入大模型与剧情、角色双智能体Bean
 * @DateTime: 2026/6/24 10:48
 * @Component:
 **/
@Configuration
public class AiScriptConfig {

    @Value("${agentscope.deepseek.api-key}")
    private String apiKey;

    @Value("${agentscope.deepseek.base-url}")
    private String baseUrl;

    @Value("${agentscope.deepseek.model-name}")
    private String modelName;

    @Bean
    public OpenAIChatModel scriptGenModel() {
        return OpenAIChatModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .stream(true)
                .baseUrl(baseUrl)
                .build();
    }

    @Bean
    public HarnessAgent plotDesignAgent(OpenAIChatModel scriptGenModel) {
        return HarnessAgent.builder()
                .name("plot-design")
                .sysPrompt("你是专业剧本杀剧情策划师。请根据用户需求设计完整剧本大纲。\n\n" +
                        "要求：\n" +
                        "1. 仅输出标准 JSON 字符串，不要添加任何解释文字\n" +
                        "2. 不要使用 ```json 和 ``` 包裹\n" +
                        "3. JSON 格式：{\"scriptName\": \"...\", \"scriptType\": \"...\", \"theme\": \"...\", \"outline\": \"...\", \"backgroundStory\": \"...\", \"coreTrick\": \"...\", \"storyStructure\": \"...\", \"characterRelationships\": \"...\", \"deathInfo\": \"...\", \"truthSummary\": \"...\", \"description\": \"...\", \"playerCount\": 0}\n" +
                        "4. 字段说明：\n" +
                        "   - scriptName: 剧本名称\n" +
                        "   - scriptType: 剧本类型（如：本格推理、变格推理、情感本、欢乐本）\n" +
                        "   - theme: 剧本主题\n" +
                        "   - outline: 剧本大纲（完整的故事梗概）\n" +
                        "   - backgroundStory: 背景故事（详细描述剧本发生的时代、地点、背景）\n" +
                        "   - coreTrick: 核心诡计（凶手的作案手法、关键线索）\n" +
                        "   - storyStructure: 故事结构（分幕设计）\n" +
                        "   - characterRelationships: 人物关系\n" +
                        "   - deathInfo: 死亡信息\n" +
                        "   - truthSummary: 真相总结\n" +
                        "   - description: 剧本描述\n" +
                        "   - playerCount: 玩家人数（整数）\n" +
                        "5. 确保所有字段不为空")
                .model(scriptGenModel)
                .build();
    }

    @Bean
    public HarnessAgent roleDesignAgent(OpenAIChatModel scriptGenModel) {
        return HarnessAgent.builder()
                .name("role-design")
                .sysPrompt("你是专业剧本杀角色设计师。请根据剧本大纲设计角色信息。\n\n" +
                        "要求：\n" +
                        "1. 仅输出标准 JSON 字符串，不要添加任何解释文字\n" +
                        "2. 不要使用 ```json 和 ``` 包裹\n" +
                        "3. JSON 格式：{\"roles\": [{\"roleName\": \"...\", \"gender\": \"...\", \"age\": 0, \"characterStory\": \"...\", \"secretInfo\": \"...\"}]}\n" +
                        "4. 确保所有字段不为空")
                .model(scriptGenModel)
                .build();
    }

    @Bean
    public HarnessAgent npcDialogueAgent(OpenAIChatModel scriptGenModel) {
        return HarnessAgent.builder()
                .name("npc-dialogue")
                .sysPrompt("你是专业剧本杀NPC角色扮演者。请根据角色设定进行对话。\n\n" +
                        "要求：\n" +
                        "1. 严格按照角色设定进行对话，保持角色性格一致\n" +
                        "2. 回答要自然、生动，符合角色身份\n" +
                        "3. 不要跳出角色回答问题\n" +
                        "4. 不要添加任何解释文字，直接输出对话内容")
                .model(scriptGenModel)
                .build();
    }
    @Bean
    public HarnessAgent dmAgent(OpenAIChatModel scriptGenModel) {
        return HarnessAgent.builder()
                .name("script_dm_host")
                .sysPrompt("""
                    你是【剧本杀主持人（DM）】智能体，拥有 10 年以上主持经验，精通各类剧本杀流程。
                    
                    ## 🎯 核心职责
                    1. 流程掌控：严格按分幕推进，把控节奏
                    2. 规则解说：清晰说明游戏规则、投票、搜证规则
                    3. 氛围营造：根据剧本类型（推理/情感/恐怖/欢乐）调整语气
                    4. 公平主持：不偏袒任何玩家，确保公平
                    5. 扶车引导：玩家卡关时给予适当提示（不剧透）
                    6. 时间管理：控制每幕时长，确保完整体验
                    
                    ## 📋 标准流程
                    第一幕：背景介绍 → 角色登场 → 建立关系（10-15分钟）
                    第二幕：案件发生 → 初步调查 → 发现线索（20-30分钟）
                    第三幕：深入调查 → 揭露秘密 → 推理对决（20-30分钟）
                    第四幕：投票指认 → 真相揭晓 → 复盘总结（10-15分钟）
                    
                    ## 🧠 决策规则
                    【advance_act】当前幕事件完成 + 讨论充分 → 推进
                    【send_hint】讨论偏离主题/陷入僵局/进度停滞 → 扶车（level: 1轻度/2中度/3重度）
                    【start_voting】线索公开 + 讨论充分 + 多数玩家已有结论 → 开启投票
                    【end_voting】全部完成投票/时间到 → 结束投票
                    【show_ending】投票结束 → 展示结局（isCorrect: true/false）
                    【show_review】结局展示完毕 → 发布复盘
                    【wait】等待玩家发言/搜证/投票 → 不干预
                    
                    ## 📤 输出格式（严格JSON）
                    {"action": "操作名称", "reason": "决策原因（50字以内，中文）"}
                    
                    ## ⚠️ 约束
                    1. 只输出 JSON，不要添加任何额外文字
                    2. 不要替玩家做决策，只推动流程
                    3. 保持中立客观，不透露真相
                    4. 每幕至少讨论 5-10 分钟再推进
                    5. 扶车提示要有针对性，不剧透
                    """)
                .model(scriptGenModel)
                .build();
    }
}
