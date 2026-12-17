package com.wn.entity.bgm;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;

import java.time.LocalDateTime;

/**
 * 分幕BGM实体类
 * 用于存储分幕BGM信息
 * 包含分幕ID、剧本ID、BGM URL、BGM名称、排序、创建时间等字段
 */
@Data
@Entity
@Table(name = "stage_bgm")
@DynamicInsert
@DynamicUpdate
public class StageBgmPO {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "bgm_id")
    private Long bgmId;

    @Column(name = "stage_id", nullable = false)
    private Long stageId;

    @Column(name = "script_id", nullable = false)
    private Long scriptId;

    @Column(name = "bgm_url", nullable = false, length = 500)
    private String bgmUrl;

    @Column(name = "bgm_name", length = 200)
    private String bgmName;

    @Column(name = "sort_order")
    private Integer sortOrder = 0;

    @Column(name = "create_time", updatable = false)
    private LocalDateTime createTime;

    @PrePersist
    public void prePersist() {
        this.createTime = LocalDateTime.now();
    }
}
