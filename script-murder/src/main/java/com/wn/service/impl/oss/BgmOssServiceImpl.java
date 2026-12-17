package com.wn.service.impl.oss;

import com.wn.entity.R;
import com.wn.entity.bgm.StageBgmPO;
import com.wn.entity.bgm.dto.StageBgmDTO;
import com.wn.entity.script.ScriptPO;
import com.wn.entity.script.stage.ScriptStagePO;
import com.wn.mapper.bgm.StageBgmMapper;
import com.wn.mapper.script.ScriptMapper;
import com.wn.mapper.script.ScriptStageMapper;
import com.wn.service.oss.BgmOssService;
import com.wn.utils.exception.GlobalException;
import com.wn.utils.oss.OssUploadUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * BGM上传服务实现类
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BgmOssServiceImpl implements BgmOssService {

    private static final long MAX_BGM_SIZE = 30 * 1024 * 1024; // 10MB
    private final OssUploadUtil ossUploadUtil;
    private final StageBgmMapper stageBgmMapper;
    private final ScriptMapper scriptMapper;
    private final ScriptStageMapper scriptStageMapper;// 分幕映射器，用于按scriptId查询分幕列表


    /**
     * 上传BGM到OSS
     * @param file  BGM文件对象
     * @param dto   BGM上传DTO对象
     * @return      上传结果对象
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public R uploadBgm(MultipartFile file, StageBgmDTO dto) {
        if (file == null || file.isEmpty()) {
            throw new GlobalException(400, "BGM文件不能为空");
        }
        // 验证文件大小
        if (file.getSize() > MAX_BGM_SIZE) {
            throw new GlobalException(413, String.format("BGM文件大小不能超过%dMB，当前文件大小：%.1fMB",
                    10, file.getSize() / 1024.0 / 1024.0));
        }

        // 验证剧本存在
        ScriptPO script = scriptMapper.findById(dto.getScriptId())
                .orElseThrow(() -> new GlobalException(404, "剧本不存在"));

        // 验证分幕存在且属于该剧本
        // 每一个剧本的幕可能不同，所以需要根据scriptId查询分幕列表
        ScriptStagePO stage = scriptStageMapper.findById(dto.getStageId())
                .orElseThrow(() -> new GlobalException(404, "分幕不存在"));
        if (!stage.getScriptId().equals(dto.getScriptId())) {
            throw new GlobalException(400, "分幕不属于该剧本");
        }

        // 上传到OSS bgm目录
        String bgmUrl = ossUploadUtil.upload(file, "bgm");
        log.info("BGM上传成功: scriptId={}, stageId={}, url={}", dto.getScriptId(), dto.getStageId(), bgmUrl);

        // 保存到数据库
        StageBgmPO po = new StageBgmPO();
        po.setScriptId(dto.getScriptId());
        po.setStageId(dto.getStageId());
        po.setBgmUrl(bgmUrl);
        po.setBgmName(dto.getBgmName());
        po.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0);

        StageBgmPO saved = stageBgmMapper.save(po);
        return R.success(saved);
    }

    /**
     * 根据分幕ID查询BGM列表
     */
    @Override
    public R getStageBgmList(Long stageId) {
        return R.success(stageBgmMapper.findByStageIdOrderBySortOrderAsc(stageId));
    }

    /**
     * 根据剧本ID查询BGM列表
     */
    @Override
    public R getScriptBgmList(Long scriptId) {
        return R.success(stageBgmMapper.findByScriptIdOrderBySortOrderAsc(scriptId));
    }

    /**
     * 删除BGM
     * @param bgmId BGM ID
     * @return 删除结果对象
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public R deleteBgm(Long bgmId) {
        StageBgmPO bgm = stageBgmMapper.findById(bgmId)
                .orElseThrow(() -> new GlobalException(404, "BGM不存在"));

        // 从OSS删除文件
        String url = bgm.getBgmUrl();
        if (url != null && !url.isEmpty()) {
            try {
                java.net.URI uri = new java.net.URI(url);
                String path = uri.getPath();
                if (path != null && path.startsWith("/")) {
                    ossUploadUtil.delete(path.substring(1));
                }
            } catch (Exception e) {
                log.warn("OSS删除BGM文件失败: {}", e.getMessage());
            }
        }

        // 从数据库删除
        stageBgmMapper.deleteById(bgmId);
        log.info("BGM删除成功: bgmId={}", bgmId);
        return R.success("删除成功");
    }

    @Override
    public R getBgmByAct(Long scriptId, Integer stageNo) {
        ScriptStagePO stage = scriptStageMapper.findByScriptIdAndStageNo(scriptId, stageNo);
        if (stage == null) {
            return R.success(new java.util.ArrayList<>());
        }
        return R.success(stageBgmMapper.findByStageIdOrderBySortOrderAsc(stage.getStageId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public R updateBgmStage(Long bgmId, Long newStageId) {
        StageBgmPO bgm = stageBgmMapper.findById(bgmId)
                .orElseThrow(() -> new GlobalException(404, "BGM不存在"));
        bgm.setStageId(newStageId);
        stageBgmMapper.save(bgm);
        log.info("BGM迁移成功: bgmId={}, newStageId={}", bgmId, newStageId);
        return R.success("迁移成功");
    }
}
