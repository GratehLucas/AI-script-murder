/**
 * @Author: 杜江
 * @Description: 主持人智能体
 * @DateTime: 2026/6/25 14:54
 * @Component:
 **/
package com.wn.agent;

import com.wn.Prompt.DmPromptConfig;
import io.agentscope.core.event.AgentEvent;
import io.agentscope.core.message.ContentBlock;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.TextBlock;
import io.agentscope.harness.agent.HarnessAgent;
import lombok.Getter;
import lombok.Setter;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.stream.Collectors;

@Getter
public class DmAgent {

    private final HarnessAgent dmHarnessAgent;
    @Setter
    private String scriptInfo;
    @Setter
    private String currentState;

    public DmAgent(HarnessAgent dmHarnessAgent) {
        this.dmHarnessAgent = dmHarnessAgent;
    }

    private String buildSystemPrompt() {
        return String.format(DmPromptConfig.DM_DECISION_PROMPT,
                scriptInfo != null ? scriptInfo : "暂无剧本信息",
                currentState != null ? currentState : "游戏未开始");
    }

    public Flux<AgentEvent> streamEvents(Msg input) {
        String userMessage = contentBlocksToString(input.getContent());
        String systemPrompt = buildSystemPrompt();
        String fullPrompt = systemPrompt + "\n\n玩家情况：" + userMessage + "\n\n请决定下一步操作（JSON格式）：";

        Msg requestMsg = Msg.builder().content(TextBlock.builder().text(fullPrompt).build()).build();
        return dmHarnessAgent.streamEvents(requestMsg);
    }

    public String analyzeAndDecide(String gameContext) {
        String systemPrompt = buildSystemPrompt();
        String fullPrompt = systemPrompt + "\n\n游戏情况：" + gameContext + "\n\n请决定下一步操作（JSON格式）：";

        Msg msg = Msg.builder().content(TextBlock.builder().text(fullPrompt).build()).build();
        return dmHarnessAgent.call(msg)
                .map(result -> result.getContent().stream()
                        .filter(b -> b instanceof TextBlock)
                        .map(b -> ((TextBlock) b).getText())
                        .collect(Collectors.joining("\n")))
                .block();
    }

    private String contentBlocksToString(List<ContentBlock> blocks) {
        if (blocks == null || blocks.isEmpty()) return "";
        return blocks.stream()
                .filter(b -> b instanceof TextBlock)
                .map(b -> ((TextBlock) b).getText())
                .collect(Collectors.joining("\n"));
    }
}
