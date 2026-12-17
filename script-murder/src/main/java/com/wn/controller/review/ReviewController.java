/**
 * @Author: 弗
 * @Description:复盘相关HTTP接口控制器
 * @DateTime: 2026/6/29 17:10
 * 功能：
 * 1. 对局进行中，获取剧本标准复盘原文（AI广播用）
 * 2. 历史对局回看，获取本局存档复盘快照
 **/
package com.wn.controller.review;

import com.wn.entity.R;
import com.wn.entity.review.RoomArchive;
import com.wn.entity.review.ScriptReview;
import com.wn.service.review.RoomArchiveService;
import com.wn.service.review.ScriptReviewService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.Optional;

@Slf4j
@RestController
@RequestMapping("/review")
@RequiredArgsConstructor
public class ReviewController {

    private final ScriptReviewService scriptReviewService;
    private final RoomArchiveService roomArchiveService;

    /**
     * 根据剧本id获取完整案件复盘文本（对局运行时AI调用）
     * @param scriptId 剧本主键
     * @return R对象，data为完整不分段复盘字符串
     */
    @GetMapping("/script/full")
    public R getScriptFullReview(@RequestParam Long scriptId) {
        Optional<ScriptReview> reviewOpt = scriptReviewService.getScriptReviewByScriptId(scriptId);
        if (reviewOpt.isEmpty()) {
            return R.error("该剧本暂无复盘解析内容");
        }
        return R.success(reviewOpt.get().getFullReviewText());
    }

    /**
     * 根据房间id查询历史对局存档复盘（玩家回看已结束房间）
     * @param roomId 对局唯一房间ID
     * @return R对象，data为本局归档复盘快照
     */
    @GetMapping("/archive/room")
    public R getRoomArchiveReview(@RequestParam String roomId) {
        Optional<RoomArchive> archiveOpt = roomArchiveService.getArchiveByRoomId(roomId);
        if (archiveOpt.isEmpty()) {
            return R.error("未查询到该房间对局存档记录");
        }
        return R.success(archiveOpt.get().getFullReviewContent());
    }
}
