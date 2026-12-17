/**
 * @Author: 弗
 * @Description:
 * @DateTime: 2026/6/29 10:30
 * @Component:
 **/
package com.wn.service.impl.chat;

import com.wn.entity.chat.publicAndPrivateChat.RoomPrivateChat;
import com.wn.entity.chat.publicAndPrivateChat.dto.ChatMsgDTO;
import com.wn.entity.chat.publicAndPrivateChat.vo.ChatPageResp;
import com.wn.mapper.chat.RoomPrivateChatRepository;
import com.wn.service.chat.PrivateChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 私聊业务接口实现类
 * 封装私聊消息数据库操作、实体DTO转换、分页加载逻辑
 */
@Service
@RequiredArgsConstructor
public class PrivateChatServiceImpl implements PrivateChatService {

    // 私聊消息JPA持久层
    private final RoomPrivateChatRepository privateChatRepo;

    /** 单页加载条数，和公聊保持统一20条，前端分页逻辑复用 */
    private static final int PAGE_SIZE = 20;

    /**
     * 首次打开私聊窗口，加载该会话最新20条私聊消息
     * @param sessionKey 私聊会话唯一标识
     * @return 分页消息包装，正序消息列表
     */
    @Override
    public ChatPageResp<ChatMsgDTO> loadLatestPrivate(String sessionKey) {
        // 倒序查询当前会话最新20条私聊
        List<RoomPrivateChat> descEntityList = privateChatRepo.findBySessionKeyOrderBySendTimeDesc(
                sessionKey,
                PageRequest.of(0, PAGE_SIZE)
        );

        ChatPageResp<ChatMsgDTO> resp = new ChatPageResp<>();
        // 排序转为正序：旧消息在前，新消息在后，适配聊天框渲染
        List<ChatMsgDTO> ascDtoList = descEntityList.stream()
                .sorted((a, b) -> a.getSendTime().compareTo(b.getSendTime()))
                .map(this::convertEntityToDto)
                .collect(Collectors.toList());

        resp.setRecords(ascDtoList);
        // 当前返回条数等于分页大小，代表还有更早历史
        resp.setHasMore(descEntityList.size() == PAGE_SIZE);
        return resp;
    }

    /**
     * 私聊窗口滚动顶部，加载锚点之前的更早历史私聊记录
     * @param sessionKey 私聊会话key
     * @param anchorMsgId 当前页面最早消息ID，作为时间锚点
     * @return 分页历史私聊消息
     */
    @Override
    public ChatPageResp<ChatMsgDTO> loadPrivateHistory(String sessionKey, String anchorMsgId) {
        // 根据锚点消息ID查询实体，获取时间边界
        RoomPrivateChat anchorMsg = privateChatRepo.findByMsgId(anchorMsgId);
        if (anchorMsg == null) {
            ChatPageResp<ChatMsgDTO> emptyResp = new ChatPageResp<>();
            emptyResp.setRecords(List.of());
            emptyResp.setHasMore(false);
            return emptyResp;
        }

        // 查询时间早于锚点的历史消息，倒序取20条
        List<RoomPrivateChat> historyDescEntity = privateChatRepo.findPrivateHistoryBeforeAnchor(
                sessionKey,
                anchorMsg.getSendTime(),
                PageRequest.of(0, PAGE_SIZE)
        );

        ChatPageResp<ChatMsgDTO> resp = new ChatPageResp<>();
        List<ChatMsgDTO> historyAscDto = historyDescEntity.stream()
                .sorted((a, b) -> a.getSendTime().compareTo(b.getSendTime()))
                .map(this::convertEntityToDto)
                .collect(Collectors.toList());

        resp.setRecords(historyAscDto);
        resp.setHasMore(historyDescEntity.size() == PAGE_SIZE);
        return resp;
    }

    /**
     * 保存私聊消息到数据库，TCP收到私聊消息时调用
     * @param dto 私聊消息传输对象
     */
    @Override
    public void savePrivateMsg(ChatMsgDTO dto) {
        RoomPrivateChat entity = new RoomPrivateChat();
        entity.setMsgId(dto.getMsgId());
        entity.setRoomId(dto.getRoomId());
        entity.setSessionKey(dto.getSessionKey());
        entity.setSenderRoleId(dto.getSenderRoleId());
        entity.setSenderName(dto.getSenderName());
        entity.setTargetRoleId(dto.getTargetRoleId());
        entity.setContent(dto.getContent());
        entity.setSendTime(dto.getSendTime());
        entity.setStageId(dto.getStageId());
        entity.setMsgType(dto.getMsgType());
        // JPA持久化私聊记录
        privateChatRepo.save(entity);
    }

    /**
     * 私聊数据库实体 转换为 前后端传输DTO
     * 额外填充私聊专属字段 sessionKey、targetRoleId
     * @param entity 私聊实体
     * @return 完整聊天DTO
     */
    private ChatMsgDTO convertEntityToDto(RoomPrivateChat entity) {
        ChatMsgDTO dto = new ChatMsgDTO();
        dto.setMsgId(entity.getMsgId());
        dto.setRoomId(entity.getRoomId());
        dto.setSenderRoleId(entity.getSenderRoleId());
        dto.setSenderName(entity.getSenderName());
        dto.setContent(entity.getContent());
        dto.setSendTime(entity.getSendTime());
        dto.setStageId(entity.getStageId());
        dto.setMsgType(entity.getMsgType());
        // 私聊独有字段赋值
        dto.setSessionKey(entity.getSessionKey());
        dto.setTargetRoleId(entity.getTargetRoleId());
        return dto;
    }
}
