/**
 * @Author: 弗
 * @Description:
 * @DateTime: 2026/6/25 17:43
 * @Component:
 **/
package com.wn.service.impl.script;

import com.wn.entity.R;
import com.wn.entity.room.RoomPlayerPO;
import com.wn.entity.script.questions.GameQuestionAnalysisPO;
import com.wn.entity.script.questions.GameQuestionOptionPO;
import com.wn.entity.script.questions.GameQuestionPO;
import com.wn.entity.script.questions.dto.QuestionAddReq;
import com.wn.entity.script.questions.vo.*;

import com.wn.mapper.room.RoomPlayerMapper;
import com.wn.mapper.script.GameQuestionAnalysisRepository;
import com.wn.mapper.script.GameQuestionOptionRepository;
import com.wn.mapper.script.GameQuestionRepository;
import com.wn.service.script.GameQuestionService;
import jakarta.annotation.Resource;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
public class GameQuestionServiceImpl implements GameQuestionService {

    @Resource
    private GameQuestionRepository questionRepo;
    @Resource
    private GameQuestionOptionRepository optionRepo;
    @Resource
    private GameQuestionAnalysisRepository analysisRepo;
    @Resource
    private RoomPlayerMapper roomPlayerMapper;
    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    // ========== 玩家查询：剧本+角色ID 查题目 ==========
    @Override
    @Transactional(readOnly = true)
    public R getQuestionByRole(Long scriptId, Long roleId) {
        System.out.println("【getQuestionByRole】查询题目，scriptId=" + scriptId + ", roleId=" + roleId);

        List<GameQuestionPO> poList = questionRepo.findByScriptIdAndRoleIdOrderBySortNumAsc(scriptId, roleId);
        List<QuestionVO> voList = new ArrayList<>();

        for (GameQuestionPO po : poList) {
            QuestionVO vo = new QuestionVO();
            BeanUtils.copyProperties(po, vo);
            vo.setQuestionId(po.getId());

            // ✅ 用 repository 查，避免懒加载异常（比 po.getOptionList() 更稳妥）
            List<GameQuestionOptionPO> optPOList = optionRepo.findByQuestionId(po.getId());
            List<QuestionOptionVO> optVOList = new ArrayList<>();
            for (GameQuestionOptionPO optPO : optPOList) {
                QuestionOptionVO optVo = new QuestionOptionVO();
                BeanUtils.copyProperties(optPO, optVo);
                optVOList.add(optVo);
            }
            vo.setOptions(optVOList);
            voList.add(vo);
        }

        System.out.println("【getQuestionByRole】查询完成，题目数: " + voList.size());
        return R.success(voList);
    }

    // ========== 后台新增题目 ==========
    @Override
    @Transactional(rollbackFor = Exception.class)
    public R addQuestion(QuestionAddReq req) {
        System.out.println("【addQuestion】开始新增题目: " + req.getQuestionTitle());

        GameQuestionPO question = new GameQuestionPO();
        BeanUtils.copyProperties(req, question);
        GameQuestionPO saveQ = questionRepo.save(question);
        Long qId = saveQ.getId();
        System.out.println("【addQuestion】题目保存成功，ID: " + qId);

        // 保存选项
        List<GameQuestionOptionPO> optList = new ArrayList<>();
        List<QuestionAddReq.QuestionOptionDto> dtoList = req.getOptionList();
        if (dtoList != null) {
            for (QuestionAddReq.QuestionOptionDto dto : dtoList) {
                GameQuestionOptionPO opt = new GameQuestionOptionPO();
                BeanUtils.copyProperties(dto, opt);
                opt.setQuestionId(qId);
                opt.setScriptId(req.getScriptId());
                opt.setRoleId(req.getRoleId());
                optList.add(opt);
            }
            optionRepo.saveAll(optList);
            System.out.println("【addQuestion】选项保存完成，数量: " + optList.size());
        }

        // 保存解析
        GameQuestionAnalysisPO analysis = new GameQuestionAnalysisPO();
        BeanUtils.copyProperties(req, analysis);
        analysis.setQuestionId(qId);
        analysisRepo.save(analysis);
        System.out.println("【addQuestion】解析保存完成");

        return R.success(saveQ);
    }

