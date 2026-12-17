/**
 * @Author: 弗
 * 生成本局复盘存档快照
 * @param roomId 房间ID
 * @param scriptId 剧本ID
 * @param fullReviewContent 从ScriptReview复制的完整复盘文本
 * @param gameStartTime 本局开局时间
 * @param gameEndTime 复盘归档结束时间
 * @DateTime: 2026/6/29 17:09
 **/
package com.wn.service.impl.review;

import com.wn.entity.review.RoomArchive;
import com.wn.mapper.review.RoomArchiveRepository;
import com.wn.service.review.RoomArchiveService;

import java.time.LocalDateTime;
import java.util.Optional;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * RoomArchive 存档接口实现
 */
@Service
@RequiredArgsConstructor
public class RoomArchiveServiceImpl implements RoomArchiveService {

    private final RoomArchiveRepository roomArchiveRepository;

    /**
     * 生成本局复盘存档快照
     * @param roomId 房间ID
     * @param scriptId 剧本ID
     * @param fullReviewContent 从ScriptReview复制的完整复盘文本
     * @param gameStartTime 本局开局时间
     * @param gameEndTime 复盘归档结束时间
     */
    @Override
    public void createRoomArchive(String roomId,
                                  Long scriptId,
                                  String fullReviewContent,
                                  LocalDateTime gameStartTime,
                                  LocalDateTime gameEndTime) {
        RoomArchive archive = new RoomArchive();
        archive.setRoomId(roomId);
        archive.setScriptId(scriptId);
        archive.setFullReviewContent(fullReviewContent);
        archive.setGameStartTime(gameStartTime);
        archive.setGameEndTime(gameEndTime);
        roomArchiveRepository.save(archive);
    }

    /**
     * 根据房间ID查询本局历史复盘存档
     * @param roomId 对局roomId
     * @return 对局存档快照
     */
    @Override
    public Optional<RoomArchive> getArchiveByRoomId(String roomId) {
        return roomArchiveRepository.findByRoomId(roomId);
    }
}
