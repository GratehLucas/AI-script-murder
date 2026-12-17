package com.wn.entity.community;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "community_post")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PostPO {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 发布者用户ID */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** 帖子标题 */
    @Column(length = 100)
    private String title;

    /** 帖子内容 */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    /** 图片URL，逗号分隔 */
    @Column(length = 2000)
    private String images;

    /** 点赞数 */
    @Column(nullable = false)
    @Builder.Default
    private Integer likes = 0;

    /** 评论数 */
    @Column(nullable = false)
    @Builder.Default
    private Integer comments = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
