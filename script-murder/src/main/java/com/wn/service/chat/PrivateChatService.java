/**
 * @Author: 弗
 * @Description:
 * @DateTime: 2026/6/29 10:24
 * @Component:
 **/
package com.wn.service.chat;


import com.wn.entity.chat.publicAndPrivateChat.dto.ChatMsgDTO;
import com.wn.entity.chat.publicAndPrivateChat.vo.ChatPageResp;

/**
 * 双人私聊会话顶层业务接口
 * 统一规范私聊消息操作行为：保存消息、加载最新会话记录、上拉加载历史私聊
 * 会话规则：sessionKey由两个roleId升序拼接，双向聊天共用同一会话；消息不分幕存储
 */
public interface PrivateChatService {

    /**
     * 首次打开私聊窗口，加载该会话最新20条私聊消息
     * @param sessionKey 私聊会话唯一标识（小roleId-大roleId）
     * @return 分页消息包装，消息正序排列（旧→新）
     */
    ChatPageResp<ChatMsgDTO> loadLatestPrivate(String sessionKey);

    /**
     * 私聊窗口滚动至顶部，加载更早历史私聊记录
     * @param sessionKey 私聊会话唯一key
     * @param anchorMsgId 当前页面最早消息ID，作为时间查询锚点
     * @return 历史分页私聊消息
     */
    ChatPageResp<ChatMsgDTO> loadPrivateHistory(String sessionKey, String anchorMsgId);

    /**
     * TCP收到私聊消息，持久化存入私聊数据表
     * 玩家私聊、AI私聊、私聊系统提示统一调用该方法
     * @param dto 私聊完整消息传输对象
     */
    void savePrivateMsg(ChatMsgDTO dto);
}
