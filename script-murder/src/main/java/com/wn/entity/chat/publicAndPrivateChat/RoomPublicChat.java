/**
 * @Author: 弗
 * @Description:房间公聊消息数据库实体
 * 规则：公聊全部消息统一存储，不分幕分组；stageId仅标记消息发送时的剧情阶段，仅用于前端展示筛选
 * 交互逻辑：打开会话默认加载最新20条，滚动顶部可加载更早历史记录
 * @DateTime: 2026/6/29 10:11
 * @Component:
 **/
package com.wn.entity.chat.publicAndPrivateChat;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 房间公聊消息数据库实体
 * 规则：公聊全部消息统一存储，不分幕分组；stageId仅标记消息发送时的剧情阶段，仅用于前端展示筛选
 * 交互逻辑：打开会话默认加载最新20条，滚动顶部可加载更早历史记录
 */
@Entity
@Table(
        name = "room_public_chat",
        indexes = {
                // 联合索引：根据房间+时间倒序查询，提升分页查询性能
                @Index(name = "idx_roomid_sendtime_desc", columnList = "room_id,send_time DESC")
        }
)
@Data
public class RoomPublicChat {

    /**
     * 消息全局唯一主键ID，雪花算法生成，长度64位字符串
     * 分页加载历史时，通过msgId定位锚点消息
     */
    @Id
    @Column(name = "msg_id", length = 64)
    private String msgId;

    /**
     * 房间ID，区分不同剧本对局房间
     * 所有公聊消息通过roomId归属对应房间
     */
    @Column(name = "room_id", nullable = false)
    private String roomId;

    /**
     * 发送者角色ID，对应剧本角色表roleId
     * 区分真人玩家 / AI玩家 / DM主持人
     */
    @Column(name = "sender_role_id", nullable = false)
    private Long senderRoleId;

    /**
     * 发送者角色名称，前端聊天框展示昵称
     */
    @Column(name = "sender_name", nullable = false)
    private String senderName;

    /**
     * 聊天内容，TEXT类型支持长文本、大段发言
     */
    @Column(name = "content", columnDefinition = "TEXT", nullable = false)
    private String content;

    /**
     * 消息发送时间，LocalDateTime精确时分秒
     * 分页查询、历史消息排序核心依据
     */
    @Column(name = "send_time", nullable = false)
    private LocalDateTime sendTime;

    /**
     * 当前剧情幕数，仅标记本条消息发送时所处阶段
     * 存储不分幕，仅前端可根据该字段过滤展示对应幕对话
     */
    @Column(name = "stage_id", nullable = false)
    private Integer stageId;

    /**
     * 消息类型
     * 0 = 普通玩家聊天消息
     * 1 = 系统提示消息（切换幕、搜证、投票、决斗等全局通知）
     */
    @Column(name = "msg_type", nullable = false)
    private Integer msgType;
}
