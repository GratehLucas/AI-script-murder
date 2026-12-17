/**
 * @Author: 杜江
 * @Description:
 * @DateTime: 2026/6/25 15:01
 * @Component:
 **/
package com.wn.controller.dm;

import com.wn.entity.R;
import com.wn.service.dm.DmAgentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/dm/agent")
@RequiredArgsConstructor
@Slf4j
public class DmAgentController {

    private final DmAgentService dmAgentService;

    /**
     * 初始化AI DM代理
     * @param roomId
     * @param scriptId
     * @return
     */
    @PostMapping("/init")
    public R initAgent(@RequestParam String roomId, @RequestParam Long scriptId) {
        dmAgentService.initAgent(roomId, scriptId);
        return new R(200, "AI DM初始化完成");
    }

    /**
     * 分析游戏状态，返回决策
     * @param roomId
     * @param gameContext
     * @return
     */
    @PostMapping("/analyze")
    public R analyzeGame(@RequestParam String roomId, @RequestBody String gameContext) {
        String decision = dmAgentService.analyzeGame(roomId, gameContext);
        return new R(decision);
    }

    /**
     * 执行决策，返回结果结果
     * @param roomId
     * @param decisionJson
     * @return
     */
    @PostMapping("/execute")
    public R executeDecision(@RequestParam String roomId, @RequestBody String decisionJson) {
        String result = dmAgentService.executeDecision(roomId, decisionJson);
        return new R(result);
    }

    /**
     * 自动运行游戏，返回游戏结果
     * @param roomId
     * @return
     */
    @GetMapping(value = "/auto-run", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> autoRun(@RequestParam String roomId) {
        return dmAgentService.autoRun(roomId)
                .map(data -> "data: " + data + "\n\n")
                .doOnSubscribe(subscription -> log.info("SSE连接建立, roomId={}", roomId))
                .doOnComplete(() -> log.info("SSE连接关闭, roomId={}", roomId))
                .doOnError(e -> log.error("SSE连接异常, roomId={}", roomId, e));
    }

    /**
     * 开始游戏，返回游戏结果
     * @param roomId
     * @param scriptId
     * @return
     */
    @GetMapping(value = "/start-game", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> startGame(@RequestParam String roomId, @RequestParam Long scriptId) {
        return dmAgentService.startGame(roomId, scriptId)
                .map(data -> "data: " + data + "\n\n");
    }


    /**
     * 生成章节前景
     * @param roomId
     * @param scriptId
     * @param stageNo
     * @param stageName
     * @return
     */
    @GetMapping("/generate-prospect")
    public R generateStageProspect(
            @RequestParam String roomId,
            @RequestParam Long scriptId,
            @RequestParam int stageNo,
            @RequestParam String stageName) {
        String prospect = dmAgentService.generateStageProspect(roomId, scriptId, stageNo, stageName);
        return new R(prospect);
    }

    /**
     * 生成游戏总结
     * @param roomId
     * @param scriptId
     * @return
     */
    @GetMapping("/generate-summary")
    public R generateGameSummary(@RequestParam String roomId, @RequestParam Long scriptId) {
        String summary = dmAgentService.generateGameSummary(roomId, scriptId);
        return new R(summary);
    }
}
