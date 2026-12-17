/**
 * @Author: 鱼
 * @Description:附近房间 VO
 * @DateTime: 2026/6/27 10:38
 * @Component:
 **/
package com.wn.controller.room.vo;

import lombok.Data;

@Data
public class NearbyRoomVO {

    /**
     * 房间ID
     */
    private String roomId;

    /**
     * 房间名
     */
    private String roomName;

    /**
     * 房间号
     */
    private String roomNo;

    /**
     * 剧本ID
     */
    private Long scriptId;

    /**
     * 剧本名
     */
    private String scriptName;

    /**
     * 剧本类型
     */
    private String scriptType;

    /**
     * 房主ID
     */
    private Long hostId;

    /**
     * 房主昵称
     */
    private String hostNickname;

    /**
     * 房主头像
     */
    private String hostAvatar;

    /**
     * 当前人数
     */
    private Integer currentPlayer;

    /**
     * 最大人数
     */
    private Integer maxPlayer;

    /**
     * 房间状态（0等待中 1游戏中 2已结束）
     */
    private Byte roomStatus;

    /**
     * 距离（米）
     */
    private Double distance;

    /**
     * 是否有密码
     */
    private Boolean hasPassword;
}
