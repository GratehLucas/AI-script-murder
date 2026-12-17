package com.wn.mapper.bgm;

import com.wn.entity.bgm.StageBgmPO;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 分幕BGM映射接口
 */
@Repository
public interface StageBgmMapper extends JpaRepository<StageBgmPO, Long> {
    List<StageBgmPO> findByScriptIdOrderBySortOrderAsc(Long scriptId);
    List<StageBgmPO> findByStageIdOrderBySortOrderAsc(Long stageId);
    void deleteByStageId(Long stageId);
}