    // ========== 答题提交 ==========
    @Override
    @Transactional(rollbackFor = Exception.class)
    public R submitAnswer(AnswerSubmitReq req, Long scriptId, Long roleId, String roomId, Long userId) {
        System.out.println("【submitAnswer】开始答题，roomId=" + roomId + ", userId=" + userId + ", questionId=" + req.getQuestionId());

        // 1. 校验题目
        Optional<GameQuestionPO> questionOpt = questionRepo.findById(req.getQuestionId());
        if (questionOpt.isEmpty()) {
            System.out.println("【submitAnswer】题目不存在");
            return R.error("题目不存在");
        }
        GameQuestionPO targetQuestion = questionOpt.get();
        if (!targetQuestion.getScriptId().equals(scriptId) || !targetQuestion.getRoleId().equals(roleId)) {
            System.out.println("【submitAnswer】无权限作答");
            return R.error("无权限作答该题目");
        }

        // 2. 检查是否已答过
        String answeredKey = "answered:" + roomId + ":" + userId + ":" + req.getQuestionId();
        Boolean answered = redisTemplate.hasKey(answeredKey);
        if (Boolean.TRUE.equals(answered)) {
            System.out.println("【submitAnswer】已答过，重复提交");
            return R.error("该题目您已作答，不能重复提交");
        }

        // 3. 判分
        List<GameQuestionOptionPO> allOpt = optionRepo.findByQuestionId(req.getQuestionId());
        int totalScore = 0;

        // ✅ 判空，防止 NPE
        List<String> selectCodes = req.getSelectCodes();
        if (selectCodes == null) {
            selectCodes = Collections.emptyList();
        }

        for (GameQuestionOptionPO opt : allOpt) {
            if (opt.getIsCorrect() == 1 && selectCodes.contains(opt.getOptionCode())) {
                totalScore += opt.getScore();
            }
        }
        System.out.println("【submitAnswer】本题得分: " + totalScore);

        // 4. 累加到玩家总分
        RoomPlayerPO player = roomPlayerMapper.findByRoomIdAndUserIdAndLeaveTimeIsNull(roomId, userId);
        if (player != null) {
            int currentScore = player.getFinalScore() != null ? player.getFinalScore() : 0;
            player.setFinalScore(currentScore + totalScore);
            roomPlayerMapper.save(player);
            System.out.println("【submitAnswer】累计总分: " + player.getFinalScore());
        }

        // 5. 标记已答（Redis）
        redisTemplate.opsForValue().set(answeredKey, "1", 24, TimeUnit.HOURS);
        System.out.println("【submitAnswer】已写入 Redis 防重标记");

        // 6. 获取解析
        String analysisText = "暂无解析";
        List<GameQuestionAnalysisPO> analysisList = analysisRepo.findByQuestionId(req.getQuestionId());
        if (!analysisList.isEmpty()) {
            analysisText = analysisList.get(0).getAnalysis();
        }

        // 7. 返回结果
        AnswerResultVO resultVo = new AnswerResultVO();
        resultVo.setTotalScore(totalScore);
        resultVo.setAnalysis(analysisText);
        resultVo.setTotalScoreAll(player != null ? player.getFinalScore() : 0);

        System.out.println("【submitAnswer】答题完成");
        return R.success(resultVo);
    }

    // ========== 获取玩家总得分 ==========
    @Override
    @Transactional(readOnly = true)
    public R getPlayerTotalScore(String roomId, Long userId) {
        RoomPlayerPO player = roomPlayerMapper.findByRoomIdAndUserIdAndLeaveTimeIsNull(roomId, userId);
        int score = player != null && player.getFinalScore() != null ? player.getFinalScore() : 0;

        Map<String, Object> result = new HashMap<>();
        result.put("totalScore", score);
        return R.success(result);
    }

    // ========== 后台根据剧本查全部题目 ==========
    @Override
    @Transactional(readOnly = true)
    public R listAllQuestionByScript(Long scriptId) {
        List<GameQuestionPO> allList = questionRepo.findByScriptId(scriptId);
        return R.success(allList);
    }

