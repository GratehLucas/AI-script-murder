/**
 * @Author: 弗
 * @Description:
 * @DateTime: 2026/6/29 16:55
 * @Component:
 **/
package com.wn.entity.review;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 房间对局复盘存档实体
 * 仅保留业务必需字段，移除冗余剧本名、角色ID、固定阶段字段
 */
@Entity
@Table(name = "room_archive", indexes = {
        @Index(name = "idx_room_id", columnList = "room_id")
})
@Data
public class RoomArchive {

    /** 自增主键 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 对局唯一roomId，关联房间表、投票表 */
    @Column(name = "room_id", length = 64, nullable = false)
    private String roomId;

    /** 剧本ID，关联剧本固定复盘原文表script_review */
    @Column(name = "script_id", nullable = false)
    private Long scriptId;

    /** 本局完整案件复盘解析全文（不分段，TEXT存储完整真相） */
    @Column(name = "full_review_content", columnDefinition = "TEXT", nullable = false)
    private String fullReviewContent;

    /** 对局开局时间 */
    @Column(name = "game_start_time", nullable = false)
    private LocalDateTime gameStartTime;

    /** 复盘归档完成时间 */
    @Column(name = "game_end_time", nullable = false)
    private LocalDateTime gameEndTime;
}
