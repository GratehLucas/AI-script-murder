/**
 * @Author: 杜江
 * @Description: 主持人智能体服务实现
 * @DateTime: 2026/6/25 14:58
 * @Component:
 **/
package com.wn.service.impl.dm;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.wn.Prompt.DmPromptConfig;
import com.wn.entity.chat.ChatMessagePO;
import com.wn.entity.dm.*;
import com.wn.entity.script.ScriptPO;
import com.wn.mapper.chat.ChatMessageMapper;
import com.wn.mapper.dm.DmPlayerTaskMapper;
import com.wn.mapper.dm.DmRoomClueMapper;
import com.wn.service.script.ScriptService;
import com.wn.websocket.WebSocketHandler;
import com.wn.websocket.vo.WsMessage;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.TextBlock;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.wn.agent.DmAgent;
import com.wn.entity.R;
import com.wn.entity.script.stage.ScriptStagePO;
import com.wn.service.dm.DmActService;
import com.wn.service.dm.DmAgentService;
import com.wn.service.dm.DmRoomService;
import com.wn.service.dm.DmScriptService;
import com.wn.service.dm.DmVoteService;
import com.wn.service.script.GameQuestionService;

import io.agentscope.harness.agent.HarnessAgent;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;

@Slf4j
@Service
public class DmAgentServiceImpl implements DmAgentService {

    @Resource
    private HarnessAgent dmAgent;

    @Resource
    private DmScriptService scriptService;

    @Resource
    private DmRoomService roomService;

    @Resource
    private DmActService actService;

    @Resource
    private DmVoteService voteService;

    @Resource
    private WebSocketHandler webSocketHandler;

    private final Map<String, DmAgent> agentMap = new ConcurrentHashMap<>();

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    @Resource
    private GameQuestionService questionService;

    @Resource
    private ScriptService scriptInfoService;

    @Resource
    private DmRoomClueMapper roomClueMapper;

    @Resource
    private DmPlayerTaskMapper playerTaskMapper;

    @Resource
    private ChatMessageMapper chatMessageMapper;

    @Override
    public void initAgent(String roomId, Long scriptId) {
        DmAgent agent = getOrCreateAgent(roomId);

        String scriptInfo = buildScriptInfo(scriptId);
        agent.setScriptInfo(scriptInfo);

        String currentState = buildCurrentState(roomId);
        agent.setCurrentState(currentState);

        log.info("AI DM Agent初始化完成, roomId={}, scriptId={}", roomId, scriptId);
    }

    @Override
    public String analyzeGame(String roomId, String gameContext) {
        DmAgent agent = getOrCreateAgent(roomId);

        String currentState = buildCurrentState(roomId);
        agent.setCurrentState(currentState);

        String decision = agent.analyzeAndDecide(gameContext);
        if (decision == null || decision.isEmpty()) {
            log.warn("AI DM返回空决策, roomId={}", roomId);
            return JSON.toJSONString(Map.of("action", "wait", "reason", "AI未返回决策"));
        }
        log.info("AI DM决策结果, roomId={}, decision={}", roomId, decision);

        return decision;
    }

