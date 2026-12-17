/**
 * @Author: 鱼
 * @Description:查询附近房间参数
 * @DateTime: 2026/6/27 10:39
 * @Component:
 **/


package com.wn.controller.room.dto;

import lombok.Data;

/**
 * 查询附近房间参数
 */
@Data
public class NearbyQueryDTO {

    /**
     * 纬度
     */
    private Double latitude;

    /**
     * 经度
     */
    private Double longitude;

    /**
     * 搜索半径（米），默认 5000
     */
    private Integer radius = 5000;

    /**
     * 页码，默认 1
     */
    private Integer page = 1;

    /**
     * 每页数量，默认 20
     */
    private Integer size = 20;
}