package com.wn.controller.clue;

import com.wn.entity.R;
import com.wn.entity.clue.ScriptCluePO;
import com.wn.entity.dm.RoomCluePO;
import com.wn.service.clue.ClueService;
import com.wn.utils.exception.GlobalException;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 线索的控制器
 */
@RestController
@RequestMapping("/clue")
@RequiredArgsConstructor
public class ClueController {
    private final ClueService clueService;

    /**
     * 查询该角色的所有线索（公开，私有都查，以字段形式分辨返回）
     * @param roleId        角色id
     * @param scene         场景
     * @param roomId        房间号
     * @return 线索列表
     */
    @GetMapping("/all")
    public R getAllClues(@RequestParam Long roleId, @RequestParam int scene, @RequestParam String roomId) {
        List<ScriptCluePO> clues = clueService.getAllClues(roleId, scene, roomId);
        return new R(clues);
    }

    /**
     * 公开线索，成功后返回新的线索列表
     * @param roomId    房间号
     * @param clueId    线索id
     * @param userId    用户id
     * @param roleId    角色id
     * @param scene     场景
     * @return
     */
    @PostMapping("/open")
    public R openClue(@RequestParam String roomId,
                      @RequestParam Long clueId,
                      @RequestParam Long userId,
                      @RequestParam Long roleId,
                      @RequestParam int scene) {
        List<ScriptCluePO> clues = clueService.openClue(roomId, clueId, userId, roleId, scene);
        return new R(clues);
    }


    @PostMapping("/add")
    public R addClue(@RequestBody ScriptCluePO scriptCluePO) {
        clueService.addClue(scriptCluePO);
        return R.SUCCESS;
    }
    /**
     * 批量新增线索列表
     * @param clueList 前端传线索数组JSON
     * @return 统一返回成功
     */
    @PostMapping("/batchAdd")
    public R batchAddClue(@RequestBody List<ScriptCluePO> clueList) {
        if (clueList == null || clueList.isEmpty()) {
            return R.error("线索列表不能为空");
        }
        clueService.batchAddClue(clueList);
        return R.SUCCESS;
    }
}
