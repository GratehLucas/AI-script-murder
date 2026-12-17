package com.wn.controller.room;
/**
 * @Author: 鱼
 * @Description:附近的房间
 * @DateTime:
 * @Component:
 **/


import com.wn.controller.room.dto.NearbyQueryDTO;
import com.wn.controller.room.vo.NearbyRoomVO;
import com.wn.entity.R;
import com.wn.service.room.NearbyRoomService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/room/nearby")
@RequiredArgsConstructor
public class NearbyRoomController {

    private final NearbyRoomService nearbyRoomService;

    /**
     * 查询附近的房间
     */
    @GetMapping("/list")
    public R getNearbyRooms(NearbyQueryDTO queryDTO) {
        List<NearbyRoomVO> list = nearbyRoomService.getNearbyRooms(queryDTO);
        return R.success(list);
    }

    /**
     * 更新房间位置（房主可以刷新位置）
     */
    @PostMapping("/update-location")
    public R updateLocation(
            @RequestParam String roomId,
            @RequestParam Double latitude,
            @RequestParam Double longitude
    ) {
        nearbyRoomService.updateRoomLocation(roomId, latitude, longitude);
        return R.success();
    }
}