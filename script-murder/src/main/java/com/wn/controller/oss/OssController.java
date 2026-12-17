package com.wn.controller.oss;

import com.wn.entity.R;
import com.wn.entity.bgm.dto.StageBgmDTO;
import com.wn.service.oss.BgmOssService;
import com.wn.service.oss.OssService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/file")
@RequiredArgsConstructor
@Slf4j
public class OssController {

    private final OssService ossService;
    private final BgmOssService bgmOssService;

    /**
     * 上传图片到OSS
     * @param type  上传文件类型，是图片、封面还是其他的？具体看枚举类
     * @param file  上传的图片文件
     * @param bizId 业务ID，用户图像直接传null，其他业务场景传业务ID
     * @return 上传后的图片URL
     */
    @PostMapping("/image")
    public R uploadImage( @RequestParam("type") String type,
                          @RequestParam("file") MultipartFile file,
                          @RequestParam(value = "bizId", required = false) Long bizId) {
        String imageUrl = ossService.uploadImage(file, type, bizId);
        return new R(200, "上传成功", imageUrl);
    }

    /*========================================= BGM上传接口 ==========================================*/
    /**
     * 上传BGM到OSS
     */
    @PostMapping("/uploadBgm")
    public R uploadBgm(@RequestParam("file") MultipartFile file,
                       @RequestParam("scriptId") Long scriptId,
                       @RequestParam("stageId") Long stageId,
                       @RequestParam("bgmName") String bgmName,
                       @RequestParam(value = "sortOrder", required = false) Integer sortOrder) {
        StageBgmDTO dto = new StageBgmDTO();
        dto.setScriptId(scriptId);
        dto.setStageId(stageId);
        dto.setBgmName(bgmName);
        dto.setSortOrder(sortOrder);
        log.info("上传BGM: scriptId={}, stageId={}, bgmName={}", scriptId, stageId, bgmName);
        return bgmOssService.uploadBgm(file, dto);
    }

    /**
     * 获取分幕BGM列表
     */
    @GetMapping("/list/{stageId}")
    public R getStageBgmList(@PathVariable Long stageId) {
        return bgmOssService.getStageBgmList(stageId);
    }

    /**
     * 获取剧本BGM列表
     */
    @GetMapping("/list/script/{scriptId}")
    public R getScriptBgmList(@PathVariable Long scriptId) {
        return bgmOssService.getScriptBgmList(scriptId);
    }

    /**
     * 预留删除BGM
     */
    @DeleteMapping("/bgm/{bgmId}")
    public R deleteBgm(@PathVariable Long bgmId) {
        return bgmOssService.deleteBgm(bgmId);
    }

    /**
     * 根据分幕号获取BGM
     * @param scriptId 剧本ID
     * @param stageNo 分幕号
     * @return BGM信息
     */
    @GetMapping("/bgm/by-act")
    public R getBgmByAct(@RequestParam Long scriptId, @RequestParam Integer stageNo) {
        return bgmOssService.getBgmByAct(scriptId, stageNo);
    }

    /**
     * 迁移BGM到新的分幕ID（全量更新后stageId已变）
     */
    @PutMapping("/bgm/updateStage")
    public R updateBgmStage(@RequestParam Long bgmId, @RequestParam Long newStageId) {
        return bgmOssService.updateBgmStage(bgmId, newStageId);
    }
}
