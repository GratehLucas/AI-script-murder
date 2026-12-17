/**
 * @Author: 弗
 * @Description:剧本查询，新增，修改，删除，题目详情
 * @DateTime: 2026/6/22 15:02
 * @Component:
 **/
package com.wn.controller.script;

import com.wn.entity.R;
import com.wn.entity.dm.ScriptHintPO;
import com.wn.entity.dm.ScriptReviewPO;
import com.wn.entity.script.*;
import com.wn.service.script.ScriptService;
import com.wn.utils.content.UserContent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/script")
@RequiredArgsConstructor
@Slf4j
public class ScriptController {
    @Autowired
    private ScriptService scriptService;
    @GetMapping("/list")
    public R list(ScriptSearchDTO scriptSearchDTO){
        Page<ScriptPO> scriptList = scriptService.searchScript(scriptSearchDTO);
        PageVO<ScriptPO> pageVO = PageVO.convert(scriptList);
        return new R(pageVO);
    }
    @GetMapping("/{id}")
    public R get(@PathVariable Long id){
        ScriptPO scriptPO = scriptService.getById(id);
        return new R(scriptPO);
    }
    //加了一个创作者id
    @PostMapping("/add")
    public R add(@RequestBody ScriptDto scriptDto){
        Long userId = UserContent.getUserIdHolder();
        if (userId != null) {
            scriptDto.setCreatorId(userId);
        }
        ScriptPO saved = scriptService.addScriptAndReturn(scriptDto);
        return new R(saved.getScriptId());
    }

    @PutMapping("/update")
    public R update(@RequestBody ScriptDto scriptDto){
        scriptService.updataScript(scriptDto);
        return R.SUCCESS;
    }
    @DeleteMapping("/{id}")
    public R delete(@PathVariable Long id){
        scriptService.deleteScript(id);
        return R.SUCCESS;
    }
    @GetMapping("/my/list")
    public R myList() {
        Long creatorId = UserContent.getUserIdHolder();
        if (creatorId == null) {
            return new R(401, "未登录");
        }
        List<ScriptPO> list = scriptService.getMyScripts(creatorId);
        return new R(list);
    }

    /**
     * 创作者更新已提交的剧本（全量替换）
     * PUT /script/{id}/full/update
     */
    @PutMapping("/{id}/full/update")
    public R fullUpdate(@PathVariable Long id, @RequestBody ScriptFullUploadReq req) {
        log.info("创作者更新剧本：scriptId={}, scriptName={}", id,
                req.getScriptInfo() != null ? req.getScriptInfo().getScriptName() : "null");
        ScriptPO saved = scriptService.fullUpdate(id, req);
        return new R(saved.getScriptId());
    }
    @GetMapping("/detail/{id}")
    public R detail(@PathVariable Long id) {
        ScriptDetailVO detail = scriptService.getScriptDetail(id);
        return new R(detail);
    }

    /** 查询剧本角色（含分幕内容） */
    @GetMapping("/roles/{id}")
    public R roles(@PathVariable Long id) {
        return new R(scriptService.getRolesWithContent(id));
    }

    /** 查询剧本线索 */
    @GetMapping("/clues/{id}")
    public R clues(@PathVariable Long id) {
        return new R(scriptService.getCluesByScriptId(id));
    }
    /**
     * 新增扶车提示（创建模式用）
     */
    @PostMapping("/hint/add")
    public R addHint(@RequestBody ScriptHintPO hint) {
        ScriptHintPO saved = scriptService.addHint(hint);
        return new R(saved);
    }

    /**
     * 新增复盘（创建模式用，无 reviewId 时创建新记录）
     */
    @PostMapping("/review/add")
    public R addReview(@RequestBody ScriptReviewPO review) {
        ScriptReviewPO saved = scriptService.addReview(review);
        return new R(saved);
    }

}
