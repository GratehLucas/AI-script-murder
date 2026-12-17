/**
 * @Author: 弗
 * @Description:
 * @DateTime: 2026/6/29 10:23
 * @Component:
 **/
package com.wn.service.chat;

import com.wn.entity.chat.publicAndPrivateChat.dto.ChatMsgDTO;
import com.wn.entity.chat.publicAndPrivateChat.vo.ChatPageResp;

/**
 * 房间公聊聊天顶层业务接口
 * 定义公聊消息统一行为：持久化保存、加载最新消息、上拉加载历史消息
 * 存储规则：全量消息统一入库，不分幕分组，stageId仅做前端展示标记
 */
public interface PublicChatService {

    /**
     * 玩家首次打开公聊大厅，加载当前房间最新分页消息
     * 默认返回20条最新记录，自动转为正序（旧消息在前，新消息在后）
     * @param roomId 剧本对局房间唯一ID
     * @return 分页包装对象，包含消息列表 + 是否存在更早历史标记
     */
    ChatPageResp<ChatMsgDTO> loadLatestPublic(String roomId);

    /**
     * 聊天窗口滚动至顶部，加载锚点消息之前的更早历史公聊记录
     * @param roomId 对局房间ID
     * @param anchorMsgId 当前页面最旧消息的唯一msgId，作为时间查询锚点
     * @return 历史分页消息，前端插入列表头部渲染
     */
    ChatPageResp<ChatMsgDTO> loadPublicHistory(String roomId, String anchorMsgId);

    /**
     * TCP长连接收到公聊发言消息，持久化存入数据库
     * 玩家、AI、DM、系统消息统一走该方法落库
     * @param dto 完整聊天消息传输对象
     * @param roomId 当前消息所属对局房间ID
     */
    void savePublicMsg(ChatMsgDTO dto, String roomId);
}