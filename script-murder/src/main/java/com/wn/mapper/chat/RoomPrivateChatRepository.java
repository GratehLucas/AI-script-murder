/**
 * @Author: 弗
 * @Description:
 * @DateTime: 2026/6/29 10:23
 * @Component:
 **/
package com.wn.mapper.chat;

import com.wn.entity.chat.publicAndPrivateChat.RoomPrivateChat;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 私聊消息持久层
 */
public interface RoomPrivateChatRepository extends JpaRepository<RoomPrivateChat, String> {

    /**
     * 首次打开私聊会话，查询该会话最新20条消息（倒序）
     * @param sessionKey 私聊会话唯一标识
     * @param pageable 分页参数
     * @return 倒序私聊消息列表
     */
    List<RoomPrivateChat> findBySessionKeyOrderBySendTimeDesc(String sessionKey, Pageable pageable);

    /**
     * 上拉加载私聊更早历史记录
     * @param sessionKey 私聊会话key
     * @param anchorTime 锚点消息发送时间
     * @param pageable 分页大小
     * @return 更早历史私聊消息（倒序）
     */
    @Query("SELECT c FROM RoomPrivateChat c " +
            "WHERE c.sessionKey = :sessionKey AND c.sendTime < :anchorTime " +
            "ORDER BY c.sendTime DESC")
    List<RoomPrivateChat> findPrivateHistoryBeforeAnchor(
            @Param("sessionKey") String sessionKey,
            @Param("anchorTime") LocalDateTime anchorTime,
            Pageable pageable
    );

    /**
     * 根据消息ID查询单条私聊消息，用于获取锚点时间
     */
    RoomPrivateChat findByMsgId(String msgId);

    /**
     * 删除指定房间的所有私聊消息
     * 使用场景：房间解散时清理聊天记录
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM RoomPrivateChat c WHERE c.roomId = :roomId")
    void deleteByRoomId(@Param("roomId") String roomId);

    /**
     * 统计指定房间的私聊消息数
     */
    int countByRoomId(String roomId);
}
