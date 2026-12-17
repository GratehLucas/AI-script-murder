/**
 * @Author: 弗
 * @Description:
 * @DateTime: 2026/6/29 10:18
 * @Component:
 **/
package com.wn.entity.chat.publicAndPrivateChat.dto;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 前后端统一聊天消息传输对象
 * 公聊、私聊共用一套DTO，私聊额外填充sessionKey、targetRoleId字段
 */
@Data
public class ChatMsgDTO {
    /** 全局消息唯一ID */
    private String msgId;
    /** 发送者角色ID */
    private Long senderRoleId;
    /** 发送者昵称 */
    private String senderName;
    /** 聊天文本内容 */
    private String content;
    /** 发送时间 */
    private LocalDateTime sendTime;
    /** 发送时剧情幕编号 */
    private Integer stageId;
    /** 消息类型 0普通聊天 1系统消息 */
    private Integer msgType;

    private String roomId;
    // 私聊专属字段，公聊传递时为空
    /** 私聊会话唯一标识 */
    private String sessionKey;
    /** 私聊接收人角色ID */
    private Long targetRoleId;
}
