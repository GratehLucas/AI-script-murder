
package com.wn.entity.review;

import jakarta.persistence.*;
import lombok.Data;

/**
 * @Author: 弗
 * 剧本固定复盘文本表
 * 每个剧本一条记录，full_review 存储完整不分段复盘文档
 * AI复盘阶段直接读取全部文本一次性广播/展示
 * @DateTime: 2026/6/29 16:50
 * @Component:
 **/
@Entity
@Table(name = "script_review", indexes = {
        @Index(name = "idx_script_id", columnList = "script_id", unique = true)
})
@Data
public class ScriptReview {

    /** 自增主键 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 剧本唯一ID，唯一约束，一个剧本仅一条复盘记录 */
    @Column(name = "script_id", unique = true, nullable = false)
    private Long scriptId;

    /** 剧本名称 */
    @Column(name = "script_name", nullable = false)
    private String scriptName;

    /** 完整复盘全文，不分段，TEXT存完整真相文档 */
    @Column(name = "full_review_text", columnDefinition = "TEXT", nullable = false)
    private String fullReviewText;
}
