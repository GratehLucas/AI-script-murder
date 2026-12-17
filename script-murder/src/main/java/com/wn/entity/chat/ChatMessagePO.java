package com.wn.entity.chat;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;

import java.time.LocalDateTime;

/**
 * @Author: 杜江
 * @Description: 聊天消息实体类
 * @DateTime: 2026/6/24 17:36
 * @Component:
 **/


@Data
@Entity
@Table(name = "chat_message")
@DynamicInsert
@DynamicUpdate
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessagePO {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "room_id")
    private Long roomId;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "npc_role_id")
    private Long npcRoleId;

    @Column(name = "npc_role_name")
    private String npcRoleName;

    @Column(name = "content")
    private String content;

    @Column(name = "role")
    private String role;

    @Column(name = "create_time")
    private LocalDateTime createTime;
}