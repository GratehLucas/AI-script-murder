/**
 * @Author: 弗
 * @Description:
 * @DateTime: 2026/6/29 10:29
 * @Component:
 **/
package com.wn.service.impl.chat;

import com.wn.entity.chat.publicAndPrivateChat.RoomPublicChat;
import com.wn.entity.chat.publicAndPrivateChat.dto.ChatMsgDTO;
import com.wn.entity.chat.publicAndPrivateChat.vo.ChatPageResp;
import com.wn.mapper.chat.RoomPublicChatRepository;
import com.wn.service.chat.PublicChatService;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 公聊业务接口实现类
 * 负责数据库交互、实体与DTO转换、分页逻辑封装
 */
@Service
@RequiredArgsConstructor
public class PublicChatServiceImpl implements PublicChatService {

    // 公聊消息JPA持久层
    private final RoomPublicChatRepository publicChatRepo;

    /** 单次分页加载消息条数，固定20条，前端统一分页尺寸 */
    private static final int PAGE_SIZE = 20;

    /**
     * 玩家首次打开公聊大厅，加载当前房间最新20条消息
     * @param roomId 对局房间ID
     * @return 分页包装对象，records为正序消息（旧→新），hasMore标记是否存在更早历史
     */
    @Override
    public ChatPageResp<ChatMsgDTO> loadLatestPublic(String roomId) {
        // 分页查询第0页，固定20条，按发送时间倒序（最新消息排在最前面）
        List<RoomPublicChat> descEntityList = publicChatRepo.findByRoomIdOrderBySendTimeDesc(
                roomId,
                PageRequest.of(0, PAGE_SIZE)
        );

        ChatPageResp<ChatMsgDTO> resp = new ChatPageResp<>();

        // 倒序实体列表重新排序为正序（旧消息在前，新消息在后），适配前端聊天渲染顺序
        List<ChatMsgDTO> ascDtoList = descEntityList.stream()
                .sorted((a, b) -> a.getSendTime().compareTo(b.getSendTime()))
                .map(this::convertEntityToDto)
                .collect(Collectors.toList());

        resp.setRecords(ascDtoList);
        // 如果查询到的数据条数等于分页大小，代表数据库还有更早数据，前端可继续上拉加载
        resp.setHasMore(descEntityList.size() == PAGE_SIZE);
        return resp;
    }

    /**
     * 聊天框滚动到顶部，加载锚点消息之前的更早历史公聊
     * @param roomId 房间ID
     * @param anchorMsgId 当前页面最旧一条消息的msgId，作为查询时间锚点
     * @return 分页历史消息，插入前端列表头部
     */
    @Override
    public ChatPageResp<ChatMsgDTO> loadPublicHistory(String roomId, String anchorMsgId) {
        // 1. 根据锚点msgId查询对应消息实体，获取发送时间作为查询边界
        RoomPublicChat anchorMsg = publicChatRepo.findByMsgId(anchorMsgId);
        if (anchorMsg == null) {
            // 锚点消息不存在，无历史可加载，返回空列表
            ChatPageResp<ChatMsgDTO> emptyResp = new ChatPageResp<>();
            emptyResp.setRecords(List.of());
            emptyResp.setHasMore(false);
            return emptyResp;
        }

        // 2. 查询所有发送时间早于锚点消息的记录，倒序取20条
        List<RoomPublicChat> historyDescEntity = publicChatRepo.findHistoryBeforeAnchor(
                roomId,
                anchorMsg.getSendTime(),
                PageRequest.of(0, PAGE_SIZE)
        );

        ChatPageResp<ChatMsgDTO> resp = new ChatPageResp<>();
        // 转为正序，插入前端列表头部
        List<ChatMsgDTO> historyAscDto = historyDescEntity.stream()
                .sorted((a, b) -> a.getSendTime().compareTo(b.getSendTime()))
                .map(this::convertEntityToDto)
                .collect(Collectors.toList());

        resp.setRecords(historyAscDto);
        resp.setHasMore(historyDescEntity.size() == PAGE_SIZE);
        return resp;
    }

    /**
     * TCP收到玩家/AI/DM公聊消息，持久化存入数据库
     * @param dto 前端/AI推送的完整消息传输对象
     * @param roomId 当前对局房间ID
     */
    @Override
    public void savePublicMsg(ChatMsgDTO dto, String roomId) {
        RoomPublicChat entity = new RoomPublicChat();
        entity.setMsgId(dto.getMsgId());
        entity.setRoomId(roomId);
        entity.setSenderRoleId(dto.getSenderRoleId());
        entity.setSenderName(dto.getSenderName());
        entity.setContent(dto.getContent());
        entity.setSendTime(dto.getSendTime());
        entity.setStageId(dto.getStageId());
        entity.setMsgType(dto.getMsgType());
        // JPA持久化保存消息
        publicChatRepo.save(entity);
    }

    /**
     * 数据库实体对象 转换为 前后端传输DTO对象
     * @param entity 公聊数据库实体
     * @return 聊天消息DTO
     */
    private ChatMsgDTO convertEntityToDto(RoomPublicChat entity) {
        ChatMsgDTO dto = new ChatMsgDTO();
        dto.setMsgId(entity.getMsgId());
        dto.setSenderRoleId(entity.getSenderRoleId());
        dto.setSenderName(entity.getSenderName());
        dto.setContent(entity.getContent());
        dto.setSendTime(entity.getSendTime());
        dto.setStageId(entity.getStageId());
        dto.setMsgType(entity.getMsgType());
        // 公聊不需要填充sessionKey、targetRoleId两个私聊专属字段
        return dto;
    }
}
