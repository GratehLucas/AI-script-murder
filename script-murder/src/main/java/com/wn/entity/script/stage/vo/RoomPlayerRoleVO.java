package com.wn.entity.script.stage.vo;

/**
 * @Author: 弗
 * @Description:
 * @DateTime: 2026/6/30 11:23
 * @Component:
 **/
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class RoomPlayerRoleVO {
    // room_user_role 字段
    private Long id;
    private String roomId;
    private Long userId;
    private Long scriptId;
    private Long roleId;
    private LocalDateTime createTime;

    // 关联script_role 拿到角色名
    private String roleName;
}
