package com.wn.service.community.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PostResp {
    private Long id;
    private Long userId;
    private String nickname;
    private String avatar;
    private String title;
    private String content;
    private String images;
    private Integer likes;
    private Integer comments;
    /** 当前登录用户是否已点赞 */
    private Boolean liked;
    private LocalDateTime createdAt;
}
