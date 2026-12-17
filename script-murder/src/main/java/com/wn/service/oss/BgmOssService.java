package com.wn.service.oss;

import com.wn.entity.R;
import com.wn.entity.bgm.dto.StageBgmDTO;
import org.springframework.web.multipart.MultipartFile;

public interface BgmOssService {
    R uploadBgm(MultipartFile file, StageBgmDTO dto);
    R getStageBgmList(Long stageId);
    R getScriptBgmList(Long scriptId);
    R deleteBgm(Long bgmId);
    R getBgmByAct(Long scriptId, Integer stageNo);
    R updateBgmStage(Long bgmId, Long newStageId);
}
