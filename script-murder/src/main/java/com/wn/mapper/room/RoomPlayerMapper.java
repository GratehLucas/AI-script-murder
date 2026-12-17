/**
 * @Author: 鱼
 * @Description:
 * @DateTime: 2026/6/23 11:26
 * @Component:
 **/
package com.wn.mapper.room;


import com.wn.entity.room.RoomPlayerPO;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface RoomPlayerMapper extends JpaRepository<RoomPlayerPO, Long> {

    /**
     * 通过房间ID、角色ID 查询对应用户userId
     */
    Optional<Long> findUserIdByRoomIdAndRoleId(String roomId, Long roleId);

    boolean existsByRoomIdAndUserIdAndLeaveTimeIsNull(String roomId, Long userId);

    RoomPlayerPO findByRoomIdAndUserIdAndLeaveTimeIsNull(String roomId, Long userId);

    long countByRoomIdAndIsReadyAndLeaveTimeIsNull(String roomId, byte b);

    /**
     * 统计房间内还未离开的活跃玩家数量
     */
    long countByRoomIdAndLeaveTimeIsNull(String roomId);

    List<RoomPlayerPO> findByRoomIdAndLeaveTimeIsNull(String roomId);

    RoomPlayerPO findFirstByRoomIdAndLeaveTimeIsNullOrderByJoinTimeAsc(String roomId);

    List<RoomPlayerPO> findByRoomIdAndLeaveTimeIsNullOrderByJoinTimeAsc(String roomId);
}
