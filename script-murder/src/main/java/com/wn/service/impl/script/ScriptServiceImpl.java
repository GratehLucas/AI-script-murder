/**
 * @Author: 弗
 * @Description:
 * @DateTime: 2026/6/22 15:07
 * @Component:
 **/
package com.wn.service.impl.script;

import com.wn.entity.clue.ScriptCluePO;
import com.wn.entity.dm.ScriptHintPO;
import com.wn.entity.dm.ScriptReviewPO;
import com.wn.entity.script.*;
import com.wn.entity.script.stage.RoleStageContentPO;
import com.wn.entity.script.questions.GameQuestionAnalysisPO; // [ADD] 题目解析PO
import com.wn.entity.script.questions.GameQuestionOptionPO;   // [ADD] 题目选项PO
import com.wn.entity.script.questions.GameQuestionPO;          // [ADD] 题目PO
import com.wn.entity.script.questions.vo.QuestionDetailVO;     // [ADD] 题目详情VO
import com.wn.entity.script.questions.vo.QuestionOptionVO;     // [ADD] 选项VO
import com.wn.entity.script.stage.ScriptStagePO;
import com.wn.mapper.dm.DmScriptClueMapper;
import com.wn.mapper.dm.DmScriptHintMapper;
import com.wn.mapper.dm.DmScriptReviewMapper;
import com.wn.mapper.script.*;
import com.wn.service.script.ScriptService;
import jakarta.persistence.criteria.Predicate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
public class ScriptServiceImpl implements ScriptService {
    @Autowired
    private ScriptMapper scriptMapper;
    @Autowired
    private ScriptBackupsMapper scriptBackupsMapper;
    @Autowired
    private ScriptStageMapper scriptStageMapper;
    @Autowired
    private ScriptRoleMapper scriptRoleMapper;
    @Autowired
    private RoleStageContentMapper roleStageContentMapper;
    @Autowired
    private DmScriptClueMapper dmScriptClueMapper;
    @Autowired
    private DmScriptHintMapper dmScriptHintMapper;
    @Autowired
    private DmScriptReviewMapper dmScriptReviewMapper;
    @Autowired
    private GameQuestionRepository questionRepo;                 // [ADD] 题目仓库
    @Autowired
    private GameQuestionOptionRepository questionOptionRepo;     // [ADD] 题目选项仓库
    @Autowired
    private GameQuestionAnalysisRepository questionAnalysisRepo; // [ADD] 题目解析仓库
    @Override
    public void addScript(ScriptDto scriptDto) {
        //dto转po
        ScriptPO scriptPO = dto2PO(scriptDto);
        scriptMapper.save(scriptPO);
    }

    @Override
    public ScriptPO addScriptAndReturn(ScriptDto scriptDto) {
        ScriptPO scriptPO = dto2PO(scriptDto);
        return scriptMapper.save(scriptPO);
    }

