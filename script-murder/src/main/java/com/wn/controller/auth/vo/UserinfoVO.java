package com.wn.controller.auth.vo;

import lombok.Data;

@Data
public class UserinfoVO {
    Long userId;//用户ID
    String username;//用户名
    String nickname;//昵称
    String avatar;//头像
    String refreshToken;//返回给前端的Token
    private Integer userType;  //用户类型（1普通玩家 2主持人 3管理员）
    private Integer status;    // 用户状态
    private String phone;      // 手机号
    private String email;      // 邮箱
    private Integer gender;    // 性别
    private String balance;    // 余额
    private Integer playCount; // 新增：游玩次数
    private String createTime; // 新增：创建时间
}