    @Override
    public String executeDecision(String roomId, String decisionJson) {
        try {
            JSONObject decision = JSON.parseObject(decisionJson);
            String action = decision.getString("action");
            String reason = decision.getString("reason");

            return switch (action) {
                case "advance_act" -> {
                    int newAct = actService.advanceAct(roomId);
                    broadcastToRoom(roomId, "act_change", Map.of(
                            "act", newAct,
                            "message", "已推进到第" + newAct + "幕"
                    ));
                    yield "已推进到第" + newAct + "幕 - " + reason;
                }
                case "grant_clue", "grant_clue_to_all" -> {
                    yield "请玩家自行搜索线索 - " + reason;
                }
                case "send_hint" -> {
                    Byte level = decision.getByte("level");
                    Long scriptId = getScriptIdByRoomId(roomId);
                    List<ScriptHintPO> hints = scriptService.getScriptHintsByLevel(scriptId, level);
                    if (!hints.isEmpty()) {
                        String hintContent = hints.get(0).getHintContent();
                        broadcastToRoom(roomId, "hint", Map.of(
                                "level", level,
                                "levelDesc", getHintLevelDesc(level),
                                "content", hintContent
                        ));
                        yield "已发送" + getHintLevelDesc(level) + "提示: " + hintContent;
                    } else {
                        yield "没有找到" + getHintLevelDesc(level) + "提示";
                    }
                }
                case "start_voting" -> {
                    voteService.startVoting(roomId);
                    broadcastToRoom(roomId, "voting_start", Map.of(
                            "message", "投票已开启，请投出你认为的凶手"
                    ));
                    yield "已开启投票 - " + reason;
                }
                case "end_voting" -> {
                    voteService.endVoting(roomId);
                    broadcastToRoom(roomId, "voting_end", Map.of(
                            "message", "投票已结束"
                    ));
                    yield "已结束投票 - " + reason;
                }
                case "show_ending" -> {
                    boolean isCorrect = decision.getBooleanValue("isCorrect");
                    Long scriptId = getScriptIdByRoomId(roomId);
                    ScriptReviewPO review = scriptService.getScriptReview(scriptId);
                    String ending = isCorrect ? review.getCorrectEnding() : review.getWrongEnding();
                    broadcastToRoom(roomId, "ending", Map.of(
                            "isCorrect", isCorrect,
                            "ending", ending
                    ));
                    yield (isCorrect ? "正确结局：" : "错误结局：") + ending;
                }
                case "show_review" -> {
                    Long scriptId = getScriptIdByRoomId(roomId);
                    ScriptReviewPO review = scriptService.getScriptReview(scriptId);

                    // 生成 AI 总结
                    String aiSummary = generateGameSummary(roomId, scriptId);

                    if (review != null) {
                        broadcastToRoom(roomId, "review", Map.of(
                                "murdererRoleId", review.getMurdererRoleId(),
                                "fullReview", review.getFullReview(),
                                "trickExplanation", review.getTrickExplanation(),
                                "timeline", review.getTimeline(),
                                "motivation", review.getMotivation(),
                                "aiSummary", aiSummary  // 新增：AI 生成的总结
                        ));
                    } else {
                        // 如果没有复盘信息，只发送 AI 总结
                        broadcastToRoom(roomId, "review", Map.of(
                                "aiSummary", aiSummary
                        ));
                    }
                    yield "已发布复盘";
                }
                case "show_questions" -> {
                    Long scriptId = getScriptIdByRoomId(roomId);
                    R result = questionService.listAllQuestionByScript(scriptId);
                    yield "已显示当前剧本的题目列表";
                }
                case "check_player_questions" -> {
                    Long scriptId = getScriptIdByRoomId(roomId);
                    Long roleId = decision.getLong("roleId");
                    R result = questionService.getQuestionByRole(scriptId, roleId);
                    yield "已查看角色" + roleId + "的题目";
                }
                case "wait" -> "等待中 - " + reason;
                default -> "未知操作: " + action;
            };
        } catch (Exception e) {
            log.error("执行AI决策失败", e);
            return "执行失败: " + e.getMessage();
        }
    }

    @Override
    public Flux<String> autoRun(String roomId) {
        return Flux.create(sink -> {
            try {
                // 只运行一次：构建游戏上下文并发送初始状态
                String gameContext = buildGameContext(roomId);

                Map<String, Object> eventData = new HashMap<>();
                eventData.put("type", "game_start");
                eventData.put("message", "AI DM 已就绪，等待玩家操作...");
                eventData.put("currentState", buildCurrentState(roomId));
                eventData.put("timestamp", System.currentTimeMillis());

                sink.next(JSON.toJSONString(eventData));
                log.info("AI DM 初始化完成，等待玩家操作, roomId={}", roomId);

            } catch (Exception e) {
                log.error("AI DM 初始化异常", e);
                Map<String, Object> errorData = new HashMap<>();
                errorData.put("error", e.getMessage());
                sink.next(JSON.toJSONString(errorData));
            }

            sink.complete();
        });
    }

