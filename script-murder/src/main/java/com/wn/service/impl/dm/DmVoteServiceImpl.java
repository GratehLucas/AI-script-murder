/**
 * @Author: 杜江
 * @Description: dm投票服务实现类
 * @DateTime: 2026/6/25 12:10
 * @Component:
 **/
package com.wn.service.impl.dm;

import com.wn.entity.dm.DmRoomStatePO;
import com.wn.entity.dm.RoomVotePO;
import com.wn.entity.room.RoomPO;
import com.wn.mapper.dm.DmRoomStateMapper;
import com.wn.mapper.dm.DmRoomVoteMapper;
import com.wn.mapper.room.RoomMapper;
import com.wn.service.dm.DmVoteService;
import com.wn.websocket.WebSocketHandler;
import com.wn.websocket.vo.WsMessage;
import jakarta.annotation.Resource;
import com.wn.service.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DmVoteServiceImpl implements DmVoteService {

    private final DmRoomVoteMapper roomVoteMapper;
    private final DmRoomStateMapper roomStateMapper;
    private final RoomMapper roomMapper;
    @Resource
    private WebSocketHandler webSocketHandler;

    @Override
    @Transactional
    public void startVoting(String roomId) {
        RoomPO room = roomMapper.findById(roomId).orElse(null);
        if (room != null) {
            room.setCurrentStage("voting");
            roomMapper.save(room);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("message", "投票已开启，请投出你认为的凶手");
        data.put("timestamp", System.currentTimeMillis());

        WsMessage<Map<String, Object>> message = WsMessage.<Map<String, Object>>builder()
                .type("voting_start")
                .data(data)
                .timestamp(System.currentTimeMillis())
                .build();
        webSocketHandler.broadcastToRoom(roomId, message);
    }

    @Override
    @Transactional
    public void endVoting(String roomId) {
//        DmRoomStatePO state = roomStateMapper.findByRoomId(roomId).orElse(null);
//        if (state != null) {
//            state.setIsVoting((byte) 0);
//            roomStateMapper.save(state);
//        }
    }

    @Override
    public boolean isVoting(String roomId) {
        //从 game_room 表判断当前阶段是否是 voting
        RoomPO room = roomMapper.findById(roomId).orElse(null);
        return room != null && "voting".equals(room.getCurrentStage());
    }

    @Override
    @Transactional
    public void submitVote(String roomId, Long playerId, Long voteRoleId) {
        if (roomVoteMapper.existsByRoomIdAndPlayerId(roomId, playerId)) {
            return;
        }

        RoomPO room = roomMapper.findById(roomId).orElse(null);
        if (room == null || !"voting".equals(room.getCurrentStage())) {
            throw new BusinessException("当前不是投票阶段");
        }

        RoomVotePO vote = new RoomVotePO();
        vote.setRoomId(roomId);
        vote.setPlayerId(playerId);
        vote.setVoteRoleId(voteRoleId);
        roomVoteMapper.save(vote);
    }

    @Override
    public List<RoomVotePO> getVoteResults(String roomId) {
        return roomVoteMapper.findByRoomId(roomId);
    }

    @Override
    public Map<Long, Long> getVoteCount(String roomId) {
        List<RoomVotePO> votes = roomVoteMapper.findByRoomId(roomId);
        Map<Long, Long> countMap = new HashMap<>();

        for (RoomVotePO vote : votes) {
            countMap.merge(vote.getVoteRoleId(), 1L, Long::sum);
        }

        return countMap;
    }
    @Override
    public boolean hasVoted(String roomId, Long playerId) {
        return roomVoteMapper.existsByRoomIdAndPlayerId(roomId, playerId);
    }
}
