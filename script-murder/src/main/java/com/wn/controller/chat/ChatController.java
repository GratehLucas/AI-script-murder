/**
 * @Author: 弗
 * @Description:聊天历史分页查询接口
 * 功能：前端打开公聊/私聊窗口时，HTTP拉取历史记录；实时新消息由WebSocket推送
 * @DateTime: 2026/6/29 11:51
 * @Component:
 **/
package com.wn.controller.chat;


import com.wn.entity.R;
import com.wn.entity.chat.publicAndPrivateChat.dto.ChatMsgDTO;
import com.wn.entity.chat.publicAndPrivateChat.vo.ChatPageResp;
import com.wn.service.chat.PrivateChatService;
import com.wn.service.chat.PublicChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/chat")
@RequiredArgsConstructor
public class ChatController {

    // 公聊业务接口（之前写好的接口+实现类，完全复用）
    private final PublicChatService publicChatService;
    // 私聊业务接口（之前写好的接口+实现类，完全复用）
    private final PrivateChatService privateChatService;

    /**
     * 加载房间公聊最新20条消息
     * @param roomId 对局房间ID
     * @return 分页聊天记录，旧消息在前，新消息在后
     */
    @GetMapping("/public/latest")
    public R getLatestPublicChat(@RequestParam String roomId) {
        ChatPageResp<ChatMsgDTO> result = publicChatService.loadLatestPublic(roomId);
        return new R(result);
    }

    /**
     * 公聊窗口上拉加载更早历史
     * @param roomId 房间ID
     * @param anchorMsgId 当前页面最旧消息ID，时间锚点
     */
    @GetMapping("/public/history")
    public R getPublicHistoryChat(
            @RequestParam String roomId,
            @RequestParam String anchorMsgId
    ) {
        ChatPageResp<ChatMsgDTO> result = publicChatService.loadPublicHistory(roomId, anchorMsgId);
        return new R(result);
    }

    /**
     * 加载私聊会话最新20条消息
     * @param sessionKey 私聊会话key 格式：小roleId-大roleId
     */
    @GetMapping("/private/latest")
    public R getLatestPrivateChat(@RequestParam String sessionKey) {
        ChatPageResp<ChatMsgDTO> result = privateChatService.loadLatestPrivate(sessionKey);
        return new R(result);
    }

    /**
     * 私聊上拉加载更早历史记录
     */
    @GetMapping("/private/history")
    public R getPrivateHistoryChat(
            @RequestParam String sessionKey,
            @RequestParam String anchorMsgId
    ) {
        ChatPageResp<ChatMsgDTO> result = privateChatService.loadPrivateHistory(sessionKey, anchorMsgId);
        return new R(result);
    }
}
