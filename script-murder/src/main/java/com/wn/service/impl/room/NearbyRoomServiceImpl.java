/**
 * @Author: 鱼
 * @Description:面对面创建房间服务实现
 * @DateTime: 2026/6/27 10:40
 * @Component:
 **/
package com.wn.service.impl.room;

import com.wn.controller.room.dto.NearbyQueryDTO;
import com.wn.controller.room.vo.NearbyRoomVO;
import com.wn.entity.room.RoomPO;
import com.wn.entity.script.ScriptPO;
import com.wn.entity.user.Userinfo;
import com.wn.mapper.room.RoomMapper;
import com.wn.service.auth.UserService;
import com.wn.service.room.NearbyRoomService;
import com.wn.service.script.ScriptService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.geo.*;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NearbyRoomServiceImpl implements  NearbyRoomService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final RoomMapper roomMapper;
    private final ScriptService scriptService;
    private final UserService userService;

    /**
     * Redis GEO Key
     */
    private static final String GEO_KEY = "rooms:geo";

    @Override
    public void addRoomToNearby(String roomId, double latitude, double longitude) {
        redisTemplate.opsForGeo().add(
                GEO_KEY,
                new Point(longitude, latitude),  // 注意：Redis GEO 是 (经度, 纬度)
                roomId
        );
        System.out.println("=== 附近房间：添加房间 " + roomId + " 位置(" + longitude + ", " + latitude + ") ===");
    }

    @Override
    public void removeRoomFromNearby(String roomId) {
        redisTemplate.opsForGeo().remove(GEO_KEY, roomId);
        System.out.println("=== 附近房间：移除房间 " + roomId + " ===");
    }

    @Override
    public List<NearbyRoomVO> getNearbyRooms(NearbyQueryDTO queryDTO) {
        // 1. 参数校验
        if (queryDTO.getLatitude() == null || queryDTO.getLongitude() == null) {
            return new ArrayList<>();
        }

        int radius = queryDTO.getRadius() != null ? queryDTO.getRadius() : 5000;
        int page = queryDTO.getPage() != null ? queryDTO.getPage() : 1;
        int size = queryDTO.getSize() != null ? queryDTO.getSize() : 20;

        // 2. 从 Redis GEO 查询附近的房间
        GeoResults<RedisGeoCommands.GeoLocation<Object>> results = redisTemplate.opsForGeo()
                .radius(
                        GEO_KEY,
                        new Circle(
                                new Point(queryDTO.getLongitude(), queryDTO.getLatitude()),
                                new Distance(radius / 1000.0, Metrics.KILOMETERS)
                        ),
                        RedisGeoCommands.GeoRadiusCommandArgs.newGeoRadiusArgs()
                                .includeDistance()       // 返回距离
                                .sortAscending()          // 按距离从近到远
                                .limit(page * size)       // 限制数量（简单分页）
                );

        if (results == null || results.getContent().isEmpty()) {
            return new ArrayList<>();
        }

//         3. 提取房间ID列表和距离Map
        List<String> roomIds = new ArrayList<>();
        Map<String, Double> distanceMap = new HashMap<>();

        for (GeoResult<RedisGeoCommands.GeoLocation<Object>> result : results) {
            String roomId = result.getContent().getName().toString();
            double distance = result.getDistance().getValue();

            roomIds.add(roomId);
            distanceMap.put(roomId, distance);
        }

        // 简单分页：跳过前面的
        int skip = (page - 1) * size;
        if (skip >= roomIds.size()) {
            return new ArrayList<>();
        }
        List<String> pageRoomIds = roomIds.subList(skip, Math.min(skip + size, roomIds.size()));

        // 4. 从数据库查房间详情
        List<RoomPO> rooms = roomMapper.findAllById(pageRoomIds);

        // 5. 过滤掉已结束的房间
        rooms = rooms.stream()
                .filter(r -> r.getRoomStatus() != 2)
                .filter(r -> r.getNearbyVisible() != null && r.getNearbyVisible() == 1)
                .collect(Collectors.toList());

        // 6. 组装 VO
        return rooms.stream().map(room -> {
            NearbyRoomVO vo = new NearbyRoomVO();
            vo.setRoomId(room.getRoomId());
            vo.setRoomName(room.getRoomName());
            vo.setRoomNo(room.getRoomNo());
            vo.setScriptId(room.getScriptId());
            vo.setHostId(room.getHostId());
            vo.setCurrentPlayer(room.getCurrentPlayer());
            vo.setMaxPlayer(room.getMaxPlayer());
            vo.setRoomStatus(room.getRoomStatus());
            vo.setHasPassword(room.getPassword() != null && !room.getPassword().isEmpty());

            // 距离（保留1位小数，单位米）
            Double distance = distanceMap.get(room.getRoomId());
            if (distance != null) {
                vo.setDistance(Math.round(distance * 10.0) / 10.0);
            }

            // 剧本信息
            ScriptPO script = scriptService.getById(room.getScriptId());
            if (script != null) {
                vo.setScriptName(script.getScriptName());
                vo.setScriptType(script.getScriptType());
            }

            // 房主信息
            Userinfo host = userService.getById(room.getHostId());
            if (host != null) {
                vo.setHostNickname(host.getNickname());
                vo.setHostAvatar(host.getAvatar());
            }

            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public void updateRoomLocation(String roomId, double latitude, double longitude) {
        // 先删再加
        removeRoomFromNearby(roomId);
        addRoomToNearby(roomId, latitude, longitude);
    }
}
