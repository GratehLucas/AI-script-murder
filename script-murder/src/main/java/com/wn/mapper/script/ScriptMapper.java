/**
 * @Author: 弗
 * @Description:
 * @DateTime: 2026/6/22 15:03
 * @Component:
 **/
package com.wn.mapper.script;

import com.wn.entity.script.ScriptPO;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ScriptMapper extends JpaRepository<ScriptPO, Long> , JpaSpecificationExecutor<ScriptPO> {
    ScriptPO findOneByScriptId(Long id);
    //按 creatorId之后按时间降序排列
    List<ScriptPO> findByCreatorIdOrderByCreateTimeDesc(Long creatorId);
}
