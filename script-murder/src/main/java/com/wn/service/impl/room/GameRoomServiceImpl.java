package com.wn.service.impl.room;

import com.wn.controller.enums.room.GameStageEnum;
import com.wn.controller.enums.room.RoomStatusEnum;
import com.wn.controller.room.vo.RoomDetailVO;
import com.wn.controller.room.vo.RoomPlayerVO;
import com.wn.entity.chat.publicAndPrivateChat.dto.ChatMsgDTO;
import com.wn.entity.dm.ScriptReviewPO;
import com.wn.entity.room.RoomPO;
import com.wn.entity.room.RoomPlayerPO;
import com.wn.entity.script.ScriptPO;
import com.wn.entity.script.ScriptRolePO;
import com.wn.entity.script.stage.RoomUserRolePO;
import com.wn.entity.script.stage.ScriptStagePO;
import com.wn.entity.user.Userinfo;
import com.wn.mapper.chat.RoomPrivateChatRepository;
import com.wn.mapper.chat.RoomPublicChatRepository;
import com.wn.mapper.room.RoomMapper;
import com.wn.mapper.room.RoomPlayerMapper;
import com.wn.mapper.script.RoomUserRoleMapper;
import com.wn.mapper.script.ScriptRoleMapper;
import com.wn.mapper.script.ScriptStageMapper;
import com.wn.service.auth.UserService;
import com.wn.service.chat.PublicChatService;
import com.wn.service.dm.DmAgentService;
import com.wn.service.dm.DmScriptService;
import com.wn.service.exception.BusinessException;
import com.wn.service.review.RoomArchiveService;
import com.wn.service.review.ScriptReviewService;
import com.wn.service.room.GameRoomService;
import com.wn.service.room.NearbyRoomService;
import com.wn.service.script.ScriptService;
import com.wn.websocket.WebSocketHandler;
import com.wn.websocket.vo.WsMessage;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class GameRoomServiceImpl implements GameRoomService {
    /**
     * 封禁时长（分钟）
     */
    private static final int KICK_DURATION_MINUTES = 5;

    /**
     * 封禁 Redis Key 前缀
     */
    private static final String KICK_KEY_PREFIX = "room:kick:";
    private final RoomMapper roomMapper;
    private final RoomPlayerMapper roomPlayerMapper;
    private final ScriptService scriptService;
    private final UserService userService;
    private final RedisTemplate<String, Object> redisTemplate;
    private final NearbyRoomService nearbyRoomService;

    private final WebSocketHandler webSocketHandler;

    private static final String STAGE_READY_KEY = "stage:ready:%s:%s"; // roomId:userId
    private static final String STAGE_PROSPECT_CACHE_KEY = "script:prospect:%s:%s"; // scriptId:actNo

    @Resource
    private ScriptRoleMapper scriptRoleMapper;

    @Resource
    private RoomUserRoleMapper roomUserRoleMapper;

    @Resource
    private ScriptStageMapper scriptStageMapper;

    @Resource
    private DmAgentService dmAgentService;

    @Resource
    private RoomPublicChatRepository roomPublicChatRepository;// 公聊消息仓库

    @Resource
    private RoomPrivateChatRepository roomPrivateChatRepository;// 私聊消息仓库

    private final PublicChatService publicChatService;
    private final DmScriptService dmScriptService;
    private final RoomArchiveService roomArchiveService;

    /**
     * 创建房间
     */
    @Override
    public String createRoom(Long scriptId, String roomName, String password, Long userId) throws BusinessException {
        // 校验是否有剧本
        ScriptPO script = scriptService.getById(scriptId);
        if (script == null || script.getStatus() != 1) {
            throw new BusinessException("剧本不存在或已下架");
        }
        // 2. 生成唯一房间号
        String roomNo = generateUniqueRoomNo();
        // 3. 创建房间
        RoomPO room = new RoomPO();
        room.setRoomName(roomName != null ? roomName : script.getScriptName());
        room.setRoomNo(roomNo);
        room.setScriptId(scriptId);
        room.setHostId(userId);
        room.setMaxPlayer(script.getPlayerCount());
        room.setCurrentPlayer(1);
        room.setRoomStatus(RoomStatusEnum.WAITING.getCode());
        room.setCurrentRound(0);
        room.setCurrentStage(GameStageEnum.WAITING.getCode());
        room.setPassword(password);
        roomMapper.save(room);
        // 4. 房主加入
        RoomPlayerPO player = new RoomPlayerPO();
        player.setRoomId(room.getRoomId());
        player.setUserId(userId);
        player.setIsReady((byte) 1);
        player.setIsHost((byte) 1);
        player.setJoinTime(LocalDateTime.now());
        roomPlayerMapper.save(player);
        // 5. 将创建者从大厅切换到房间的 WebSocket 频道
        //    必须在房间对外可见（缓存/广播）之前调用，否则其他玩家 joinRoom
        //    时 roomMembers 中还不存在该房间，broadcastToRoom 会被静默跳过
        webSocketHandler.userEnterRoom(userId, room.getRoomId());  // ← 提前到对外可见之前
        // 6. 缓存
        cacheRoomInfo(room);

//        // ========== 新增：如果开启了附近可见，添加到附近列表 ==========
//        if (nearbyVisible != null && nearbyVisible == 1
//                && latitude != null && longitude != null) {
//            room.setNearbyVisible((byte) 1);
//            room.setLatitude(latitude);
//            room.setLongitude(longitude);
//            roomMapper.save(room);
//
//            nearbyRoomService.addRoomToNearby(room.getRoomId(), latitude, longitude);
//        } else {
//            room.setNearbyVisible((byte) 0);
//            roomMapper.save(room);
//        }
        //创建房间后广播给大厅
        // 7. 创建房间后广播给大厅
        broadcastNewRoom(room);
        return roomNo;
    }

    /**
     * 缓存房间信息
     */
    private void cacheRoomInfo(RoomPO room) {
        String key = "room:info:" + room.getRoomId();
        redisTemplate.opsForValue().set(key, room, 30, TimeUnit.MINUTES);
    }

    /**
     * 生成6位唯一房间号
     */
    private String generateUniqueRoomNo() {
        Random random = new Random();
        for (int i = 0; i < 10; i++) {
            int num = 100000 + random.nextInt(900000);
            String roomNo = String.valueOf(num);
            if (!roomMapper.existsByRoomNo(roomNo)) {
                return roomNo;
            }
        }
        return String.valueOf(System.currentTimeMillis() % 1000000);
    }

    /**
     * 获取列表
     */
    @Override
    public List<RoomDetailVO> getRoomList() {
        List<RoomPO> rooms = roomMapper.findAll();
        return rooms.stream()
                .filter(r -> r.getRoomStatus() != 2)
                .map(this::buildRoomDetailVO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void forceLeaveRoom(String roomId, Long userId) {
        RoomPlayerPO player = roomPlayerMapper
                .findByRoomIdAndUserIdAndLeaveTimeIsNull(roomId, userId);
        if (player == null) {
            return;
        }

        // 直接退出，不校验任何业务规则
        player.setLeaveTime(LocalDateTime.now());
        roomPlayerMapper.save(player);

        RoomPO room = roomMapper.findById(roomId).orElse(null);
        if (room == null) {
            return;
        }

        // 更新房间人数
        room.setCurrentPlayer(Math.max(0, room.getCurrentPlayer() - 1));

        // 如果房主离开，转让给下一个玩家
        if (player.getIsHost() == 1) {
            RoomPlayerPO newHost = roomPlayerMapper
                    .findFirstByRoomIdAndLeaveTimeIsNullOrderByJoinTimeAsc(roomId);
            if (newHost != null) {
                newHost.setIsHost((byte) 1);
                roomPlayerMapper.save(newHost);
                room.setHostId(newHost.getUserId());
            }
        }

        // 如果房间没人了，标记结束
        if (room.getCurrentPlayer() == 0) {
            room.setRoomStatus(RoomStatusEnum.ENDED.getCode());
            room.setEndTime(LocalDateTime.now());
            roomMapper.save(room);
        } else {
            roomMapper.save(room);
        }

        cacheRoomInfo(room);
        broadcastPlayerLeave(roomId, userId);
        broadcastRoomUpdate(room);
        webSocketHandler.userLeaveRoom(userId, roomId);
    }

    /**
     * 检查用户是否被封禁
     */
    @Override
    public boolean isUserKicked(String roomId, Long userId) {
        String key = KICK_KEY_PREFIX + roomId;

        Object expireTimeObj = redisTemplate.opsForHash().get(key, String.valueOf(userId));
        if (expireTimeObj == null) {
            return false;
        }

        try {
            long expireTime = Long.parseLong(expireTimeObj.toString());
            // 如果过期时间大于当前时间，说明还在封禁期
            return expireTime > System.currentTimeMillis();
        } catch (NumberFormatException e) {
            return false;
        }
    }


    /**
     * 获取封禁剩余时间（秒）
     */
    @Override
    public long getKickRemainTime(String roomId, Long userId) {
        String key = KICK_KEY_PREFIX + roomId;

        Object expireTimeObj = redisTemplate.opsForHash().get(key, String.valueOf(userId));
        if (expireTimeObj == null) {
            return 0;
        }

        try {
            long expireTime = Long.parseLong(expireTimeObj.toString());
            long remain = (expireTime - System.currentTimeMillis()) / 1000;
            return Math.max(0, remain);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * 根据房间号查房间
     */
    @Override
    public RoomPO getByRoomNo(String roomNo) {
        return roomMapper.findByRoomNo(roomNo).orElse(null);
    }

    /**
     * 获取房间详情
     */
    @Override
    public RoomDetailVO getRoomDetail(String roomId) throws BusinessException {
        RoomPO room = roomMapper.findById(roomId).orElse(null);
        if (room == null) {
            throw new BusinessException("房间不存在");
        }
        return buildRoomDetailVO(room);
    }

    /**
     * 构建房间详情VO
     */
    private RoomDetailVO buildRoomDetailVO(RoomPO room) {
        RoomDetailVO vo = new RoomDetailVO();
        vo.setRoomId(room.getRoomId());
        vo.setRoomNo(room.getRoomNo());
        vo.setRoomName(room.getRoomName());
        vo.setRoomStatus(room.getRoomStatus() != null ? (int) room.getRoomStatus() : 0);
        vo.setCurrentStage(room.getCurrentStage());
        vo.setCurrentRound(room.getCurrentRound());
        vo.setScriptId(room.getScriptId());
        vo.setHostId(room.getHostId());
        vo.setHasPassword(room.getPassword() != null && !room.getPassword().isEmpty());
        ScriptPO script = scriptService.getById(room.getScriptId());
        if (script != null) {
            vo.setScriptName(script.getScriptName());
            vo.setScriptCover(script.getCoverImage());
            vo.setScriptType(script.getScriptType());
            vo.setPlayerCount(script.getPlayerCount());
        }
        Userinfo host = userService.getById(room.getHostId());
        if (host != null) {
            vo.setHostNickname(host.getNickname());
            vo.setHostAvatar(host.getAvatar());
        }
        List<RoomPlayerVO> players = getRoomPlayers(room.getRoomId());
        vo.setPlayers(players);
        vo.setCurrentPlayer(players != null ? players.size() : 0);
        return vo;
    }

    /**
     * 根据房间号获取详情
     */
    @Override
    public RoomDetailVO getRoomDetailByNo(String roomNo) throws BusinessException {
        RoomPO room = roomMapper.findByRoomNo(roomNo).orElse(null);
        if (room == null) {
            throw new BusinessException("房间不存在");
        }
        return buildRoomDetailVO(room);
    }

    /**
     * 转让房主（对外）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void transferHost(String roomId, Long targetUserId, Long userId) throws BusinessException {
        RoomPO room = roomMapper.findById(roomId).orElse(null);
        if (room == null) {
            throw new BusinessException("房间不存在");
        }

        if (!room.getHostId().equals(userId)) {
            throw new BusinessException("只有房主才能转让");
        }
        RoomPlayerPO target = roomPlayerMapper
                .findByRoomIdAndUserIdAndLeaveTimeIsNull(roomId, targetUserId);
        if (target == null) {
            throw new BusinessException("目标玩家不在房间内");
        }
        RoomPlayerPO oldHost = roomPlayerMapper
                .findByRoomIdAndUserIdAndLeaveTimeIsNull(roomId, userId);
        if (oldHost != null) {
            oldHost.setIsHost((byte) 0);
            roomPlayerMapper.save(oldHost);
        }

        target.setIsHost((byte) 1);
        roomPlayerMapper.save(target);

        room.setHostId(targetUserId);
        roomMapper.save(room);

        // 转让房主后广播
        broadcastHostTransfer(roomId, targetUserId);
    }

    /**
     * 踢人
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void kickPlayer(String roomId, Long targetUserId, Long userId) throws BusinessException {
        RoomPO room = roomMapper.findById(roomId).orElse(null);
        if (room == null) {
            throw new BusinessException("房间不存在");
        }

        if (!room.getHostId().equals(userId)) {
            throw new BusinessException("只有房主才能踢人");
        }

        if (targetUserId.equals(userId)) {
            throw new BusinessException("不能踢自己");
        }

        leaveRoom(roomId, targetUserId);
        //新增：加入封禁列表
        addToKickList(roomId, targetUserId);

        // 给被踢的人发私聊通知
        sendKickNotification(targetUserId, roomId);
    }

    /**
     * 把用户加入封禁列表
     */
    private void addToKickList(String roomId, Long userId) {
        String key = KICK_KEY_PREFIX + roomId;
        long expireTime = System.currentTimeMillis() + KICK_DURATION_MINUTES * 60 * 1000L;

        // 存入 Hash
        redisTemplate.opsForHash().put(key, String.valueOf(userId), String.valueOf(expireTime));

        // 设置整个 Key 的过期时间（比封禁时长多一点，防止边缘情况）
        redisTemplate.expire(key, KICK_DURATION_MINUTES + 1, java.util.concurrent.TimeUnit.MINUTES);

        System.out.println("=== 封禁：房间 " + roomId + " 封禁用户 " + userId + "，时长 " + KICK_DURATION_MINUTES + " 分钟 ===");
    }

    /**
     * 解散房间
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void dismissRoom(String roomId, Long userId) throws BusinessException {
        RoomPO room = roomMapper.findById(roomId).orElse(null);
        if (room == null) {
            throw new BusinessException("房间不存在");
        }

        if (!room.getHostId().equals(userId)) {
            throw new BusinessException("只有房主才能解散房间");
        }

        room.setRoomStatus(RoomStatusEnum.ENDED.getCode());
        room.setEndTime(LocalDateTime.now());
        roomMapper.save(room);

        List<RoomPlayerPO> players = roomPlayerMapper
                .findByRoomIdAndLeaveTimeIsNull(roomId);

        for (RoomPlayerPO player : players) {
            player.setLeaveTime(LocalDateTime.now());
            roomPlayerMapper.save(player);
        }

        // 清理房间聊天记录（公聊、私聊、NPC对话、Redis缓存）
        cleanRoomChat(roomId);
        // 从附近房间列表中移除
        nearbyRoomService.removeRoomFromNearby(roomId);

        // 解散房间后广播
        // 广播给房间内的人
        broadcastRoomDismiss(roomId);
        // 广播给大厅
        broadcastRoomDismissToLobby(roomId);
    }

    /**
     * 清理房间聊天数据（仅清理公聊和私聊消息，保留 NPC 对话记录和 Redis 上下文缓存以便复用）
     * 使用场景：房间解散时清理聊天记录
     */
    private void cleanRoomChat(String roomId) {
        log.info("===== 开始清理房间 {} 聊天数据 =====", roomId);
        try {
            int beforePublic = roomPublicChatRepository.countByRoomId(roomId);
            log.info("清理前公聊消息数：{}", beforePublic);
            roomPublicChatRepository.deleteByRoomId(roomId);
            log.info("已删除公聊消息，roomId={}", roomId);
        } catch (Exception e) {
            log.warn("清理房间 {} 公聊消息失败: {}", roomId, e.getMessage());
        }

        try {
            int beforePrivate = roomPrivateChatRepository.countByRoomId(roomId);
            log.info("清理前私聊消息数：{}", beforePrivate);
            roomPrivateChatRepository.deleteByRoomId(roomId);
            log.info("已删除私聊消息，roomId={}", roomId);
        } catch (Exception e) {
            log.warn("清理房间 {} 私聊消息失败: {}", roomId, e.getMessage());
        }
        log.info("===== 房间 {} 清理完毕（NPC 记录已保留）=====", roomId);
    }

    /**
     * 开始游戏
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void startGame(String roomId, Long userId) throws BusinessException {
        RoomPO room = roomMapper.findById(roomId).orElse(null);
        if (room == null) {
            throw new BusinessException("房间不存在");
        }

        if (!room.getHostId().equals(userId)) {
            throw new BusinessException("只有房主才能开始游戏");
        }

        if (!RoomStatusEnum.WAITING.getCode().equals(room.getRoomStatus())) {
            throw new BusinessException("当前状态无法开始游戏");
        }

        if (room.getCurrentPlayer() < 2) {
            throw new BusinessException("至少需要2名玩家才能开始");
        }

        long readyCount = roomPlayerMapper.countByRoomIdAndIsReadyAndLeaveTimeIsNull(
                roomId, (byte) 1
        );
        if (readyCount < room.getCurrentPlayer()) {
            throw new BusinessException("还有玩家未准备");
        }

        room.setRoomStatus(RoomStatusEnum.PLAYING.getCode());
        room.setCurrentStage("selecting");
        room.setCurrentRound(1);
        room.setStartTime(LocalDateTime.now());
        roomMapper.save(room);
        cacheRoomInfo(room);

        // 广播给房间内的人：游戏开始
        broadcastGameStart(roomId);
        // 广播给大厅：房间状态变了
        broadcastRoomUpdate(room);
        //新增：广播选角色阶段开始
        broadcastStageChange(roomId, "selecting");
        // 发送欢迎消息
        sendWelcomeMessage(roomId, room.getScriptId());

        System.out.println("游戏已开始，房间ID：" + roomId + "，状态：" + room.getRoomStatus());
    }

    private void sendWelcomeMessage(String roomId, Long scriptId) {
        ScriptPO script = scriptService.getById(scriptId);
        String scriptName = script != null ? script.getScriptName() : "未知剧本";
        String welcomeMsg = "欢迎来到《" + scriptName + "》剧本杀！\n\n请各位玩家阅读自己的角色剧本，准备开始游戏。\n祝大家玩得开心！";

        // ===== 保存到数据库 =====
        try {
            RoomPO roomPO = roomMapper.findById(roomId).orElse(null);
            if (roomPO != null) {
                ChatMsgDTO dto = new ChatMsgDTO();
                dto.setMsgId(java.util.UUID.randomUUID().toString());
                dto.setSenderRoleId(0L);
                dto.setSenderName("系统");
                dto.setContent(welcomeMsg);
                dto.setSendTime(java.time.LocalDateTime.now());
                dto.setStageId(0);
                dto.setMsgType(1);
                publicChatService.savePublicMsg(dto, roomPO.getRoomNo());
            }
        } catch (Exception e) {
            log.error("保存欢迎消息失败", e);
        }

        // WebSocket 广播（原有代码不变）
        Map<String, Object> data = new HashMap<>();
        data.put("message", welcomeMsg);
        data.put("scriptId", scriptId);
        data.put("scriptName", scriptName);

        WsMessage<Map<String, Object>> message = WsMessage.<Map<String, Object>>builder()
                .type("welcome")
                .data(data)
                .timestamp(System.currentTimeMillis())
                .build();
        webSocketHandler.broadcastToRoom(roomId, message);
    }


    // 新增广播方法
    private void broadcastStageChange(String roomId, String stage) {
        Map<String, Object> data = new HashMap<>();
        data.put("stage", stage);

        WsMessage<Map<String, Object>> message = WsMessage.<Map<String, Object>>builder()
                .type("stage_change")
                .data(data)
                .timestamp(System.currentTimeMillis())
                .build();
        webSocketHandler.broadcastToRoom(roomId, message);
    }

    private void broadcastReview(String roomId, String reviewContent) {
        Map<String, Object> data = new HashMap<>();
        data.put("aiSummary", reviewContent);
        data.put("message", "游戏已结束，进入复盘阶段");
        WsMessage<Map<String, Object>> message = WsMessage.<Map<String, Object>>builder()
                .type("review")
                .data(data)
                .timestamp(System.currentTimeMillis())
                .build();
        webSocketHandler.broadcastToRoom(roomId, message);
    }

    private void broadcastGameEnded(String roomId) {
        Map<String, Object> data = new HashMap<>();
        data.put("roomId", roomId);
        data.put("message", "游戏已结束");
        WsMessage<Map<String, Object>> message = WsMessage.<Map<String, Object>>builder()
                .type("game_ended")
                .data(data)
                .timestamp(System.currentTimeMillis())
                .build();
        webSocketHandler.broadcastToRoom(roomId, message);
    }

    /**
     * 获取房间内未被选角色
     *
     * @param roomId
     * @return
     */
    @Override
    public List<ScriptRolePO> getAvailableRoles(String roomId) {
        RoomPO room = roomMapper.findById(roomId)
                .orElseThrow(() -> new BusinessException("房间不存在"));

        List<ScriptRolePO> allRoles = scriptRoleMapper.findByScriptId(room.getScriptId());
        List<RoomPlayerPO> players = roomPlayerMapper.findByRoomIdAndLeaveTimeIsNull(roomId);

        Set<Long> takenRoleIds = players.stream()
                .filter(p -> p.getRoleId() != null)
                .map(RoomPlayerPO::getRoleId)
                .collect(Collectors.toSet());

        // ✅ 返回所有角色，标记 taken 字段
        allRoles.forEach(role -> {
            role.setTaken(takenRoleIds.contains(role.getRoleId()));
        });

        return allRoles;
    }

    @Override
    @Transactional
    public void selectRole(String roomId, Long roleId, Long userId) {
        RoomPO room = roomMapper.findById(roomId).orElseThrow(
                () -> new BusinessException("房间不存在")
        );

        if (!"selecting".equals(room.getCurrentStage())) {
            throw new BusinessException("当前不是选角色阶段");
        }

        RoomPlayerPO player = roomPlayerMapper.findByRoomIdAndUserIdAndLeaveTimeIsNull(roomId, userId);
        if (player == null) {
            throw new BusinessException("玩家不在房间内");
        }

        if (player.getRoleId() != null) {
            throw new BusinessException("已选择角色，不能更改");
        }

        // Redis 分布式锁：同一房间同一角色同时只能有一个人选
        String lockKey = "room:role:lock:" + roomId + ":" + roleId;
        Boolean locked = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", 10, TimeUnit.SECONDS);
        if (!Boolean.TRUE.equals(locked)) {
            throw new BusinessException("该角色正在被选择中，请稍后再试");
        }

        // 标记是否需要释放锁
        final boolean[] needUnlock = {true};

        try {
            // 再次检查角色是否已被选（双重检查）
            List<RoomPlayerPO> players = roomPlayerMapper.findByRoomIdAndLeaveTimeIsNull(roomId);
            boolean taken = players.stream()
                    .filter(p -> !p.getUserId().equals(userId))
                    .anyMatch(p -> roleId.equals(p.getRoleId()));
            if (taken) {
                throw new BusinessException("该角色已被选择");
            }

            // 分配角色
            player.setRoleId(roleId);
            roomPlayerMapper.save(player);

            // 保存到 RoomUserRolePO
            RoomUserRolePO rur = new RoomUserRolePO();
            rur.setRoomId(roomId);
            rur.setUserId(userId);
            rur.setScriptId(room.getScriptId());
            rur.setRoleId(roleId);
            roomUserRoleMapper.save(rur);

            // 检查是否全部选完
            List<RoomPlayerPO> allPlayers = roomPlayerMapper.findByRoomIdAndLeaveTimeIsNull(roomId);
            boolean allSelected = allPlayers.stream().allMatch(p -> p.getRoleId() != null);

            // 注册事务同步：事务提交后再释放锁、广播消息
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        // 事务提交成功后释放锁
                        redisTemplate.delete(lockKey);
                        needUnlock[0] = false;

                        // 事务提交后再广播
                        broadcastRoleSelected(roomId, userId, roleId);

                        if (allSelected) {
                            broadcastAllSelected(roomId);
                        }
                    }

                    @Override
                    public void afterCompletion(int status) {
                        // 事务回滚或完成后确保释放锁
                        if (needUnlock[0]) {
                            redisTemplate.delete(lockKey);
                            needUnlock[0] = false;
                        }
                    }
                });
            } else {
                // 没有事务环境，直接释放锁和广播
                redisTemplate.delete(lockKey);
                needUnlock[0] = false;
                broadcastRoleSelected(roomId, userId, roleId);
                if (allSelected) {
                    broadcastAllSelected(roomId);
                }
            }
        } catch (RuntimeException e) {
            // 异常时立即释放锁
            if (needUnlock[0]) {
                redisTemplate.delete(lockKey);
                needUnlock[0] = false;
            }
            throw e;
        }
    }

    private void broadcastAllSelected(String roomId) {
        Map<String, Object> data = new HashMap<>();
        data.put("message", "所有玩家已选完角色，即将进入阅读剧本阶段");
        data.put("allSelected", true);

        WsMessage<Map<String, Object>> message = WsMessage.<Map<String, Object>>builder()
                .type("all_selected")
                .data(data)
                .timestamp(System.currentTimeMillis())
                .build();
        webSocketHandler.broadcastToRoom(roomId, message);
    }

    /**
     * 内部推进阶段方法：只更新数据库状态，不广播、不调用AI
     * @return 新的幕数，进入复盘阶段返回 -1
     */
    private int advanceActInternal(String roomId) {
        RoomPO room = roomMapper.findById(roomId)
                .orElseThrow(() -> new BusinessException("房间不存在"));

        // 如果是 selecting 阶段，直接推进到 reading
        if ("selecting".equals(room.getCurrentStage())) {
            room.setCurrentStage("reading");
            room.setCurrentRound(1);
            roomMapper.save(room);
            cacheRoomInfo(room);
            return 1;
        }

        // 其他阶段走分幕推进
        List<ScriptStagePO> stages = scriptStageMapper.findByScriptIdOrderByStageNoAsc(room.getScriptId());
        if (stages.isEmpty()) {
            throw new BusinessException("该剧本没有分幕");
        }

        int currentAct = room.getCurrentRound() == null ? 0 : room.getCurrentRound();
        if (currentAct >= stages.size()) {
            // 进入复盘阶段（只更新状态，不生成复盘内容）
            room.setCurrentStage("review");
            roomMapper.save(room);
            cacheRoomInfo(room);
            return -1;
        }

        int newAct = currentAct + 1;
        room.setCurrentRound(newAct);
        ScriptStagePO nextStage = stages.get(newAct - 1);
        room.setCurrentStage(nextStage.getUnlockStage());

        roomMapper.save(room);
        cacheRoomInfo(room);

        return newAct;
    }

    // 复盘总结由其他团队负责生成

    @Override
    @Transactional
    public int advanceAct(String roomId) {
        RoomPO room = roomMapper.findById(roomId)
                .orElseThrow(() -> new BusinessException("房间不存在"));

        // ✅ 如果是 selecting 阶段，直接推进到 reading
        if ("selecting".equals(room.getCurrentStage())) {
            room.setCurrentStage("reading");
            room.setCurrentRound(1);
            roomMapper.save(room);
            cacheRoomInfo(room);

            final Long scriptId = room.getScriptId();
            // 事务提交后再广播和发送章节前景
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        broadcastStageChange(roomId, "reading");
                        sendStageProspectAsync(roomId, scriptId, 1, "阅读剧本");
                    }
                });
            } else {
                broadcastStageChange(roomId, "reading");
                sendStageProspectAsync(roomId, scriptId, 1, "阅读剧本");
            }
            return 1;
        }

        // 其他阶段走分幕推进
        List<ScriptStagePO> stages = scriptStageMapper.findByScriptIdOrderByStageNoAsc(room.getScriptId());
        if (stages.isEmpty()) {
            throw new BusinessException("该剧本没有分幕");
        }

        int currentAct = room.getCurrentRound() == null ? 0 : room.getCurrentRound();
        if (currentAct >= stages.size()) {
            // ========== 最后一幕结束，进入复盘阶段 ==========

            // 1. 生成复盘内容（优先用创作者工作台的 dm_script_review，没有就用 AI 生成）
            String reviewContent = null;
            ScriptReviewPO scriptReview = dmScriptService.getScriptReview(room.getScriptId());
            if (scriptReview != null && scriptReview.getFullReview() != null && !scriptReview.getFullReview().isBlank()) {
                reviewContent = scriptReview.getFullReview();
                log.info("使用创作者工作台复盘内容");

                // 保存复盘消息到数据库
                try {
                    RoomPO roomPO = roomMapper.findById(roomId).orElse(null);
                    if (roomPO != null) {
                        ChatMsgDTO dto = new ChatMsgDTO();
                        dto.setMsgId(java.util.UUID.randomUUID().toString());
                        dto.setSenderRoleId(0L);
                        dto.setSenderName("DM");
                        dto.setContent("游戏复盘\n\n" + reviewContent);
                        dto.setSendTime(java.time.LocalDateTime.now());
                        dto.setStageId(99);
                        dto.setMsgType(1);
                        publicChatService.savePublicMsg(dto, roomPO.getRoomNo());
                    }
                } catch (Exception e) {
                    log.error("保存复盘消息失败", e);
                }

                // 更新房间状态
                room.setRoomStatus(RoomStatusEnum.ENDED.getCode());
                room.setCurrentStage("review");
                room.setEndTime(LocalDateTime.now());
                roomMapper.save(room);
                cacheRoomInfo(room);

                // 存档复盘快照
                try {
                    roomArchiveService.createRoomArchive(
                            roomId, room.getScriptId(), reviewContent,
                            room.getStartTime(), LocalDateTime.now()
                    );
                    log.info("复盘存档成功, roomId={}", roomId);
                } catch (Exception e) {
                    log.error("保存复盘存档失败", e);
                }

                // 事务提交后广播
                final String finalReviewContent = reviewContent;
                if (TransactionSynchronizationManager.isSynchronizationActive()) {
                    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            broadcastReview(roomId, finalReviewContent);
                            broadcastGameEnded(roomId);
                        }
                    });
                } else {
                    broadcastReview(roomId, reviewContent);
                    broadcastGameEnded(roomId);
                }
            } else {
                // 没有创作者复盘，异步生成AI总结，不阻塞阶段推进
                log.info("使用AI异步生成复盘内容, roomId={}", roomId);

                // 先更新房间状态（立即完成，不阻塞）
                room.setRoomStatus(RoomStatusEnum.ENDED.getCode());
                room.setCurrentStage("review");
                room.setEndTime(LocalDateTime.now());
                roomMapper.save(room);
                cacheRoomInfo(room);

                // 事务提交后广播 game_ended，再异步生成AI复盘
                if (TransactionSynchronizationManager.isSynchronizationActive()) {
                    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            // 先广播游戏结束
                            broadcastGameEnded(roomId);

                            // 先发一条占位消息，提示AI正在生成
                            broadcastReview(roomId, "AI正在复盘生成中，请稍候...");

                            // 异步生成AI复盘（不阻塞任何请求）
                            new Thread(() -> {
                                try {
                                    log.info("开始异步生成AI复盘, roomId={}", roomId);
                                    String aiReview = dmAgentService.generateGameSummary(roomId, room.getScriptId());

                                    // 保存复盘消息到数据库
                                    RoomPO roomPO = roomMapper.findById(roomId).orElse(null);
                                    if (roomPO != null) {
                                        ChatMsgDTO dto = new ChatMsgDTO();
                                        dto.setMsgId(java.util.UUID.randomUUID().toString());
                                        dto.setSenderRoleId(0L);
                                        dto.setSenderName("DM");
                                        dto.setContent("游戏复盘\n\n" + aiReview);
                                        dto.setSendTime(java.time.LocalDateTime.now());
                                        dto.setStageId(99);
                                        dto.setMsgType(1);
                                        publicChatService.savePublicMsg(dto, roomPO.getRoomNo());
                                    }

                                    // 存档复盘快照
                                    try {
                                        roomArchiveService.createRoomArchive(
                                                roomId, room.getScriptId(), aiReview,
                                                room.getStartTime(), LocalDateTime.now()
                                        );
                                        log.info("AI复盘存档成功, roomId={}", roomId);
                                    } catch (Exception e) {
                                        log.error("保存AI复盘存档失败", e);
                                    }

                                    // 广播复盘消息
                                    broadcastReview(roomId, aiReview);
                                    log.info("AI复盘生成完成, roomId={}", roomId);
                                } catch (Exception e) {
                                    log.error("异步生成AI复盘失败", e);
                                }
                            }, "review-generate-" + roomId).start();
                        }
                    });
                } else {
                    // 没有事务环境，直接广播game_ended并异步生成
                    broadcastGameEnded(roomId);
                    broadcastReview(roomId, "AI正在复盘生成中，请稍候...");
                    new Thread(() -> {
                        try {
                            log.info("开始异步生成AI复盘, roomId={}", roomId);
                            String aiReview = dmAgentService.generateGameSummary(roomId, room.getScriptId());
                            RoomPO roomPO = roomMapper.findById(roomId).orElse(null);
                            if (roomPO != null) {
                                ChatMsgDTO dto = new ChatMsgDTO();
                                dto.setMsgId(java.util.UUID.randomUUID().toString());
                                dto.setSenderRoleId(0L);
                                dto.setSenderName("DM");
                                dto.setContent("游戏复盘\n\n" + aiReview);
                                dto.setSendTime(java.time.LocalDateTime.now());
                                dto.setStageId(99);
                                dto.setMsgType(1);
                                publicChatService.savePublicMsg(dto, roomPO.getRoomNo());
                            }
                            try {
                                roomArchiveService.createRoomArchive(
                                        roomId, room.getScriptId(), aiReview,
                                        room.getStartTime(), LocalDateTime.now()
                                );
                            } catch (Exception e) {
                                log.error("保存AI复盘存档失败", e);
                            }
                            broadcastReview(roomId, aiReview);
                            log.info("AI复盘生成完成, roomId={}", roomId);
                        } catch (Exception e) {
                            log.error("异步生成AI复盘失败", e);
                        }
                    }, "review-generate-" + roomId).start();
                }
            }

            // 游戏自然结束，返回当前轮次
            return room.getCurrentRound();
        }

        // ========== 正常推进到下一幕 ==========
        int newAct = currentAct + 1;
        room.setCurrentRound(newAct);
        ScriptStagePO nextStage = stages.get(newAct - 1);
        room.setCurrentStage(nextStage.getUnlockStage());

        roomMapper.save(room);
        cacheRoomInfo(room);

        final String nextStageName = nextStage.getStageName();
        final String nextStageUnlock = nextStage.getUnlockStage();
        final Long scriptId = room.getScriptId();

        // 事务提交后再广播和发送章节前景（异步发送，避免阻塞）
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    broadcastStageChange(roomId, nextStageUnlock);
                    sendStageProspectAsync(roomId, scriptId, newAct, nextStageName);
                }
            });
        } else {
            broadcastStageChange(roomId, nextStageUnlock);
            sendStageProspectAsync(roomId, scriptId, newAct, nextStageName);
        }

        return newAct;
    }

    private void sendStageProspect(String roomId, Long scriptId, int actNo, String stageName) {
        try {
            // 先查缓存
            String cacheKey = String.format(STAGE_PROSPECT_CACHE_KEY, scriptId, actNo);
            String prospect = null;
            boolean fromCache = false;
            try {
                Object cached = redisTemplate.opsForValue().get(cacheKey);
                if (cached != null) {
                    prospect = (String) cached;
                    fromCache = true;
                    log.info("章节前景命中缓存, scriptId={}, act={}", scriptId, actNo);
                }
            } catch (Exception e) {
                log.warn("读取章节前景缓存失败", e);
            }

            // 没有缓存，先发"DM正在思考..."提示
            if (!fromCache) {
                Map<String, Object> thinkingData = new HashMap<>();
                thinkingData.put("type", "dm_thinking");
                thinkingData.put("stage", actNo);
                thinkingData.put("stageName", stageName);
                thinkingData.put("content", "DM正在思考...");
                thinkingData.put("timestamp", System.currentTimeMillis());

                WsMessage<Map<String, Object>> thinkingMsg = WsMessage.<Map<String, Object>>builder()
                        .type("dm_thinking")
                        .data(thinkingData)
                        .timestamp(System.currentTimeMillis())
                        .build();
                webSocketHandler.broadcastToRoom(roomId, thinkingMsg);
            }

            // 生成（或直接用缓存）
            if (prospect == null) {
                prospect = generateStageProspect(roomId, scriptId, actNo, stageName);
            }
            String fullContent = "第" + actNo + "幕《" + stageName + "》\n\n" + prospect;

            // ===== 保存到数据库 =====
            try {
                RoomPO roomPO = roomMapper.findById(roomId).orElse(null);
                if (roomPO != null) {
                    ChatMsgDTO dto = new ChatMsgDTO();
                    dto.setMsgId(java.util.UUID.randomUUID().toString());
                    dto.setSenderRoleId(0L);
                    dto.setSenderName("DM");
                    dto.setContent(fullContent);
                    dto.setSendTime(java.time.LocalDateTime.now());
                    dto.setStageId(actNo);
                    dto.setMsgType(1);
                    publicChatService.savePublicMsg(dto, roomPO.getRoomNo());
                }
            } catch (Exception e) {
                log.error("保存章节前景失败", e);
            }

            // WebSocket 广播
            Map<String, Object> data = new HashMap<>();
            data.put("type", "dm_message");
            data.put("stage", actNo);
            data.put("stageName", stageName);
            data.put("content", prospect);
            data.put("timestamp", System.currentTimeMillis());

            WsMessage<Map<String, Object>> message = WsMessage.<Map<String, Object>>builder()
                    .type("dm_message")
                    .data(data)
                    .timestamp(System.currentTimeMillis())
                    .build();
            webSocketHandler.broadcastToRoom(roomId, message);

            log.info("AI DM 发送章节前景, roomId={}, act={}, stageName={}, fromCache={}",
                    roomId, actNo, stageName, fromCache);

        } catch (Exception e) {
            log.error("发送章节前景失败", e);
        }
    }

    /**
     * 异步发送章节前景（AI生成较慢，避免阻塞主流程）
     */
    private void sendStageProspectAsync(String roomId, Long scriptId, int actNo, String stageName) {
        new Thread(() -> {
            try {
                sendStageProspect(roomId, scriptId, actNo, stageName);
            } catch (Exception e) {
                log.error("异步发送章节前景失败", e);
            }
        }, "stage-prospect-" + roomId + "-" + actNo).start();
    }

    // 预生成功能已移除（AI服务连接不稳定，改为按需生成后缓存）

    private String generateStageProspect(String roomId, Long scriptId, int actNo, String stageName) {
        // 先查 Redis 缓存
        String cacheKey = String.format(STAGE_PROSPECT_CACHE_KEY, scriptId, actNo);
        try {
            Object cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached != null) {
                log.info("章节前景命中缓存, scriptId={}, act={}", scriptId, actNo);
                return (String) cached;
            }
        } catch (Exception e) {
            log.warn("读取章节前景缓存失败", e);
        }

        try {
            // 调用 AI 生成章节前景
            String prospect = dmAgentService.generateStageProspect(roomId, scriptId, actNo, stageName);

            // 写入 Redis 缓存（24小时过期）
            try {
                redisTemplate.opsForValue().set(cacheKey, prospect, 24, TimeUnit.HOURS);
                log.info("章节前景已缓存, scriptId={}, act={}", scriptId, actNo);
            } catch (Exception e) {
                log.warn("写入章节前景缓存失败", e);
            }

            return prospect;
        } catch (Exception e) {
            log.error("生成章节前景失败", e);
            return "第" + actNo + "幕：" + stageName + "\n\n请各位玩家阅读自己的角色剧本，准备开始游戏。";
        }
    }

    @Override
    @Transactional
    public void unselectRole(String roomId, Long roleId, Long userId) {
        RoomPO room = roomMapper.findById(roomId)
                .orElseThrow(() -> new BusinessException("房间不存在"));

        if (!"selecting".equals(room.getCurrentStage())) {
            throw new BusinessException("当前不是选角色阶段");
        }

        RoomPlayerPO player = roomPlayerMapper
                .findByRoomIdAndUserIdAndLeaveTimeIsNull(roomId, userId);
        if (player == null) {
            throw new BusinessException("玩家不在房间内");
        }

        // 校验是否选的就是这个角色
        if (player.getRoleId() == null || !player.getRoleId().equals(roleId)) {
            throw new BusinessException("你没有选择该角色");
        }

        // 清空角色
        player.setRoleId(null);
        roomPlayerMapper.save(player);

        // 删除 RoomUserRolePO
        RoomUserRolePO rur = roomUserRoleMapper
                .findByRoomIdAndUserId(roomId, userId)
                .orElse(null);
        if (rur != null) {
            roomUserRoleMapper.delete(rur);
        }

        // 广播角色取消选择
        broadcastRoleUnselected(roomId, userId, roleId);
    }

    @Override
    @Transactional
    public void stageReady(String roomId, Long userId) {
        RoomPO room = roomMapper.findById(roomId)
                .orElseThrow(() -> new BusinessException("房间不存在"));

        RoomPlayerPO player = roomPlayerMapper
                .findByRoomIdAndUserIdAndLeaveTimeIsNull(roomId, userId);
        if (player == null) {
            throw new BusinessException("玩家不在房间内");
        }

        // 选角阶段：必须先选角色才能就绪
        if ("selecting".equals(room.getCurrentStage()) && player.getRoleId() == null) {
            throw new BusinessException("请先选择角色");
        }

        String key = String.format(STAGE_READY_KEY, roomId, userId);
        Boolean isReady = redisTemplate.hasKey(key);

        if (Boolean.TRUE.equals(isReady)) {
            redisTemplate.delete(key);
        } else {
            redisTemplate.opsForValue().set(key, "1", 30, TimeUnit.MINUTES);
        }

        boolean nowReady = !Boolean.TRUE.equals(isReady);

        // 检查是否所有玩家都已就绪
        List<RoomPlayerPO> players = roomPlayerMapper.findByRoomIdAndLeaveTimeIsNull(roomId);
        boolean allReady = players.stream().allMatch(p ->
                Boolean.TRUE.equals(redisTemplate.hasKey(String.format(STAGE_READY_KEY, roomId, p.getUserId())))
        );

        final boolean[] willAdvance = {false};
        final String[] nextStage = {null};
        final Long scriptId = room.getScriptId();
        final int[] nextAct = {0};
        final String[] nextStageName = {null};

        if (allReady) {
            // 选角阶段推进前再校验一次：所有人都必须有角色
            if ("selecting".equals(room.getCurrentStage())) {
                boolean allHaveRole = players.stream().allMatch(p -> p.getRoleId() != null);
                if (!allHaveRole) {
                    throw new BusinessException("还有玩家未选择角色，无法开始游戏");
                }
            }

            // 推进阶段
            if ("selecting".equals(room.getCurrentStage())) {
                room.setCurrentStage("reading");
                room.setCurrentRound(1);
                roomMapper.save(room);
                cacheRoomInfo(room);
                willAdvance[0] = true;
                nextStage[0] = "reading";
                nextAct[0] = 1;
                nextStageName[0] = "阅读剧本";
            } else {
                // 调用 advanceAct 内部逻辑（只更新状态，不广播）
                int actResult = advanceActInternal(roomId);
                if (actResult > 0) {
                    willAdvance[0] = true;
                    // 重新查询获取最新状态
                    RoomPO updatedRoom = roomMapper.findById(roomId).orElse(null);
                    if (updatedRoom != null) {
                        nextStage[0] = updatedRoom.getCurrentStage();
                        nextAct[0] = updatedRoom.getCurrentRound();
                        // 找到下一个阶段的名称
                        List<ScriptStagePO> stages = scriptStageMapper.findByScriptIdOrderByStageNoAsc(scriptId);
                        if (nextAct[0] > 0 && nextAct[0] <= stages.size()) {
                            nextStageName[0] = stages.get(nextAct[0] - 1).getStageName();
                        }
                    }
                } else if (actResult == -1) {
                    // 进入复盘阶段
                    willAdvance[0] = true;
                    nextStage[0] = "review";
                    //生成并广播复盘总结
                    try {
                        advanceAct(roomId);
                    } catch (Exception e) {
                        log.error("生成复盘总结失败", e);
                    }
                }
            }
            // 清空所有就绪状态
            players.forEach(p -> {
                redisTemplate.delete(String.format(STAGE_READY_KEY, roomId, p.getUserId()));
            });
        }

        // 注册事务同步：事务提交后再广播
        final boolean finalNowReady = nowReady;
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    // 广播就绪状态变化
                    Map<String, Object> data = new HashMap<>();
                    data.put("userId", userId);
                    data.put("isReady", finalNowReady);
                    data.put("stage", room.getCurrentStage());

                    WsMessage<Map<String, Object>> message = WsMessage.<Map<String, Object>>builder()
                            .type("stage_ready_update")
                            .data(data)
                            .timestamp(System.currentTimeMillis())
                            .build();
                    webSocketHandler.broadcastToRoom(roomId, message);

                    // 如果阶段推进了，广播阶段变化
                    if (willAdvance[0] && nextStage[0] != null) {
                        broadcastStageChange(roomId, nextStage[0]);
                        if (nextAct[0] > 0 &&nextStageName[0] != null) {
                            // 异步发送章节前景（AI生成，避免阻塞）
                            sendStageProspectAsync(roomId, scriptId, nextAct[0], nextStageName[0]);
                        }
                    }
                }
            });
        } else {
            // 没有事务环境，直接广播
            Map<String, Object> data = new HashMap<>();
            data.put("userId", userId);
            data.put("isReady", nowReady);
            data.put("stage", room.getCurrentStage());

            WsMessage<Map<String, Object>> message = WsMessage.<Map<String, Object>>builder()
                    .type("stage_ready_update")
                    .data(data)
                    .timestamp(System.currentTimeMillis())
                    .build();
            webSocketHandler.broadcastToRoom(roomId, message);

            if (willAdvance[0] && nextStage[0] != null) {
                broadcastStageChange(roomId, nextStage[0]);
                if (nextAct[0] > 0 && nextStageName[0] != null) {
                    sendStageProspectAsync(roomId, scriptId, nextAct[0], nextStageName[0]);
                }
            }
        }
    }

    @Override
    public Long getUserIdByRoleId(String roomId, Long roleId) {
        List<RoomPlayerPO> players = roomPlayerMapper.findByRoomIdAndLeaveTimeIsNull(roomId);
        players.forEach(p -> log.info("  player: userId={}, roleId={}", p.getUserId(), p.getRoleId()));
        return players.stream()
                .filter(p -> roleId.equals(p.getRoleId()))
                .map(RoomPlayerPO::getUserId)
                .findFirst()
                .orElse(null);
    }

    private void broadcastRoleUnselected(String roomId, Long userId, Long roleId) {
        Map<String, Object> data = new HashMap<>();
        data.put("userId", userId);
        data.put("roleId", roleId);

        WsMessage<Map<String, Object>> message = WsMessage.<Map<String, Object>>builder()
                .type("role_unselected")
                .data(data)
                .timestamp(System.currentTimeMillis())
                .build();
        webSocketHandler.broadcastToRoom(roomId, message);
    }

    private void broadcastRoleSelected(String roomId, Long userId, Long roleId) {
        Map<String, Object> data = new HashMap<>();
        data.put("userId", userId);
        data.put("roleId", roleId);

        WsMessage<Map<String, Object>> message = WsMessage.<Map<String, Object>>builder()
                .type("role_selected")
                .data(data)
                .timestamp(System.currentTimeMillis())
                .build();
        webSocketHandler.broadcastToRoom(roomId, message);
    }

    /**
     * 获取房间玩家列表
     */
    @Override
    public List<RoomPlayerVO> getRoomPlayers(String roomId) {
        List<RoomPlayerPO> players = roomPlayerMapper
                .findByRoomIdAndLeaveTimeIsNullOrderByJoinTimeAsc(roomId);

        if (players.isEmpty()) {
            return new ArrayList<>();
        }

        // 1. 收集所有用户ID，批量查询用户信息
        List<Long> userIds = players.stream()
                .map(RoomPlayerPO::getUserId)
                .collect(Collectors.toList());
        List<Userinfo> users = userService.listByIds(userIds);

        // 2. 收集所有角色ID，批量查询角色名称
        List<Long> roleIds = players.stream()
                .filter(p -> p.getRoleId() != null)
                .map(RoomPlayerPO::getRoleId)
                .collect(Collectors.toList());

        final Map<Long, String> roleNameMap = new HashMap<>();
        if (!roleIds.isEmpty()) {
            List<ScriptRolePO> roles = scriptRoleMapper.findAllById(roleIds);
            roleNameMap.putAll(roles.stream()
                    .collect(Collectors.toMap(
                            ScriptRolePO::getRoleId,
                            ScriptRolePO::getRoleName,
                            (existing, replacement) -> existing
                    )));
        }

        // 3. 组装VO
        return players.stream().map(p -> {
            RoomPlayerVO vo = new RoomPlayerVO();
            vo.setUserId(p.getUserId());
            vo.setIsReady((int) p.getIsReady());
            vo.setIsHost((int) p.getIsHost());
            vo.setRoleId(p.getRoleId());

            // 设置角色名称
            if (p.getRoleId() != null) {
                vo.setRoleName(roleNameMap.get(p.getRoleId()));
            }

            // 设置用户昵称和头像
            users.stream()
                    .filter(u -> u.getUserId().equals(p.getUserId()))
                    .findFirst()
                    .ifPresent(u -> {
                        vo.setNickname(u.getNickname());
                        vo.setAvatar(u.getAvatar());
                    });

            return vo;
        }).collect(Collectors.toList());
    }

    /**
     * 切换准备状态
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void toggleReady(String roomId, Long userId) throws BusinessException {
        RoomPlayerPO player = roomPlayerMapper
                .findByRoomIdAndUserIdAndLeaveTimeIsNull(roomId, userId);

        if (player == null) {
            throw new BusinessException("玩家不在房间内");
        }

        player.setIsReady(player.getIsReady() == 1 ? (byte) 0 : (byte) 1);
        roomPlayerMapper.save(player);

        // 切换准备后广播
        broadcastPlayerReady(roomId, userId, player.getIsReady());
    }

    /**
     * 离开房间
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void leaveRoom(String roomId, Long userId) {
        RoomPlayerPO player = roomPlayerMapper
                .findByRoomIdAndUserIdAndLeaveTimeIsNull(roomId, userId);

        if (player == null) {
            return;
        }

        player.setLeaveTime(LocalDateTime.now());
        roomPlayerMapper.save(player);

        RoomPO room = roomMapper.findById(roomId).orElse(null);
        if (room != null) {
            // 直接从 room_player 表统计活跃玩家数，避免 currentPlayer 字段不同步
            long activePlayers = roomPlayerMapper.countByRoomIdAndLeaveTimeIsNull(roomId);
            room.setCurrentPlayer((int) Math.max(0, activePlayers));
            roomMapper.save(room);

            if (player.getIsHost() == 1) {
                transferHostInternal(roomId);
            }

            if (activePlayers == 0) {
                log.info("房间 {} 最后一人离开，触发清理", roomId);
                room.setRoomStatus(RoomStatusEnum.ENDED.getCode());
                room.setEndTime(LocalDateTime.now());
                roomMapper.save(room);
                // 最后一人离开，清理房间聊天记录
                cleanRoomChat(roomId);
            }

            // 更新房间缓存
            cacheRoomInfo(room);

            //  WebSocket 修改8：离开房间后广播
            // 广播给房间内的人
            broadcastPlayerLeave(roomId, userId);
            // 广播给大厅（人数变了）
            broadcastRoomUpdate(room);
            // 切换 WebSocket 频道（从房间回到大厅）
            webSocketHandler.userLeaveRoom(userId, roomId);
        }
    }

    /**
     * 转让房主（内部，房主离开时自动转让）
     */
    private void transferHostInternal(String roomId) {
        RoomPlayerPO newHost = roomPlayerMapper
                .findFirstByRoomIdAndLeaveTimeIsNullOrderByJoinTimeAsc(roomId);

        if (newHost != null) {
            newHost.setIsHost((byte) 1);
            roomPlayerMapper.save(newHost);

            RoomPO room = roomMapper.findById(roomId).orElse(null);
            if (room != null) {
                room.setHostId(newHost.getUserId());
                roomMapper.save(room);

                //  自动转让房主后广播
                broadcastHostTransfer(roomId, newHost.getUserId());
            }
        }
    }

    /**
     * 加入房间
     */
    @Override
    public String joinRoom(String roomNo, String password, Long userId) throws BusinessException {
        RoomPO room = roomMapper.findByRoomNo(roomNo).orElse(null);
        if (room == null) {
            throw new BusinessException("房间不存在");
        }

        if (RoomStatusEnum.PLAYING.getCode().equals(room.getRoomStatus())) {
            throw new BusinessException("游戏已开始，无法加入");
        }
        if (RoomStatusEnum.ENDED.getCode().equals(room.getRoomStatus())) {
            throw new BusinessException("房间已结束");
        }
        // 判断用户是否被房主移出
        if (isUserKicked(room.getRoomId(), userId)) {
            long remainMinutes = (getKickRemainTime(room.getRoomId(), userId) + 59) / 60;
            throw new BusinessException("你已被房主移出房间，请 " + remainMinutes + " 分钟后再试");
        }
        if (room.getPassword() != null && !room.getPassword().isEmpty()) {
            if (!room.getPassword().equals(password)) {
                throw new BusinessException("房间密码错误");
            }
        }

        String lockKey = "lock:room:join:" + room.getRoomId();
        Boolean locked = redisTemplate.opsForValue()
                .setIfAbsent(lockKey, "1", 10, TimeUnit.SECONDS);

        if (locked == null || !locked) {
            throw new BusinessException("加入人数过多，请稍后重试");
        }

        try {
            room = roomMapper.findById(room.getRoomId()).orElse(null);
            if (room == null) {
                throw new BusinessException("房间不存在");
            }

            if (room.getCurrentPlayer() >= room.getMaxPlayer()) {
                throw new BusinessException("房间已满");
            }

            boolean exists = roomPlayerMapper.existsByRoomIdAndUserIdAndLeaveTimeIsNull(
                    room.getRoomId(), userId
            );
            if (exists) {
                return room.getRoomId();
            }

            RoomPlayerPO player = new RoomPlayerPO();
            player.setRoomId(room.getRoomId());
            player.setUserId(userId);
            player.setIsReady((byte) 0);
            player.setIsHost((byte) 0);
            player.setJoinTime(LocalDateTime.now());
            roomPlayerMapper.save(player);

            room.setCurrentPlayer(room.getCurrentPlayer() + 1);
            roomMapper.save(room);

            cacheRoomInfo(room);

            // 加入房间后广播
            // 广播给房间内的人
            broadcastPlayerJoin(room.getRoomId(), userId);
            // 广播给大厅（人数变了）
            broadcastRoomUpdate(room);
            // 切换 WebSocket 频道（从大厅进入房间）
            webSocketHandler.userEnterRoom(userId, room.getRoomId());

            return room.getRoomId();

        } finally {
            redisTemplate.delete(lockKey);
        }
    }

    @Override
    public RoomPO getByRoomId(String roomId) {
        return roomMapper.findById(roomId).orElse(null);
    }

    @Override
    public RoomPO findByRoomNo(String roomNo) throws BusinessException {
        RoomPO room = roomMapper.findByRoomNo(roomNo).orElse(null);
        if (room == null) {
            throw new BusinessException("房间号[" + roomNo + "]不存在");
        }
        return room;
    }


    /**
     * 广播：有新房间创建（给大厅）
     */
    private void broadcastNewRoom(RoomPO room) {
        Map<String, Object> roomInfo = buildRoomInfoForWs(room);

        WsMessage<Map<String, Object>> message = WsMessage.<Map<String, Object>>builder()
                .type("new_room")
                .data(roomInfo)
                .timestamp(System.currentTimeMillis())
                .build();

        webSocketHandler.broadcastToLobby(message);
    }

    /**
     * 广播：房间信息更新（给大厅，比如人数变了、开始游戏了）
     */
    private void broadcastRoomUpdate(RoomPO room) {
        Map<String, Object> roomInfo = new HashMap<>();
        roomInfo.put("roomId", room.getRoomId());
        roomInfo.put("currentPlayer", room.getCurrentPlayer());
        roomInfo.put("roomStatus", room.getRoomStatus());

        WsMessage<Map<String, Object>> message = WsMessage.<Map<String, Object>>builder()
                .type("room_update")
                .data(roomInfo)
                .timestamp(System.currentTimeMillis())
                .build();

        webSocketHandler.broadcastToLobby(message);
    }

    /**
     * 广播：房间解散（给大厅）
     */
    private void broadcastRoomDismissToLobby(String roomId) {
        Map<String, Object> data = new HashMap<>();
        data.put("roomId", roomId);

        WsMessage<Map<String, Object>> message = WsMessage.<Map<String, Object>>builder()
                .type("room_dismiss")
                .data(data)
                .timestamp(System.currentTimeMillis())
                .build();

        webSocketHandler.broadcastToLobby(message);
    }

    /**
     * 广播：玩家加入房间（给房间内所有人）
     */
    private void broadcastPlayerJoin(String roomId, Long userId) {
        Map<String, Object> data = buildPlayerInfoForWs(userId, roomId);  // ← 加了 roomId

        WsMessage<Map<String, Object>> message = WsMessage.<Map<String, Object>>builder()
                .type("player_join")
                .data(data)
                .timestamp(System.currentTimeMillis())
                .build();

        webSocketHandler.broadcastToRoom(roomId, message);
    }

    /**
     * 广播：玩家离开房间（给房间内所有人）
     */
    private void broadcastPlayerLeave(String roomId, Long userId) {
        Map<String, Object> data = new HashMap<>();
        data.put("userId", userId);

        WsMessage<Map<String, Object>> message = WsMessage.<Map<String, Object>>builder()
                .type("player_leave")
                .data(data)
                .timestamp(System.currentTimeMillis())
                .build();

        webSocketHandler.broadcastToRoom(roomId, message);
    }

    /**
     * 广播：玩家准备/取消准备（给房间内所有人）
     */
    private void broadcastPlayerReady(String roomId, Long userId, Byte isReady) {
        Map<String, Object> data = new HashMap<>();
        data.put("userId", userId);
        data.put("isReady", isReady != null ? isReady.intValue() : 0);

        WsMessage<Map<String, Object>> message = WsMessage.<Map<String, Object>>builder()
                .type("player_ready")
                .data(data)
                .timestamp(System.currentTimeMillis())
                .build();

        webSocketHandler.broadcastToRoom(roomId, message);
    }

    /**
     * 广播：转让房主（给房间内所有人）
     */
    private void broadcastHostTransfer(String roomId, Long newHostId) {
        Map<String, Object> data = new HashMap<>();
        data.put("newHostId", newHostId);

        WsMessage<Map<String, Object>> message = WsMessage.<Map<String, Object>>builder()
                .type("host_transfer")
                .data(data)
                .timestamp(System.currentTimeMillis())
                .build();

        webSocketHandler.broadcastToRoom(roomId, message);
    }

    /**
     * 广播：游戏开始（给房间内所有人）
     */
    private void broadcastGameStart(String roomId) {
        Map<String, Object> data = new HashMap<>();
        data.put("startTime", System.currentTimeMillis());
        data.put("stage", "selecting");
        data.put("roomStatus", 1);

        WsMessage<Map<String, Object>> message = WsMessage.<Map<String, Object>>builder()
                .type("game_start")
                .data(data)
                .timestamp(System.currentTimeMillis())
                .build();
        webSocketHandler.broadcastToRoom(roomId, message);
    }

    /**
     * 广播：房间解散（给房间内所有人）
     */
    private void broadcastRoomDismiss(String roomId) {
        Map<String, Object> data = new HashMap<>();
        data.put("roomId", roomId);
        data.put("reason", "dismiss");

        WsMessage<Map<String, Object>> message = WsMessage.<Map<String, Object>>builder()
                .type("room_dismiss")
                .data(data)
                .timestamp(System.currentTimeMillis())
                .build();

        webSocketHandler.broadcastToRoom(roomId, message);
    }

    /**
     * 私聊：给被踢的人发通知
     */
    private void sendKickNotification(Long userId, String roomId) {
        Map<String, Object> data = new HashMap<>();
        data.put("roomId", roomId);
        data.put("reason", "kicked");
        data.put("message", "你被房主踢出了房间");

        WsMessage<Map<String, Object>> message = WsMessage.<Map<String, Object>>builder()
                .type("system_notice")
                .data(data)
                .timestamp(System.currentTimeMillis())
                .build();

        webSocketHandler.sendToUser(userId, message);
    }


    /**
     * 构建房间信息（给 WebSocket 广播用）
     * 注意：不要传密码等敏感信息
     */
    private Map<String, Object> buildRoomInfoForWs(RoomPO room) {
        Map<String, Object> info = new HashMap<>();
        info.put("roomId", room.getRoomId());
        info.put("roomNo", room.getRoomNo());
        info.put("roomName", room.getRoomName());
        info.put("hostId", room.getHostId());
        info.put("currentPlayer", room.getCurrentPlayer());
        info.put("maxPlayer", room.getMaxPlayer());
        info.put("roomStatus", room.getRoomStatus());
        info.put("hasPassword", room.getPassword() != null && !room.getPassword().isEmpty());
        info.put("scriptId", room.getScriptId());

        // 可以加上剧本名、房主昵称等，看前端需要什么
        ScriptPO script = scriptService.getById(room.getScriptId());
        if (script != null) {
            info.put("scriptName", script.getScriptName());
            info.put("scriptType", script.getScriptType());
        }

        Userinfo host = userService.getById(room.getHostId());
        if (host != null) {
            info.put("hostNickname", host.getNickname());
            info.put("hostAvatar", host.getAvatar());
        }
        info.put("isReady", 0);
        info.put("isHost", 0);

        return info;
    }

    /**
     * 构建玩家信息（给 WebSocket 广播用）
     *
     * @param roomId 房间ID，用于查询该玩家在房间内的状态
     */
    private Map<String, Object> buildPlayerInfoForWs(Long userId, String roomId) {
        Map<String, Object> info = new HashMap<>();
        info.put("userId", userId);

        Userinfo user = userService.getById(userId);
        if (user != null) {
            info.put("nickname", user.getNickname());
            info.put("avatar", user.getAvatar());
        }

        // 查询该玩家在房间内的状态
        RoomPlayerPO player = roomPlayerMapper.findByRoomIdAndUserIdAndLeaveTimeIsNull(roomId, userId);
        if (player != null) {
            info.put("isReady", player.getIsReady() != null ? player.getIsReady().intValue() : 0);
            info.put("isHost", player.getIsHost() != null ? player.getIsHost().intValue() : 0);
            if (player.getRoleId() != null) {
                info.put("roleId", player.getRoleId());
            }
        } else {
            info.put("isReady", 0);
            info.put("isHost", 0);
        }

        return info;
    }


}