/**
 * @Author: 杜江
 * @Description:
 * @DateTime: 2026/6/29 10:52
 * @Component:
 **/
package com.wn.mapper.chat;

import com.wn.entity.chat.ChatMessagePO;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ChatMessageMapper extends JpaRepository<ChatMessagePO, Long> {
    List<ChatMessagePO> findByRoomIdOrderByCreateTimeDesc(Long roomId);
    List<ChatMessagePO> findByRoomIdAndCreateTimeAfterOrderByCreateTimeDesc(
            Long roomId, LocalDateTime afterTime);
}
