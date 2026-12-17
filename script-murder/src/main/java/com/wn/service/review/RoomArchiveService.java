package com.wn.service.review;

import com.wn.entity.review.RoomArchive;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * @Author: 弗
 * @Description: 对局复盘存档业务接口
 * @DateTime: 2026/6/29
 * 职责：对局结束生成复盘快照存档、根据roomId查询历史对局存档
 */
public interface RoomArchiveService {

    /**
     * 生成本局复盘存档快照
     * @param roomId 房间ID
     * @param scriptId 剧本ID
     * @param fullReviewContent 从ScriptReview复制的完整复盘文本
     * @param gameStartTime 本局开局时间
     * @param gameEndTime 复盘归档结束时间
     */
    void createRoomArchive(String roomId,
                           Long scriptId,
                           String fullReviewContent,
                           LocalDateTime gameStartTime,
                           LocalDateTime gameEndTime);

    /**
     * 根据房间ID查询本局历史复盘存档
     * @param roomId 对局roomId
     * @return 对局存档快照
     */
    Optional<RoomArchive> getArchiveByRoomId(String roomId);
}