    @Override
    public Page<ScriptPO> searchScript(ScriptSearchDTO dto) {
        // 1. 动态拼接查询条件
        Specification<ScriptPO> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            // 固定条件：已上架、未删除
            predicates.add(cb.equal(root.get("status"), (byte) 1));

            // 条件1：剧本类型
            if (dto.getScriptType() != null && !dto.getScriptType().isBlank()) {
                predicates.add(cb.equal(root.get("scriptType"), dto.getScriptType()));
            }
            // 条件2：难度
            if (dto.getDifficulty() != null) {
                predicates.add(cb.equal(root.get("difficulty"), dto.getDifficulty()));
            }
            // 条件3：剧本来源
            if (dto.getIsAiGenerated() != null) {
                predicates.add(cb.equal(root.get("isAiGenerated"), dto.getIsAiGenerated()));
            }
            // 条件4：玩家人数区间
            String range = dto.getPlayerRange();
            if (range != null && !range.isBlank()) {
                switch (range) {
                    case "2-4":
                        predicates.add(cb.between(root.get("playerCount"), 2, 4));
                        break;
                    case "5-6":
                        predicates.add(cb.between(root.get("playerCount"), 5, 6));
                        break;
                    case "7-8":
                        predicates.add(cb.between(root.get("playerCount"), 7, 8));
                        break;
                    case "9+":
                        predicates.add(cb.greaterThanOrEqualTo(root.get("playerCount"), 9));
                        break;
                }
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        // 2. 根据sortType构建排序Sort对象
        Sort sort = switch (dto.getSortType()) {
            case "new" -> Sort.by(Sort.Direction.DESC, "createTime");
            case "rating" -> Sort.by(Sort.Direction.DESC, "rating");
            case "priceAsc" -> Sort.by(Sort.Direction.ASC, "price");
            case "priceDesc" -> Sort.by(Sort.Direction.DESC, "price");
            case "durationAsc" -> Sort.by(Sort.Direction.ASC, "duration");
            case "durationDesc" -> Sort.by(Sort.Direction.DESC, "duration");
            // 默认：最新上架排序
            default -> Sort.by(Sort.Direction.DESC, "createTime");
        };

        // 3. 分页对象（JPA页码从0开始）
        Pageable pageable = PageRequest.of(dto.getPageNum() - 1, dto.getPageSize(), sort);

        // 4. 分页查询
        return scriptMapper.findAll(spec, pageable);
    }

    @Override
    public void updataScript(ScriptDto scriptDto) {
        // DTO转PO
        ScriptPO scriptPO = dto2PO(scriptDto);
        // 校验ID不能为空（修改必须携带主键）
        if (scriptPO.getScriptId() == null) {
            throw new RuntimeException("修改脚本必须传入id");
        }
        // 根据id全量更新
        scriptMapper.save(scriptPO);
    }

    @Override
    public void deleteScript(Long id) {
        //查询出要删除的剧本信息
        ScriptPO backup = getById(id);
        if (backup == null) {
            throw new RuntimeException("剧本不存在: " + id);
        }
        // 仅允许删除待审核(0)或已驳回(2)的剧本，已上架(1)不可删除
        if (backup.getStatus() != 0 && backup.getStatus() != 2) {
            throw new RuntimeException("当前状态不允许删除，仅待审核或已驳回的剧本可删除");
        }
        // 2. DTO/属性拷贝，转成备份实体，清空原有主键
        ScriptPOBackups backupPO = new ScriptPOBackups();
        // 复制业务字段，忽略原id
        BeanUtils.copyProperties(backup, backupPO, "scriptId");
        // 记录原始id、删除时间
        backupPO.setOriginScriptId(backup.getScriptId());
        //存到备份表
        scriptBackupsMapper.save(backupPO);
        // 删除
        scriptMapper.deleteById(id);
    }

    @Override
    public ScriptPO getById(Long id) {
        return scriptMapper.findOneByScriptId(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ScriptPO fullUpdate(Long scriptId, ScriptFullUploadReq req) {
        ScriptPO existing = getById(scriptId);
        if (existing == null) {
            throw new RuntimeException("剧本不存在: " + scriptId);
        }
        // 只允许修改待审核(0)或已驳回(2)的剧本
        if (existing.getStatus() != 0 && existing.getStatus() != 2) {
            throw new RuntimeException("当前状态不允许修改，仅待审核或已驳回的剧本可修改");
        }

        // ========== 1. 更新基本信息 ==========
        ScriptPO updatedInfo = dto2PO(req.getScriptInfo());
        updatedInfo.setScriptId(scriptId);
        updatedInfo.setCreatorId(existing.getCreatorId());
        updatedInfo.setStatus(existing.getStatus()); // 保持原有状态
        updatedInfo.setCreateTime(existing.getCreateTime());
        scriptMapper.save(updatedInfo);

        // ========== 2. 删除旧子表数据 ==========
        // 分幕
        List<ScriptStagePO> oldStages = scriptStageMapper.findByScriptIdOrderByStageNoAsc(scriptId);
        for (ScriptStagePO s : oldStages) {
            scriptStageMapper.deleteById(s.getStageId());
        }
        // 角色（级联删除分幕内容）
        List<ScriptRolePO> oldRoles = scriptRoleMapper.findByScriptId(scriptId);
        for (ScriptRolePO r : oldRoles) {
            List<RoleStageContentPO> contents = roleStageContentMapper.findByScriptIdAndRoleId(scriptId, r.getRoleId());
            roleStageContentMapper.deleteAll(contents);
            scriptRoleMapper.deleteById(r.getRoleId());
        }
        // 线索、提示、复盘
        dmScriptClueMapper.findByScriptId(scriptId).forEach(c -> dmScriptClueMapper.deleteById(c.getClueId()));
        dmScriptHintMapper.findByScriptId(scriptId).forEach(h -> dmScriptHintMapper.deleteById(h.getHintId()));
// [ADD] 删除旧题目（含选项和解析）—— 批量删除版
        List<GameQuestionPO> oldQuestions = questionRepo.findByScriptId(scriptId);
        if (!oldQuestions.isEmpty()) {
            List<Long> questionIds = oldQuestions.stream()
                    .map(GameQuestionPO::getId)
                    .collect(Collectors.toList());

            System.out.println("【fullUpdate】批量删除题目相关数据，题目数: " + questionIds.size());

            // ✅ 顺序：先删子表（选项、解析），再删父表（题目）
            questionOptionRepo.deleteByQuestionIdIn(questionIds);
            questionAnalysisRepo.deleteByQuestionIdIn(questionIds);
            questionRepo.deleteAllById(questionIds);

            System.out.println("【fullUpdate】题目相关数据删除完成");
        }
        List<ScriptReviewPO> reviewList = dmScriptReviewMapper.findByScriptId(scriptId);
        if (!reviewList.isEmpty()) {
            dmScriptReviewMapper.deleteById(reviewList.get(0).getReviewId());
        }

        log.info("旧子表数据已清理: scriptId={}", scriptId);

        // ========== 3. 重新创建子表 ==========
        List<Long> stageIds = new ArrayList<>();
        if (req.getActs() != null) {
            for (int i = 0; i < req.getActs().size(); i++) {
                ScriptFullUploadReq.ActItem act = req.getActs().get(i);
                ScriptStagePO stage = new ScriptStagePO();
                stage.setScriptId(scriptId);
                stage.setStageNo(i + 1);
                stage.setStageName(act.getActName() != null ? act.getActName() : ("第" + (i + 1) + "幕"));
                stage.setUnlockStage(act.getUnlockStage() != null ? act.getUnlockStage() : "");
                stage = scriptStageMapper.save(stage);
                stageIds.add(stage.getStageId());
            }
        }

        List<Long> roleIds = new ArrayList<>();
        if (req.getRoles() != null) {
            for (int i = 0; i < req.getRoles().size(); i++) {
                ScriptFullUploadReq.RoleItem roleItem = req.getRoles().get(i);
                ScriptRolePO rolePo = new ScriptRolePO();
                rolePo.setScriptId(scriptId);
                rolePo.setRoleName(roleItem.getRoleName() != null ? roleItem.getRoleName() : ("角色" + (i + 1)));
                rolePo.setGender(roleItem.getGender());
                rolePo.setAge(roleItem.getAge());
                rolePo.setCharacterStory(roleItem.getCharacterStory());
                rolePo.setSecretInfo(roleItem.getSecretInfo());
                rolePo = scriptRoleMapper.save(rolePo);
                Long roleId = rolePo.getRoleId();
                roleIds.add(roleId);

                if (roleItem.getStages() != null) {
                    for (int j = 0; j < roleItem.getStages().size(); j++) {
                        ScriptFullUploadReq.RoleStageItem stageItem = roleItem.getStages().get(j);
                        RoleStageContentPO content = new RoleStageContentPO();
                        content.setScriptId(scriptId);
                        content.setRoleId(roleId);
                        Long stageId = j < stageIds.size() ? stageIds.get(j) : null;
                        if (stageId != null) content.setStageId(stageId);
                        content.setMainContent(stageItem.getMainContent() != null ? stageItem.getMainContent() : "");
                        content.setHintContent(stageItem.getHintContent());
                        content.setUnlockStage(stageItem.getUnlockStage());
                        roleStageContentMapper.save(content);
                    }
                }
            }
        }

        // 2. 线索处理：scene 直接存 stageNo，actOrder仅做前端排序用
        if (req.getClues() != null) {
            for (ScriptFullUploadReq.ClueItem clueItem : req.getClues()) {
                ScriptCluePO clue = new ScriptCluePO();
                clue.setScriptId(scriptId);
                clue.setClueName(clueItem.getClueName() != null ? clueItem.getClueName() : "");
                clue.setClueDescription(clueItem.getClueDescription());
                if (clueItem.getRoleId() != null && clueItem.getRoleId() >= 0 && clueItem.getRoleId() < roleIds.size()) {
                    clue.setRoleId(roleIds.get(clueItem.getRoleId()));
                }
                // actOrder 仅前端排序使用，不绑定scene
                clue.setActOrder(clueItem.getScence());
                // scene 绑定分幕序号stageNo，不再复用actOrder
                Integer targetStageNo = clueItem.getScence();
                clue.setScene(targetStageNo != null ? targetStageNo : 0);

                clue.setIsPublic(Boolean.TRUE.equals(clueItem.getIsPublic()) ? (byte) 1 : (byte) 0);
                clue.setImportanceLevel(clueItem.getImportanceLevel() != null ? clueItem.getImportanceLevel().byteValue() : (byte) 1);
                dmScriptClueMapper.save(clue);
            }
        }

        if (req.getHints() != null) {
            for (ScriptFullUploadReq.HintItem hintItem : req.getHints()) {
                ScriptHintPO hint = new ScriptHintPO();
                hint.setScriptId(scriptId);
                hint.setHintLevel(hintItem.getHintLevel() != null ? hintItem.getHintLevel().byteValue() : (byte) 1);
                hint.setHintContent(hintItem.getHintContent());
                hint.setTriggerCondition(hintItem.getTriggerCondition());
                hint.setActOrder(hintItem.getActOrder());
                if (hintItem.getTargetRoleId() != null && hintItem.getTargetRoleId() >= 0 && hintItem.getTargetRoleId() < roleIds.size()) {
                    hint.setTargetRoleId(roleIds.get(hintItem.getTargetRoleId()));
                }
                dmScriptHintMapper.save(hint);
            }
        }

        if (req.getQuestions() != null) {
            for (ScriptFullUploadReq.QuestionItem qi : req.getQuestions()) {
                GameQuestionPO question = new GameQuestionPO();
                question.setScriptId(scriptId);
                if (qi.getRoleId() != null && qi.getRoleId() >= 0 && qi.getRoleId() < roleIds.size()) {
                    question.setRoleId(roleIds.get(qi.getRoleId()));
                }
                question.setQuestionTitle(qi.getQuestionTitle() != null ? qi.getQuestionTitle() : "");
                question.setSortNum(qi.getSortNum() != null ? qi.getSortNum() : 1);
                question = questionRepo.save(question);

                // 保存选项
                if (qi.getOptions() != null) {
                    for (ScriptFullUploadReq.QuestionOptionItem opt : qi.getOptions()) {
                        GameQuestionOptionPO optPo = new GameQuestionOptionPO();
                        optPo.setQuestionId(question.getId());
                        optPo.setScriptId(scriptId);
                        if (qi.getRoleId() != null && qi.getRoleId() >= 0 && qi.getRoleId() < roleIds.size()) {
                            optPo.setRoleId(roleIds.get(qi.getRoleId()));
                        }
                        optPo.setOptionCode(opt.getOptionCode() != null ? opt.getOptionCode() : "");
                        optPo.setOptionContent(opt.getOptionContent() != null ? opt.getOptionContent() : "");
                        optPo.setIsCorrect(opt.getIsCorrect() != null ? opt.getIsCorrect() : 0);
                        optPo.setScore(opt.getScore() != null ? opt.getScore() : 0);
                        questionOptionRepo.save(optPo);
                    }
                }

                // 保存解析
                GameQuestionAnalysisPO analysisPo = new GameQuestionAnalysisPO();
                analysisPo.setQuestionId(question.getId());
                analysisPo.setScriptId(scriptId);
                if (qi.getRoleId() != null && qi.getRoleId() >= 0 && qi.getRoleId() < roleIds.size()) {
                    analysisPo.setRoleId(roleIds.get(qi.getRoleId()));
                }
                analysisPo.setAnalysis(qi.getAnalysis() != null ? qi.getAnalysis() : "");
                questionAnalysisRepo.save(analysisPo);
            }
        }

        if (req.getReview() != null) {
            ScriptFullUploadReq.ReviewItem reviewItem = req.getReview();
            ScriptReviewPO review = new ScriptReviewPO();
            review.setScriptId(scriptId);
            if (reviewItem.getMurdererRoleId() != null && reviewItem.getMurdererRoleId() >= 0 && reviewItem.getMurdererRoleId() < roleIds.size()) {
                review.setMurdererRoleId(roleIds.get(reviewItem.getMurdererRoleId()));
            }
            review.setFullReview(reviewItem.getFullReview());
            review.setCorrectEnding(reviewItem.getCorrectEnding());
            review.setWrongEnding(reviewItem.getWrongEnding());
            review.setTrickExplanation(reviewItem.getTrickExplanation());
            review.setTimeline(reviewItem.getTimeline());
            review.setMotivation(reviewItem.getMotivation());
            dmScriptReviewMapper.save(review);
        }

        log.info("剧本已更新: scriptId={}", scriptId);
        return scriptMapper.findOneByScriptId(scriptId);
    }



    @Override
    public List<ScriptPO> getMyScripts(Long creatorId) {
        return scriptMapper.findByCreatorIdOrderByCreateTimeDesc(creatorId);
    }

    @Override
    public Page<ScriptPO> adminList(ScriptSearchDTO dto) {
            Specification<ScriptPO> spec = (root, query, cb) -> {
                List<Predicate> predicates = new ArrayList<>();
                // 不硬编码 status，由前端传参
                if (dto.getStatus() != null) {
                    predicates.add(cb.equal(root.get("status"), dto.getStatus()));
                }
                if (dto.getScriptType() != null && !dto.getScriptType().isBlank()) {
                    predicates.add(cb.equal(root.get("scriptType"), dto.getScriptType()));
                }
                if (dto.getDifficulty() != null) {
                    predicates.add(cb.equal(root.get("difficulty"), dto.getDifficulty()));
                }
                if (dto.getKeyword() != null && !dto.getKeyword().isBlank()) {
                    predicates.add(cb.like(root.get("scriptName"), "%" + dto.getKeyword() + "%"));
                }
                return cb.and(predicates.toArray(new Predicate[0]));
            };
            Sort sort = Sort.by(Sort.Direction.DESC, "createTime");
            Pageable pageable = PageRequest.of(dto.getPageNum() - 1, dto.getPageSize(), sort);
            return scriptMapper.findAll(spec, pageable);
    }

    @Override
    public ScriptDetailVO getScriptDetail(Long scriptId) {
        ScriptDetailVO vo = new ScriptDetailVO();
        vo.setScriptInfo(getById(scriptId));
        vo.setStages(getStagesByScriptId(scriptId));
        vo.setRoles(getRolesWithContent(scriptId));
        vo.setClues(getCluesByScriptId(scriptId));
        vo.setHints(getHintsByScriptId(scriptId));
        vo.setReview(getReviewByScriptId(scriptId));
        vo.setQuestions(getQuestionsWithDetail(scriptId)); // [ADD] 加载题目（含选项和解析）
        return vo;
    }

    @Override
    public void updateStatus(Long scriptId, Byte status) {
        ScriptPO script = getById(scriptId);
        if (script == null) {
            throw new RuntimeException("剧本不存在: " + scriptId);
        }
        script.setStatus(status);
        scriptMapper.save(script);
        log.info("剧本状态已更新: scriptId={}, status={}", scriptId, status);
    }

    @Override
    public void updateClue(ScriptCluePO clue) {
        if (clue.getClueId() == null) {
            throw new RuntimeException("修改线索必须传入clueId");
        }
        dmScriptClueMapper.save(clue);
    }

    @Override
    public void updateHint(ScriptHintPO hint) {
        if (hint.getHintId() == null) {
            throw new RuntimeException("修改扶车提示必须传入hintId");
        }
        dmScriptHintMapper.save(hint);
    }

    @Override
    public void updateReview(ScriptReviewPO review) {
        if (review.getReviewId() == null) {
            // 如果没有复盘记录则新增
            dmScriptReviewMapper.save(review);
        } else {
            dmScriptReviewMapper.save(review);
        }
    }

    @Override
    public List<ScriptStagePO> getStagesByScriptId(Long scriptId) {
        return scriptStageMapper.findByScriptIdOrderByStageNoAsc(scriptId);
    }

    @Override
    public List<ScriptDetailVO.ScriptRoleVO> getRolesWithContent(Long scriptId) {
        List<ScriptRolePO> roles = scriptRoleMapper.findByScriptId(scriptId);
        List<ScriptDetailVO.ScriptRoleVO> result = new ArrayList<>();
        for (ScriptRolePO role : roles) {
            ScriptDetailVO.ScriptRoleVO roleVO = new ScriptDetailVO.ScriptRoleVO();
            roleVO.setRoleInfo(role);
            roleVO.setStageContents(
                    roleStageContentMapper.findByScriptIdAndRoleId(scriptId, role.getRoleId())
            );
            result.add(roleVO);
        }
        return result;
    }

    @Override
    public List<ScriptCluePO> getCluesByScriptId(Long scriptId) {
        return dmScriptClueMapper.findByScriptId(scriptId);
    }

    @Override
    public List<ScriptHintPO> getHintsByScriptId(Long scriptId) {
        return dmScriptHintMapper.findByScriptId(scriptId);
    }

    @Override
    public ScriptReviewPO getReviewByScriptId(Long scriptId) {
        List<ScriptReviewPO> list = dmScriptReviewMapper.findByScriptId(scriptId);
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public ScriptReviewPO addReview(ScriptReviewPO review) {
        return dmScriptReviewMapper.save(review);
    }

    @Override
    public ScriptHintPO addHint(ScriptHintPO hint) {
        return dmScriptHintMapper.save(hint);
    }

    private ScriptPO dto2PO(ScriptDto scriptDto) {
        ScriptPO scriptPO=new ScriptPO();
        BeanUtils.copyProperties(scriptDto,scriptPO);
        return scriptPO;
    }
    // [ADD] 查询剧本全部题目（含选项和解析），用于 ScriptDetailVO
    private List<QuestionDetailVO> getQuestionsWithDetail(Long scriptId) {
        List<GameQuestionPO> questions = questionRepo.findByScriptId(scriptId);
        List<QuestionDetailVO> result = new ArrayList<>();
        for (GameQuestionPO q : questions) {
            QuestionDetailVO vo = new QuestionDetailVO();
            BeanUtils.copyProperties(q, vo);
            vo.setId(q.getId());

            // 选项
            List<GameQuestionOptionPO> optPOs = questionOptionRepo.findByQuestionId(q.getId());
            List<QuestionOptionVO> optVOs = new ArrayList<>();
            for (GameQuestionOptionPO optPO : optPOs) {
                QuestionOptionVO optVO = new QuestionOptionVO();
                BeanUtils.copyProperties(optPO, optVO);
                optVOs.add(optVO);
            }
            vo.setOptions(optVOs);

            // 解析
            List<GameQuestionAnalysisPO> analysisList = questionAnalysisRepo.findByQuestionId(q.getId());
            if (!analysisList.isEmpty()) {
                vo.setAnalysis(analysisList.get(0).getAnalysis());
            }

            result.add(vo);
        }
        return result;
    }

}
