/**
 * @Author: 鱼
 * @Description: 剧本审核管理后台
 * @DateTime: 2026/6/29
 **/
package com.wn.controller.script;

import com.wn.entity.R;
import com.wn.entity.clue.ScriptCluePO;
import com.wn.entity.dm.ScriptHintPO;
import com.wn.entity.dm.ScriptReviewPO;
import com.wn.entity.script.*;
import com.wn.service.script.ScriptService;
import com.wn.websocket.WebSocketHandler;
import com.wn.websocket.vo.WsMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/admin/script")
@Slf4j
public class AdminScriptController {

    @Autowired
    private ScriptService scriptService;

    @Autowired
    private WebSocketHandler webSocketHandler;

    /**
     * 审核后台分页列表（可按 status 筛选）
     */
    @GetMapping("/list")
    public R list(ScriptSearchDTO dto) {
        Page<ScriptPO> page = scriptService.adminList(dto);
        PageVO<ScriptPO> pageVO = PageVO.convert(page);
        return new R(pageVO);
    }

    /**
     * 获取剧本完整详情（含分幕、角色、线索、提示、复盘）
     */
    @GetMapping("/{id}/detail")
    public R detail(@PathVariable Long id) {
        ScriptDetailVO detail = scriptService.getScriptDetail(id);
        return new R(detail);
    }

    /**
     * 审核通过（status = 1）
     */
    @PutMapping("/{id}/approve")
    public R approve(@PathVariable Long id) {
        ScriptPO script = scriptService.getById(id);
        Byte oldStatus = script.getStatus();
        scriptService.updateStatus(id, (byte) 1);

        // 推送审核状态变更
        Map<String, Object> data = new HashMap<>();
        data.put("scriptId", id);
        data.put("scriptName", script.getScriptName());
        data.put("oldStatus", oldStatus);
        data.put("newStatus", 1);
        webSocketHandler.broadcastToAdmin(WsMessage.builder()
                .type("audit_update")
                .data(data)
                .timestamp(System.currentTimeMillis())
                .build());

        return R.SUCCESS;
    }

    /**
     * 审核驳回（status = 2）
     */
    @PutMapping("/{id}/reject")
    public R reject(@PathVariable Long id) {
        ScriptPO script = scriptService.getById(id);
        Byte oldStatus = script.getStatus();
        scriptService.updateStatus(id, (byte) 2);

        Map<String, Object> data = new HashMap<>();
        data.put("scriptId", id);
        data.put("scriptName", script.getScriptName());
        data.put("oldStatus", oldStatus);
        data.put("newStatus", 2);
        webSocketHandler.broadcastToAdmin(WsMessage.builder()
                .type("audit_update")
                .data(data)
                .timestamp(System.currentTimeMillis())
                .build());

        return R.SUCCESS;
    }

    /**
     * 更新剧本基本信息
     */
    @PutMapping("/{id}/info")
    public R updateInfo(@PathVariable Long id, @RequestBody ScriptDto scriptDto) {
        scriptDto.setScriptId(id);
        scriptService.updataScript(scriptDto);
        return R.SUCCESS;
    }

    /**
     * 更新单个线索
     */
    @PutMapping("/clue")
    public R updateClue(@RequestBody ScriptCluePO clue) {
        scriptService.updateClue(clue);
        return R.SUCCESS;
    }

    /**
     * 更新单个扶车提示
     */
    @PutMapping("/hint")
    public R updateHint(@RequestBody ScriptHintPO hint) {
        scriptService.updateHint(hint);
        return R.SUCCESS;
    }

    /**
     * 更新复盘
     */
    @PutMapping("/review")
    public R updateReview(@RequestBody ScriptReviewPO review) {
        scriptService.updateReview(review);
        return R.SUCCESS;
    }
}