    private boolean hasGameStateChanged(String roomId, String newContext) {
        DmRoomStatePO state = roomService.getRoomState(roomId);
        if (state == null) return false;

        List<RoomVotePO> votes = voteService.getVoteResults(roomId);
        String cacheKey = "dm:votes:" + roomId;
        Integer lastVoteCount = (Integer) redisTemplate.opsForValue().get(cacheKey);

        if (lastVoteCount != null && lastVoteCount != votes.size()) {
            redisTemplate.opsForValue().set(cacheKey, votes.size());
            return true;
        }
        if (lastVoteCount == null && votes.size() > 0) {
            redisTemplate.opsForValue().set(cacheKey, votes.size());
            return true;
        }

        String actCacheKey = "dm:act:" + roomId;
        Integer lastAct = (Integer) redisTemplate.opsForValue().get(actCacheKey);
        if (lastAct != null && lastAct != state.getCurrentAct()) {
            redisTemplate.opsForValue().set(actCacheKey, state.getCurrentAct());
            return true;
        }
        if (lastAct == null) {
            redisTemplate.opsForValue().set(actCacheKey, state.getCurrentAct());
            return true;
        }
        // =====线索数量变化检测 =====
        String clueCacheKey = "dm:clues:" + roomId;
        List<RoomCluePO> currentClues = roomClueMapper.findByRoomId(roomId);
        Integer lastClueCount = (Integer) redisTemplate.opsForValue().get(clueCacheKey);

        if (lastClueCount != null && lastClueCount != currentClues.size()) {
            redisTemplate.opsForValue().set(clueCacheKey, currentClues.size());
            return true;
        }
        if (lastClueCount == null) {
            redisTemplate.opsForValue().set(clueCacheKey, currentClues.size());
        }

        return false;
    }

    @Override
    public Flux<String> startGame(String roomId, Long scriptId) {
        initAgent(roomId, scriptId);

        ScriptPO script = scriptInfoService.getById(scriptId);
        String scriptName = script != null ? script.getScriptName() : "未知剧本";

        broadcastToRoom(roomId, "welcome", Map.of(
                "message", "🎭 欢迎来到《" + scriptName + "》剧本杀！\n\n请各位玩家阅读自己的角色剧本，准备开始游戏。\n祝大家玩得开心！",
                "scriptId", scriptId,
                "scriptName", scriptName
        ));

        return autoRun(roomId);
    }

    @Override
    public String generateStageProspect(String roomId, Long scriptId, int actNo, String stageName) {
        try {
            DmAgent agent = getOrCreateAgent(roomId);

            // 获取剧本信息
            String scriptInfo = buildScriptInfo(scriptId);

            // 构建提示词
            String prompt = String.format(DmPromptConfig.STAGE_PROSPECT_PROMPT, actNo, stageName, scriptInfo);

            Msg msg = Msg.builder()
                    .content(TextBlock.builder().text(prompt).build())
                    .build();

            // 调用 AI（通过 DmAgent 的 dmHarnessAgent）
            String result = agent.getDmHarnessAgent().call(msg)
                    .map(res -> res.getContent().stream()
                            .filter(b -> b instanceof TextBlock)
                            .map(b -> ((TextBlock) b).getText())
                            .collect(java.util.stream.Collectors.joining("\n")))
                    .block();

            if (result == null || result.isEmpty()) {
                log.warn("AI 生成章节前景为空, roomId={}, act={}", roomId, actNo);
                return "第" + actNo + "幕：" + stageName + "\n\n请各位玩家阅读自己的角色剧本，准备开始游戏。";
            }

            log.info("AI 生成章节前景成功, roomId={}, act={}", roomId, actNo);
            return result;

        } catch (Exception e) {
            log.error("AI 生成章节前景失败", e);
            return "第" + actNo + "幕：" + stageName + "\n\n请各位玩家阅读自己的角色剧本，准备开始游戏。";
        }
    }

