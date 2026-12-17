/**
 * @Author: 弗
 * @Description:
 * @DateTime: 2026/6/29 10:20
 * @Component:
 **/
package com.wn.mapper.chat;

import com.wn.entity.chat.publicAndPrivateChat.RoomPublicChat;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 公聊消息持久层接口，JPA自动实现CRUD
 */
public interface RoomPublicChatRepository extends JpaRepository<RoomPublicChat, String> {

    /**
     * 根据房间ID倒序查询最新消息
     * 使用场景：玩家第一次打开公聊大厅，加载最新20条消息
     * @param roomId 对局房间ID
     * @param pageable 分页参数，固定取0页20条
     * @return 倒序消息列表（最新消息排在最前面）
     */
    List<RoomPublicChat> findByRoomIdOrderBySendTimeDesc(String roomId, Pageable pageable);

    /**
     * 加载锚点消息之前更早的历史公聊记录
     * 使用场景：聊天框滚动到顶部，上拉加载更早对话
     * 查询条件：同一房间、发送时间 < 锚点消息时间，按时间倒序
     * @param roomId 房间ID
     * @param anchorTime 锚点消息的发送时间
     * @param pageable 分页大小20
     * @return 更早历史消息（倒序）
     */
    @Query("SELECT c FROM RoomPublicChat c " +
            "WHERE c.roomId = :roomId AND c.sendTime < :anchorTime " +
            "ORDER BY c.sendTime DESC")
    List<RoomPublicChat> findHistoryBeforeAnchor(
            @Param("roomId") String roomId,
            @Param("anchorTime") LocalDateTime anchorTime,
            Pageable pageable
    );

    /**
     * 根据msgId查询单条消息实体
     * 使用场景：加载历史时，通过前端传递的最早msgId获取对应发送时间作为锚点
     * @param msgId 锚点消息ID
     * @return 对应消息实体
     */
    RoomPublicChat findByMsgId(String msgId);

    /**
     * 删除指定房间的所有公聊消息
     * 使用场景：房间解散时清理聊天记录
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM RoomPublicChat c WHERE c.roomId = :roomId")
    void deleteByRoomId(@Param("roomId") String roomId);

    /**
     * 统计指定房间的公聊消息数
     */
    int countByRoomId(String roomId);
}
