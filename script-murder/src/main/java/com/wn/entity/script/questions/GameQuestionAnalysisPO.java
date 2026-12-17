package com.wn.entity.script.questions;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "game_question_analysis")
public class GameQuestionAnalysisPO {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    //  删掉 @OneToOne 和 question 对象

    //  保留 questionId，去掉 insertable=false, updatable=false
    @Column(name = "question_id", nullable = false)
    private Long questionId;

    @Column(name = "script_id", nullable = false)
    private Long scriptId;

    @Column(name = "role_id", nullable = false)
    private Long roleId;

    @Column(name = "analysis", nullable = false, columnDefinition = "TEXT")
    private String analysis;
}