    @Override
    public String generateGameSummary(String roomId, Long scriptId) {
        // 参数校验
        if (roomId == null || roomId.isEmpty()) {
            log.error("房间ID为空");
            return "游戏结束！感谢各位玩家参与本次剧本杀。";
        }
        if (scriptId == null) {
            log.error("剧本ID为空, roomId={}", roomId);
            return "游戏结束！感谢各位玩家参与本次剧本杀。";
        }

        try {
            DmAgent agent = getOrCreateAgent(roomId);

            // 获取剧本信息
            String scriptInfo = buildScriptInfo(scriptId);
            if (scriptInfo == null || scriptInfo.isEmpty()) {
                log.warn("剧本信息为空, scriptId={}", scriptId);
                scriptInfo = "暂无剧本信息";
            }

            // 获取游戏上下文
            String gameContext = buildGameContext(roomId);
            if (gameContext == null || gameContext.isEmpty()) {
                log.warn("游戏上下文为空, roomId={}", roomId);
                gameContext = "游戏过程记录为空";
            }

            // 获取投票结果（更严谨的处理）
            List<RoomVotePO> votes = voteService.getVoteResults(roomId);
            StringBuilder voteSummary = new StringBuilder();
            if (votes != null && !votes.isEmpty()) {
                voteSummary.append("【投票详情】\n");
                votes.forEach(v -> {
                    voteSummary.append(String.format("玩家%d → 角色%d ", v.getPlayerId(), v.getVoteRoleId()));
                    if (v.getIsCorrect() != null) {
                        voteSummary.append(v.getIsCorrect() == 1 ? "(✓ 正确)" : "(✗ 错误)");
                    }
                    voteSummary.append("\n");
                });

                // 统计投票结果
                long correctCount = votes.stream().filter(v -> v.getIsCorrect() != null && v.getIsCorrect() == 1).count();
                voteSummary.append(String.format("\n投票统计：共%d人投票，%d人投对，%d人投错",
                        votes.size(), correctCount, votes.size() - correctCount));
            } else {
                voteSummary.append("【投票详情】暂无投票记录\n");
            }

            // 获取剧本复盘（如果有）
            String scriptReview = "";
            try {
                ScriptReviewPO review = scriptService.getScriptReview(scriptId);
                if (review != null) {
                    scriptReview = String.format("【剧本复盘参考】\n真凶角色ID: %d\n作案手法: %s",
                            review.getMurdererRoleId(),
                            review.getTrickExplanation() != null ? review.getTrickExplanation() : "暂无");
                }
            } catch (Exception e) {
                log.warn("获取剧本复盘失败", e);
            }

            // 构建严谨的提示词
            String prompt = String.format(DmPromptConfig.GAME_SUMMARY_PROMPT, scriptInfo, gameContext, voteSummary, scriptReview);

            // 调用 AI
            Msg msg = Msg.builder()
                    .content(TextBlock.builder().text(prompt).build())
                    .build();

            String result = agent.getDmHarnessAgent().call(msg)
                    .map(res -> res.getContent().stream()
                            .filter(b -> b instanceof TextBlock)
                            .map(b -> ((TextBlock) b).getText())
                            .collect(java.util.stream.Collectors.joining("\n")))
                    .block();

            // 结果校验
            if (result == null || result.trim().isEmpty()) {
                log.warn("AI 生成游戏总结为空, roomId={}", roomId);
                return buildFallbackSummary(votes);
            }

            // 清理结果（去除可能的格式符号）
            result = result.trim();

            log.info("AI 生成游戏总结成功, roomId={}, length={}", roomId, result.length());
            return result;

        } catch (Exception e) {
            log.error("AI 生成游戏总结失败, roomId={}", roomId, e);
            return buildFallbackSummary(voteService.getVoteResults(roomId));
        }
    }

