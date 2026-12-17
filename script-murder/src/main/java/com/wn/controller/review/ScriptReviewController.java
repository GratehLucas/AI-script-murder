package com.wn.controller.review;
import com.wn.entity.R;
import com.wn.entity.review.ScriptReview;

import com.wn.service.review.ScriptReviewService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
/**
 * @Author: 弗
 * @Description:
 * @DateTime: 2026/6/29 17:30
 * @Component:
 **/
@Slf4j
@RestController
@RequestMapping("/review/edit")
@RequiredArgsConstructor
public class ScriptReviewController {

    private final ScriptReviewService scriptReviewService;

    /**
     * 新增剧本复盘文案
     * @param scriptReview 剧本id+完整复盘文本
     */
    @PostMapping("/add")
    public R addScriptReview(@RequestBody ScriptReview scriptReview) {
        scriptReviewService.saveScriptReview(scriptReview);
        return R.success();
    }

    /**
     * 修改已有剧本复盘文案
     * @param scriptReview 更新后的复盘实体
     */
    @PostMapping("/update")
    public R updateScriptReview(@RequestBody ScriptReview scriptReview) {
        scriptReviewService.saveScriptReview(scriptReview);
        return R.success();
    }

    /**
     * 根据剧本id删除复盘记录
     * @param scriptId 剧本主键
     */
    @DeleteMapping("/delete")
    public R deleteByScriptId(@RequestParam Long scriptId) {
        scriptReviewService.deleteByScriptId(scriptId);
        return R.success();
    }

    /**
     * 根据剧本id查询复盘（复用游戏端接口，后台可复用）
     */
    @GetMapping("/get")
    public R getReviewByScriptId(@RequestParam Long scriptId) {
        return scriptReviewService.getScriptReviewByScriptId(scriptId)
                .map(R::success)
                .orElse(R.error("暂无该剧本复盘数据"));
    }
}