    // ========== 题目详情 ==========
    @Override
    @Transactional(readOnly = true)
    public R getQuestionDetail(Long id) {
        Optional<GameQuestionPO> optional = questionRepo.findById(id);
        if (optional.isEmpty()) {
            return R.error("题目不存在");
        }
        GameQuestionPO po = optional.get();
        List<GameQuestionOptionPO> optionPOList = optionRepo.findByQuestionId(id);
        List<GameQuestionAnalysisPO> analysisList = analysisRepo.findByQuestionId(id);

        QuestionDetailVO vo = new QuestionDetailVO();
        BeanUtils.copyProperties(po, vo);
        List<QuestionOptionVO> optVOList = new ArrayList<>();
        for (GameQuestionOptionPO optPO : optionPOList) {
            QuestionOptionVO optVo = new QuestionOptionVO();
            BeanUtils.copyProperties(optPO, optVo);
            optVo.setIsCorrect(optPO.getIsCorrect());
            optVo.setScore(optPO.getScore());
            optVOList.add(optVo);
        }
        vo.setOptions(optVOList);
        if (!analysisList.isEmpty()) {
            vo.setAnalysis(analysisList.get(0).getAnalysis());
        } else {
            vo.setAnalysis("暂无解析");
        }
        return R.success(vo);
    }

    // ========== 编辑题目 ==========
    @Override
    @Transactional(rollbackFor = Exception.class)
    public R editQuestion(Long id, QuestionAddReq req) {
        System.out.println("【editQuestion】开始编辑题目，ID: " + id);

        Optional<GameQuestionPO> optional = questionRepo.findById(id);
        if (optional.isEmpty()) {
            return R.error("题目不存在");
        }
        GameQuestionPO question = optional.get();
        BeanUtils.copyProperties(req, question);
        GameQuestionPO updateQ = questionRepo.save(question);
        System.out.println("【editQuestion】题目基本信息已更新");

        // 先删旧的
        optionRepo.deleteByQuestionId(id);
        analysisRepo.deleteByQuestionId(id);
        System.out.println("【editQuestion】旧选项和解析已删除");

        // 再插新的
        List<GameQuestionOptionPO> optList = new ArrayList<>();
        List<QuestionAddReq.QuestionOptionDto> dtoList = req.getOptionList();
        if (dtoList != null) {
            for (QuestionAddReq.QuestionOptionDto dto : dtoList) {
                GameQuestionOptionPO opt = new GameQuestionOptionPO();
                BeanUtils.copyProperties(dto, opt);
                opt.setQuestionId(id);
                opt.setScriptId(req.getScriptId());
                opt.setRoleId(req.getRoleId());
                optList.add(opt);
            }
            optionRepo.saveAll(optList);
            System.out.println("【editQuestion】新选项已保存，数量: " + optList.size());
        }

        GameQuestionAnalysisPO analysis = new GameQuestionAnalysisPO();
        BeanUtils.copyProperties(req, analysis);
        analysis.setQuestionId(id);
        analysisRepo.save(analysis);
        System.out.println("【editQuestion】新解析已保存");

        // 组装返回
        QuestionDetailVO vo = new QuestionDetailVO();
        BeanUtils.copyProperties(updateQ, vo);

        List<GameQuestionOptionPO> opts = optionRepo.findByQuestionId(id);
        List<QuestionOptionVO> optVos = new ArrayList<>();
        for (GameQuestionOptionPO opt : opts) {
            QuestionOptionVO ov = new QuestionOptionVO();
            BeanUtils.copyProperties(opt, ov);
            optVos.add(ov);
        }
        vo.setOptions(optVos);

        List<GameQuestionAnalysisPO> analysisList = analysisRepo.findByQuestionId(id);
        if (!analysisList.isEmpty()) {
            vo.setAnalysis(analysisList.get(0).getAnalysis());
        } else {
            vo.setAnalysis("暂无解析");
        }

        System.out.println("【editQuestion】编辑完成");
        return R.success(vo);
    }

    // ========== 删除题目 ==========
    @Override
    @Transactional(rollbackFor = Exception.class)
    public R deleteQuestion(Long id) {
        System.out.println("【deleteQuestion】开始删除题目，ID: " + id);

        // ✅ 顺序：先删子表，再删父表
        optionRepo.deleteByQuestionId(id);
        System.out.println("【deleteQuestion】选项已删除");

        analysisRepo.deleteByQuestionId(id);
        System.out.println("【deleteQuestion】解析已删除");

        questionRepo.deleteById(id);
        System.out.println("【deleteQuestion】题目已删除");

        return R.success();
    }
}