    /**
     * 构建降级总结（当AI生成失败时使用）
     */
    private String buildFallbackSummary(List<RoomVotePO> votes) {
        StringBuilder sb = new StringBuilder();
        sb.append("## 📋 游戏总结\n\n");
        sb.append("游戏结束！感谢各位玩家参与本次剧本杀。\n\n");

        if (votes != null && !votes.isEmpty()) {
            sb.append("## 📊 投票情况\n\n");
            votes.forEach(v -> sb.append(String.format("玩家%d 投票给角色%d\n", v.getPlayerId(), v.getVoteRoleId())));
        }

        sb.append("\n---\n");
        sb.append("由于AI服务暂时不可用，未能生成完整复盘。请查看剧本自带的复盘内容。");
        return sb.toString();
    }

    private DmAgent getOrCreateAgent(String roomId) {
        return agentMap.computeIfAbsent(roomId, k -> {
            DmAgent agent = new DmAgent(dmAgent);
            log.info("创建AI DM Agent, roomId={}", roomId);
            return agent;
        });
    }

    private String buildScriptInfo(Long scriptId) {
        StringBuilder sb = new StringBuilder();

        List<ScriptStagePO> stages = scriptService.getScriptStages(scriptId);
        sb.append("=== 幕结构 ===\n");
        stages.forEach(stage -> sb.append(stage.getStageNo()).append(". ")
                .append(stage.getStageName()).append("\n"));

        sb.append("\n=== 线索库 === 玩家自主搜索\n");

        List<ScriptHintPO> hints = scriptService.getScriptHints(scriptId);
        sb.append("\n=== 扶车提示 ===").append(hints.size()).append("条\n");
        hints.forEach(hint -> sb.append("等级").append(hint.getHintLevel())
                .append(": ").append(hint.getHintContent()).append("\n"));

        ScriptReviewPO review = scriptService.getScriptReview(scriptId);
        if (review != null) {
            sb.append("\n=== 复盘信息 ===\n");
            sb.append("凶手角色ID: ").append(review.getMurdererRoleId()).append("\n");
        }

        R questionsResult = questionService.listAllQuestionByScript(scriptId);
        List<?> questions = (List<?>) questionsResult.get("data");
        sb.append("\n=== 题目列表 ===").append(questions.size()).append("题\n");
        questions.forEach(q -> {
            try {
                java.lang.reflect.Field titleField = q.getClass().getDeclaredField("questionTitle");
                titleField.setAccessible(true);
                String title = (String) titleField.get(q);

                java.lang.reflect.Field roleIdField = q.getClass().getDeclaredField("roleId");
                roleIdField.setAccessible(true);
                Long roleId = (Long) roleIdField.get(q);

                sb.append("- ").append(title)
                        .append("(角色ID:").append(roleId).append(")\n");
            } catch (Exception e) {
                sb.append("- 题目信息获取失败\n");
            }
        });

        return sb.toString();
    }

    private String buildCurrentState(String roomId) {
        DmRoomStatePO state = roomService.getRoomState(roomId);
        if (state == null) return "房间状态未初始化";

        StringBuilder sb = new StringBuilder();
        sb.append("当前幕数: ").append(state.getCurrentAct()).append("\n");
        sb.append("私聊状态: ").append(state.getIsPrivateChatEnabled() == 1 ? "开启" : "关闭").append("\n");
        sb.append("AI对话: ").append(state.getIsAiTalkEnabled() == 1 ? "开启" : "关闭").append("\n");
        sb.append("搜证轮数: ").append(state.getSearchRoundCount()).append("\n");
        sb.append("聊天时长: ").append(state.getChatDurationMinutes()).append("分钟\n");
        sb.append("投票状态: ").append(state.getIsVoting() == 1 ? "进行中" : "未开始").append("\n");

        return sb.toString();
    }

