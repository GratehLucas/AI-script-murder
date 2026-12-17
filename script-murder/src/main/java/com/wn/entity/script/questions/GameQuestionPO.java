/**
 * @Author: 弗
 * @Description:
 * @DateTime: 2026/6/25 16:48
 * @Component:
 **/
package com.wn.entity.script.questions;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Entity
@Table(name = "game_question")
@DynamicInsert
@DynamicUpdate
public class GameQuestionPO {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "script_id", nullable = false)
    private Long scriptId;

    @Column(name = "role_id", nullable = false)
    private Long roleId;

    @Column(name = "question_title", nullable = false)
    private String questionTitle;

    @Column(name = "sort_num", nullable = false)
    private Integer sortNum;

    @Column(name = "create_time", updatable = false)
    private LocalDateTime createTime;

    @Column(name = "update_time")
    private LocalDateTime updateTime;

    //  删掉 optionList 关联属性
    //  删掉 analysis 关联属性

    @PrePersist
    public void preSave() {
        this.createTime = LocalDateTime.now();
        this.updateTime = LocalDateTime.now();
    }

    @PreUpdate
    public void preUpdate() {
        this.updateTime = LocalDateTime.now();
    }
}
