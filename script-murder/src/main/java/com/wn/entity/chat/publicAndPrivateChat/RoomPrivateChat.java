/**
 * @Author: 弗
 * @Description:
 * @DateTime: 2026/6/29 10:14
 * @Component:
 **/
package com.wn.entity.chat.publicAndPrivateChat;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 双人私聊消息实体
 * 规则：私聊全局不分幕存储，同一对局所有阶段私聊消息全部连续保存
 * sessionKey 为会话唯一标识：小roleId-大roleId，双向聊天共用同一会话，避免创建两份会话
 */
@Entity
@Table(
        name = "room_private_chat",
        indexes = {
                // 会话+时间倒序索引，优化私聊分页查询
                @Index(name = "idx_sessionkey_sendtime_desc", columnList = "session_key,send_time DESC")
        }
)
@Data
public class RoomPrivateChat {

    /**
     * 全局唯一消息ID，雪花ID
     */
    @Id
    @Column(name = "msg_id", length = 64)
    private String msgId;

    /**
     * 私聊会话唯一key
     * 生成规则：两个角色id升序拼接，例：roleId=4、roleId=1 → "1-4"
     * 保证A找B、B找A使用同一条会话，不重复创建会话
     */
    @Column(name = "session_key", length = 128, nullable = false)
    private String sessionKey;

    /**
     * 消息发送方角色ID
     */
    @Column(name = "sender_role_id", nullable = false)
    private Long senderRoleId;

    /**
     * 发送者角色名称
     */
    @Column(name = "sender_name", nullable = false)
    private String senderName;

    /**
     * 私聊接收方角色ID
     */
    @Column(name = "target_role_id", nullable = false)
    private Long targetRoleId;

    /**
     * 私聊文本内容
     */
    @Column(name = "content", columnDefinition = "TEXT", nullable = false)
    private String content;

    /**
     * 消息发送时间，排序、分页锚点依据
     */
    @Column(name = "send_time", nullable = false)
    private LocalDateTime sendTime;

    /**
     * 发送时所处剧情幕，仅前端筛选使用，存储不分段
     */
    @Column(name = "stage_id", nullable = false)
    private Integer stageId;

    /**
     * 消息类型 0=玩家私聊 1=系统私聊提示
     */
    @Column(name = "msg_type", nullable = false)
    private Integer msgType;

    /**
     * 房间ID，关联 game_room 表
     */
    @Column(name = "room_id", nullable = false, length = 36)
    private String roomId;
}