    private String buildGameContext(String roomId) {
        StringBuilder sb = new StringBuilder();
        sb.append(buildCurrentState(roomId));

        // ===== 已获取的线索 =====
        List<RoomCluePO> allClues = roomClueMapper.findByRoomId(roomId);
        long publicCount = allClues.stream().filter(c -> c.getIsPublic() == 1).count();
        long privateCount = allClues.stream().filter(c -> c.getIsPublic() == 0).count();
        sb.append("\n已获取线索总数: ").append(allClues.size());
        sb.append("（已公开: ").append(publicCount);
        sb.append("，未公开: ").append(privateCount).append("）");

        // 列出已公开的线索（前5条）
        List<RoomCluePO> publicClues = allClues.stream()
                .filter(c -> c.getIsPublic() == 1)
                .limit(5)
                .toList();
        if (!publicClues.isEmpty()) {
            sb.append("\n已公开线索:");
            publicClues.forEach(c -> sb.append("\n  - 线索ID: ").append(c.getClueId()));
        }

        // ===== 玩家任务状态 =====
        List<DmPlayerTaskPO> playerTasks = playerTaskMapper.findByRoomId(roomId);
        sb.append("\n\n玩家数量: ").append(playerTasks.size());
        long revealedCount = playerTasks.stream()
                .filter(t -> t.getSecretRevealed() != null && t.getSecretRevealed() == 1)
                .count();
        sb.append("（秘密已暴露: ").append(revealedCount).append("人）");

        // ===== 投票状态 =====
        List<RoomVotePO> votes = voteService.getVoteResults(roomId);
        sb.append("\n已投票人数: ").append(votes.size());

        // ===== 最近聊天记录摘要 =====
        try {
            List<ChatMessagePO> recentChats = chatMessageMapper
                    .findByRoomIdOrderByCreateTimeDesc(Long.parseLong(roomId));
            int chatCount = Math.min(recentChats.size(), 10);
            sb.append("\n\n最近聊天记录（最近").append(chatCount).append("条）:");
            for (int i = 0; i < chatCount; i++) {
                ChatMessagePO msg = recentChats.get(chatCount - 1 - i);
                String sender = msg.getRole() != null ? msg.getRole() : "玩家" + msg.getUserId();
                String content = msg.getContent();
                if (content.length() > 50) {
                    content = content.substring(0, 50) + "...";
                }
                sb.append("\n[").append(sender).append("]: ").append(content);
            }
        } catch (NumberFormatException e) {
            // UUID 格式的 roomId 无法查询聊天记录
            sb.append("\n\n最近聊天记录: 暂无");
        }

        return sb.toString();
    }

    private Long getScriptIdByRoomId(String roomId) {
        DmRoomStatePO state = roomService.getRoomState(roomId);
        if (state == null) {
            log.error("获取房间状态失败, roomId={}", roomId);
            throw new RuntimeException("房间状态未初始化");
        }
        return state.getScriptId();
    }

    private void broadcastToRoom(String roomId, String type, Map<String, Object> data) {
        try {
            Map<String, Object> messageData = new HashMap<>(data);
            messageData.put("type", type);
            messageData.put("timestamp", System.currentTimeMillis());

            WsMessage<Map<String, Object>> message = WsMessage.<Map<String, Object>>builder()
                    .type(type)
                    .data(messageData)
                    .timestamp(System.currentTimeMillis())
                    .build();

            webSocketHandler.broadcastToRoom(roomId, message);
            log.info("AI DM 广播消息: type={}, roomId={}", type, roomId);
        } catch (Exception e) {
            log.error("AI DM 广播失败", e);
        }
    }

    private String getHintLevelDesc(Byte level) {
        return switch (level) {
            case 1 -> "轻度";
            case 2 -> "中度";
            case 3 -> "重度";
            default -> "未知";
        };
    }
}
