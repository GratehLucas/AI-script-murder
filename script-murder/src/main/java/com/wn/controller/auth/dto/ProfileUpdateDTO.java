package com.wn.controller.auth.dto;

import lombok.Data;

@Data
public class ProfileUpdateDTO {
    private String nickname;
    private String phone;
    private String email;
    private Integer gender;
    private String avatar;
}
