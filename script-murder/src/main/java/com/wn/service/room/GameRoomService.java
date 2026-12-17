package com.wn.service.room;

import com.wn.controller.room.vo.RoomDetailVO;
import com.wn.controller.room.vo.RoomPlayerVO;
import com.wn.entity.room.RoomPO;
import com.wn.entity.script.ScriptRolePO;
import com.wn.service.exception.BusinessException;

import java.util.List;

public  interface GameRoomService{

    String createRoom(Long scriptId, String roomName, String password, Long userId) throws BusinessException;

    Object getByRoomNo(String roomNo);

    RoomDetailVO getRoomDetail(String roomId) throws BusinessException;

    RoomDetailVO getRoomDetailByNo(String roomNo) throws BusinessException;

    void transferHost(String roomId, Long targetUserId, Long userId) throws BusinessException;

    void kickPlayer(String roomId, Long targetUserId, Long userId) throws BusinessException;

    void dismissRoom(String roomId, Long userId) throws BusinessException;

    void startGame(String roomId, Long userId) throws BusinessException;

    List<RoomPlayerVO> getRoomPlayers(String roomId);

    void toggleReady(String roomId, Long userId) throws BusinessException;

    void leaveRoom(String roomId, Long userId);

    String joinRoom(String roomNo, String password, Long userId) throws BusinessException;

    RoomPO getByRoomId(String roomId);

    RoomPO findByRoomNo(String roomNo) throws BusinessException;

    List<RoomDetailVO> getRoomList();

    void forceLeaveRoom(String roomId, Long userId);

    List<ScriptRolePO> getAvailableRoles(String roomId);

    void selectRole(String roomId, Long roleId, Long userId);

    int advanceAct(String roomId);

    void unselectRole(String roomId, Long roleId, Long userId);

    /**
     * 检查用户是否被该房间封禁
     * @param roomId 房间ID
     * @param userId 用户ID
     * @return true=被封禁 false=未封禁
     */
    boolean isUserKicked(String roomId, Long userId);

    /**
     * 获取封禁剩余时间（秒）
     * @param roomId 房间ID
     * @param userId 用户ID
     * @return 剩余秒数，0 或负数表示未封禁
     */
    long getKickRemainTime(String roomId, Long userId);

    void stageReady(String roomId, Long userId);

    /**
     * 根据房间ID + 角色ID，查询持有该角色的登录账号userId
     * @param roomId 对局房间ID
     * @param roleId 剧本角色ID
     * @return 玩家登录userId，无匹配返回null
     */
    Long getUserIdByRoleId(String roomId, Long roleId);
}
