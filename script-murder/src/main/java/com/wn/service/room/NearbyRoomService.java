package com.wn.service.room;


import com.wn.controller.room.dto.NearbyQueryDTO;
import com.wn.controller.room.vo.NearbyRoomVO;

import java.util.List;

/**
 * 附近房间服务
 */
public interface NearbyRoomService {

    /**
     * 添加房间到附近列表
     * @param roomId 房间ID
     * @param latitude 纬度
     * @param longitude 经度
     */
    void addRoomToNearby(String roomId, double latitude, double longitude);

    /**
     * 从附近列表移除房间
     * @param roomId 房间ID
     */
    void removeRoomFromNearby(String roomId);

    /**
     * 查询附近的房间
     * @param queryDTO 查询参数
     * @return 房间列表（按距离从近到远）
     */
    List<NearbyRoomVO> getNearbyRooms(NearbyQueryDTO queryDTO);

    /**
     * 更新房间位置
     * @param roomId 房间ID
     * @param latitude 纬度
     * @param longitude 经度
     */
    void updateRoomLocation(String roomId, double latitude, double longitude);
}