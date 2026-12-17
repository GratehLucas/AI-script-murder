package com.wn.service.impl.script;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.wn.entity.R;
import com.wn.entity.clue.ScriptCluePO;
import com.wn.entity.dm.ScriptReviewPO;
import com.wn.entity.script.*;

import com.wn.entity.script.questions.dto.QuestionAddReq;
import com.wn.entity.script.stage.ScriptStagePO;
import com.wn.entity.script.stage.req.RoleStageContentAddReq;
import com.wn.entity.script.stage.req.ScriptRoleAddReq;
import com.wn.entity.script.stage.req.ScriptStageAddReq;
import com.wn.mapper.script.AiScriptTaskMapper;
import com.wn.service.clue.ClueService;

import com.wn.service.script.AiScriptGenService;
import com.wn.service.script.GameQuestionService;
import com.wn.service.script.ScriptService;
import com.wn.service.script.ScriptStageService;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.TextBlock;
import io.agentscope.harness.agent.HarnessAgent;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * @Author: 杜江
 * @Description: AI剧本杀服务类实现类（新增复盘reviewInfo + 角色答题questionList保存逻辑）
 * @DateTime: 2026/7/1
 **/
@Slf4j
@Service
public class AiScriptGenServiceImpl implements AiScriptGenService {

    @Resource
    private AiScriptTaskMapper taskMapper;

    @Resource
    private HarnessAgent plotDesignAgent;

    @Resource
    private ScriptService scriptService;

    @Resource
    private ScriptStageService scriptStageService;

    @Resource
    private ClueService clueService;

    // 新增题目服务注入
    @Resource
    private GameQuestionService gameQuestionService;

    /**
     * 提交剧本生成任务
     * 输入类型不变（ScriptGenRequest），保存入库改为调用7个Service层方法
     * 1.剧本基础 2.分幕 3.角色 4.角色分幕 5.线索 6.复盘 7.角色答题题目
     */
    @Override
    public Long submitTask(ScriptGenRequest request, Long userId) {
        AiScriptTaskPO task = AiScriptTaskPO.builder()
                .userId(userId)
                .taskStatus(0)
                .progress(0)
                .scriptTheme(request.getTheme())
                .scriptType(request.getScriptType())
                .playerCount(String.valueOf(request.getPlayerCount()))
                .difficulty("2")
                .build();
        taskMapper.save(task);

        CompletableFuture.runAsync(() -> {
            try {
                updateProgress(task.getTaskId(), 1, 10);

                // ========== 第一步：调用AI生成完整剧本（7模块一次性输出，新增questionList） ==========
                String fullScriptJson = generateFullScript(request).block();
                log.info("AI返回的完整剧本原始内容: {}", fullScriptJson);
                String cleanJson = extractPureJson(fullScriptJson);
                log.info("提取后的纯净JSON: {}", cleanJson);

                JSONObject rootJson = JSON.parseObject(cleanJson);

                updateProgress(task.getTaskId(), 1, 20);

                // ========== 第二步：保存剧本基本信息 ==========
                Long scriptId = saveScript(rootJson.getJSONObject("scriptInfo"),request.getUserId());
                task.setScriptId(scriptId);
                taskMapper.save(task);

                updateProgress(task.getTaskId(), 1, 35);

                // ========== 第三步：保存分幕阶段 ==========
                Map<Integer, Long> stageIdMap = saveStages(scriptId, rootJson.getJSONArray("stageList"));

                updateProgress(task.getTaskId(), 1, 50);

                // ========== 第四步：保存角色信息，缓存 roleName -> roleId 映射（给题目用） ==========
                Map<String, Long> roleIdMap = saveRoles(scriptId, rootJson.getJSONArray("roleList"));

                updateProgress(task.getTaskId(), 1, 70);

                // ========== 第五步：保存角色分幕剧情 ==========
                saveRoleStageContents(scriptId, rootJson.getJSONArray("roleStageContentList"),
                        roleIdMap, stageIdMap);

                updateProgress(task.getTaskId(), 1, 78);

                // ========== 第六步：保存线索信息 ==========
                saveClues(scriptId, rootJson.getJSONArray("clueList"), roleIdMap);

                updateProgress(task.getTaskId(), 1, 85);

                // ========== 第七步：保存复盘信息 reviewInfo ==========
                saveReview(scriptId, rootJson.getJSONObject("reviewInfo"), roleIdMap);

                updateProgress(task.getTaskId(), 1, 90);

                // ========== 第八步：新增 生成并保存角色答题题目 questionList ==========
                saveQuestions(scriptId, rootJson.getJSONArray("questionList"), roleIdMap);

                updateProgress(task.getTaskId(), 2, 100);

                log.info("剧本+题目生成全部完成，taskId={}, scriptId={}", task.getTaskId(), scriptId);

            } catch (Exception e) {
                AiScriptTaskPO failedTask = taskMapper.findById(task.getTaskId()).orElse(task);
                failedTask.setTaskStatus(-1);
                failedTask.setErrorMsg(e.getMessage());
                taskMapper.save(failedTask);
                log.error("剧本生成整体流程失败", e);
            }
        });

        return task.getTaskId();
    }

    @Override
    public AiScriptTaskPO getTaskStatus(Long taskId) {
        return taskMapper.findById(taskId).orElse(null);
    }

    // ==================== 私有辅助方法 ====================
    private void updateProgress(Long taskId, int status, int progress) {
        AiScriptTaskPO task = taskMapper.findById(taskId).orElse(null);
        if (task != null) {
            task.setTaskStatus(status);
            task.setProgress(progress);
            taskMapper.save(task);
        }
    }

    /**
     * 调用AI生成完整剧本数据（7个模块：新增questionList答题题目模块）
     * 强制输出规则写入Prompt，严格对齐QuestionAddReq接收参数
     */
    private Mono<String> generateFullScript(ScriptGenRequest request) {
        String skillContent = readSkillFile("skill/plot_design_skill.md");
        String difficulty = request.getDifficulty() != null ? request.getDifficulty() : "中等";

        String prompt = String.format("""
                %s

                用户需求：
                主题：%s
                类型：%s
                人数：%d人
                难度：%s
                背景描述：%s

                【重要输出要求】
                1. 输出包含7个模块的完整JSON：scriptInfo、stageList、roleList、roleStageContentList、clueList、reviewInfo、questionList
                2. roleStageContentList 中的每一项必须额外包含 roleName（角色名称）和 stageNo（阶段序号）字段，用于保存时关联真实ID
                3. clueList 中的每一条线索必须携带roleName，禁止空字符串、roleId=0
                4. reviewInfo复盘模块严格遵循接口格式：scriptId、roleName、fullReview、correctEnding、wrongEnding、trickExplanation、timeline、motivation
                5. 分幕数量最少5幕（含结束幕），最后一幕必须是 result 类型

                ========== 新增questionList题目模块强制规范（严格遵守） ==========
                1. questionList 数组：每个角色固定生成4道单选题，总题目数 = 角色总数 × 4
                2. 单题JSON字段结构（对齐后端QuestionAddReq）：
                   {
                     "scriptName": "剧本名称（和scriptInfo.scriptName保持一致）",
                     "roleName": "对应角色名称（来自roleList.roleName）",
                     "questionTitle": "题干，必须紧扣该角色自身身世、秘密、动机、剧本经历，不能通用",
                     "sortNum": "当前角色内题目排序，同一角色4道题依次为1、2、3、4",
                     "optionList": [4个固定选项A/B/C/D],
                     "analysis": "题目解析，只能使用剧本内真实设定，禁止编造剧情"
                   }
                3. optionList单选项结构（对齐QuestionOptionDto）：
                   {
                     "optionCode": "A/B/C/D",
                     "optionContent": "选项文字",
                     "isCorrect": 0或1，**单题只能有且仅有1个选项=1，其余全部=0**，严格单选
                     "score": 正确选项固定25，错误选项固定0
                   }
                4. 硬性约束：
                   - 每题4个选项，唯一正确答案25分，其余0分
                   - 解析内容必须来自对应角色characterStory、secretInfo、复盘诡计、个人分幕剧情
                   - 同一角色4道题排序sortNum依次1-4，不重复、不跳号
                """, skillContent, request.getTheme(), request.getScriptType(),
                request.getPlayerCount(), difficulty, request.getDescription());

        Msg msg = Msg.builder()
                .content(TextBlock.builder().text(prompt).build())
                .build();

        return plotDesignAgent.call(msg)
                .map(result -> result.getContent().stream()
                        .filter(b -> b instanceof TextBlock)
                        .map(b -> ((TextBlock) b).getText())
                        .collect(java.util.stream.Collectors.joining("\n")));
    }

    private String readSkillFile(String filePath) {
        try {
            org.springframework.core.io.ClassPathResource resource =
                    new org.springframework.core.io.ClassPathResource(filePath);
            if (!resource.exists()) {
                log.warn("Skill 文件不存在: {}", filePath);
                return "";
            }
            try (java.io.InputStream is = resource.getInputStream()) {
                return new String(is.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            }
        } catch (java.io.IOException e) {
            log.error("读取 skill 文件失败: {}", filePath, e);
            return "";
        }
    }

    // ==================== 保存方法 ====================
    /**
     * 保存剧本基本信息
     * 调用：scriptService.addScriptAndReturn(scriptDto)
     * 修复点：Integer/String -> Byte 类型转换、修正price字段名
     */
    private Long saveScript(JSONObject scriptInfoJson, Long userId) {
        ScriptDto scriptDto = new ScriptDto();
        scriptDto.setCreatorId(userId);
        scriptDto.setScriptName(scriptInfoJson.getString("scriptName"));
        scriptDto.setCoverImage(scriptInfoJson.getString("coverImage") == null ? "" : scriptInfoJson.getString("coverImage"));
        scriptDto.setScriptType(scriptInfoJson.getString("scriptType"));

        // Integer转Byte 修复
        Integer diffInt = scriptInfoJson.getInteger("difficulty");
        scriptDto.setDifficulty(diffInt == null ? (byte) 1 : diffInt.byteValue());

        scriptDto.setPlayerCount(scriptInfoJson.getInteger("playerCount") == null ? 0 : scriptInfoJson.getInteger("playerCount"));
        scriptDto.setMaleCount(scriptInfoJson.getInteger("maleCount") == null ? 0 : scriptInfoJson.getInteger("maleCount"));
        scriptDto.setFemaleCount(scriptInfoJson.getInteger("femaleCount") == null ? 0 : scriptInfoJson.getInteger("femaleCount"));
        scriptDto.setDuration(scriptInfoJson.getInteger("duration") == null ? 0 : scriptInfoJson.getInteger("duration"));
        scriptDto.setDescription(scriptInfoJson.getString("description") == null ? "" : scriptInfoJson.getString("description"));
        scriptDto.setBackgroundStory(scriptInfoJson.getString("backgroundStory") == null ? "" : scriptInfoJson.getString("backgroundStory"));

        BigDecimal price = scriptInfoJson.getBigDecimal("price");
        scriptDto.setPrice(price == null ? BigDecimal.ZERO : price);

        scriptDto.setAuthor(scriptInfoJson.getString("author") == null ? "AI创作" : scriptInfoJson.getString("author"));

        // String转Byte isAiGenerated
        String aiGenStr = scriptInfoJson.getString("isAiGenerated");
        byte aiByte;
        try {
            aiByte = Byte.parseByte(aiGenStr);
        } catch (Exception e) {
            aiByte = 1;
        }
        scriptDto.setIsAiGenerated(aiByte);

        // String转Byte status
        String statusStr = scriptInfoJson.getString("status");
        byte statusByte;
        try {
            statusByte = Byte.parseByte(statusStr);
        } catch (Exception e) {
            statusByte = 0;
        }
        scriptDto.setStatus(statusByte);

        scriptDto.setPlayCount(scriptInfoJson.getInteger("playCount") == null ? 0 : scriptInfoJson.getInteger("playCount"));

        ScriptPO saved = scriptService.addScriptAndReturn(scriptDto);
        log.info("【剧本信息】保存成功，scriptId={}, name={}", saved.getScriptId(), saved.getScriptName());
        return saved.getScriptId();
    }

    /**
     * 保存分幕阶段列表
     * 调用：scriptStageService.addScriptStage(req)
     */
    private Map<Integer, Long> saveStages(Long scriptId, JSONArray stageList) {
        Map<Integer, Long> stageIdMap = new HashMap<>();
        if (stageList == null || stageList.isEmpty()) {
            log.warn("分幕列表为空，跳过保存");
            return stageIdMap;
        }

        for (int i = 0; i < stageList.size(); i++) {
            JSONObject stageJson = stageList.getJSONObject(i);
            ScriptStageAddReq req = new ScriptStageAddReq();
            req.setScriptId(scriptId);
            req.setStageNo(stageJson.getInteger("stageNo"));
            req.setStageName(stageJson.getString("stageName"));
            req.setUnlockStage(stageJson.getString("unlockStage"));

            R result = scriptStageService.addScriptStage(req);
            ScriptStagePO stagePO = (ScriptStagePO) result.get("data");
            Long stageId = stagePO.getStageId();
            stageIdMap.put(stageJson.getInteger("stageNo"), stageId);
            log.info("【分幕阶段】保存成功，stageNo={}, stageName={}, stageId={}",
                    stageJson.getInteger("stageNo"), stageJson.getString("stageName"), stageId);
        }
        return stageIdMap;
    }

    /**
     * 保存角色列表
     * 调用：scriptStageService.addScriptRole(req)
     * 返回 roleName -> roleId 映射，给题目匹配真实角色ID使用
     */
    private Map<String, Long> saveRoles(Long scriptId, JSONArray roleList) {
        Map<String, Long> roleIdMap = new HashMap<>();
        if (roleList == null || roleList.isEmpty()) {
            log.warn("角色列表为空，跳过保存");
            return roleIdMap;
        }

        for (int i = 0; i < roleList.size(); i++) {
            JSONObject roleJson = roleList.getJSONObject(i);
            ScriptRoleAddReq req = new ScriptRoleAddReq();
            req.setScriptId(scriptId);
            String roleName = roleJson.getString("roleName");
            req.setRoleName(roleName);
            req.setGender(roleJson.getString("gender") == null ? "未知" : roleJson.getString("gender"));
            try {
                req.setAge(roleJson.getInteger("age"));
            } catch (Exception e) {
                req.setAge(0);
            }
            req.setCharacterStory(roleJson.getString("characterStory") == null ? "" : roleJson.getString("characterStory"));
            req.setSecretInfo(roleJson.getString("secretInfo") == null ? "" : roleJson.getString("secretInfo"));

            R result = scriptStageService.addScriptRole(req);
            ScriptRolePO rolePO = (ScriptRolePO) result.get("data");
            Long roleId = rolePO.getRoleId();
            roleIdMap.put(roleName, roleId);
            log.info("【角色信息】保存成功，roleName={}, roleId={}", roleName, roleId);
        }
        return roleIdMap;
    }

    /**
     * 保存角色分幕剧情
     * 调用：scriptStageService.addRoleStageContent(req)
     */
    private void saveRoleStageContents(Long scriptId, JSONArray contentList,
                                       Map<String, Long> roleIdMap,
                                       Map<Integer, Long> stageIdMap) {
        if (contentList == null || contentList.isEmpty()) {
            log.warn("角色分幕内容列表为空，跳过保存");
            return;
        }
        int successCount = 0;
        int skipCount = 0;
        for (int i = 0; i < contentList.size(); i++) {
            JSONObject contentJson = contentList.getJSONObject(i);
            String roleName = contentJson.getString("roleName");
            Long roleId = roleIdMap.get(roleName);
            if (roleId == null) {
                log.warn("【角色分幕剧情】无法匹配角色，跳过，roleName={}", roleName);
                skipCount++;
                continue;
            }
            Integer stageNo = contentJson.getInteger("stageNo");
            Long stageId = stageIdMap.get(stageNo);
            if (stageId == null) {
                log.warn("【角色分幕剧情】无法匹配分幕，跳过，stageNo={}", stageNo);
                skipCount++;
                continue;
            }
            RoleStageContentAddReq req = new RoleStageContentAddReq();
            req.setScriptId(scriptId);
            req.setRoleId(roleId);
            req.setStageId(stageId);
            req.setMainContent(contentJson.getString("mainContent") == null ? "" : contentJson.getString("mainContent"));
            req.setHintContent(contentJson.getString("hintContent") == null ? "" : contentJson.getString("hintContent"));
            req.setUnlockStage(contentJson.getString("unlockStage") == null ? "" : contentJson.getString("unlockStage"));
            scriptStageService.addRoleStageContent(req);
            successCount++;
        }
        log.info("【角色分幕剧情】保存完成，成功={}条，跳过={}条", successCount, skipCount);
    }

    /**
     * 保存线索列表
     * 调用：clueService.addClue(scriptCluePO)
     */
    private void saveClues(Long scriptId, JSONArray clueList, Map<String, Long> roleIdMap) {
        if (clueList == null || clueList.isEmpty()) {
            log.warn("线索列表为空，跳过保存");
            return;
        }
        int successCount = 0;
        LocalDateTime now = LocalDateTime.now();

        for (int i = 0; i < clueList.size(); i++) {
            JSONObject clueJson = clueList.getJSONObject(i);
            ScriptCluePO cluePO = new ScriptCluePO();
            cluePO.setRoleId(0L);
            cluePO.setScriptId(scriptId);
            cluePO.setClueName(clueJson.getString("clueName") == null ? "" : clueJson.getString("clueName"));
            cluePO.setClueDescription(clueJson.getString("clueDescription") == null ? "" : clueJson.getString("clueDescription"));
            cluePO.setScene(clueJson.getInteger("scene") == null ? 0 : clueJson.getInteger("scene"));
            cluePO.setUnlockCondition(clueJson.getString("unlockCondition") == null ? "" : clueJson.getString("unlockCondition"));
            cluePO.setActOrder(clueJson.getInteger("actOrder") == null ? 0 : clueJson.getInteger("actOrder"));

            String publicStr = clueJson.getString("isPublic");
            byte publicByte;
            try {
                publicByte = Byte.parseByte(publicStr);
            } catch (Exception e) {
                publicByte = 0;
            }
            cluePO.setIsPublic(publicByte);

            String levelStr = clueJson.getString("importanceLevel");
            byte levelByte = 2;
            try {
                if (levelStr != null && levelStr.contains("-")) {
                    levelStr = levelStr.split("-")[0];
                }
                levelByte = Byte.parseByte(levelStr);
            } catch (Exception e) {
                log.warn("线索importanceLevel解析失败，原值：{}", levelStr);
            }
            cluePO.setImportanceLevel(levelByte);

            cluePO.setCreateTime(now);

            String roleName = clueJson.getString("roleName");
            if (roleName != null && !roleName.isBlank()) {
                if (roleIdMap.containsKey(roleName)) {
                    Long realRoleId = roleIdMap.get(roleName);
                    cluePO.setRoleId(realRoleId);
                    log.debug("线索[{}]匹配到角色：{}，真实roleId={}", cluePO.getClueName(), roleName, realRoleId);
                } else {
                    log.warn("线索[{}]匹配不到已保存的角色名：{}，roleId置0", cluePO.getClueName(), roleName);
                }
            } else {
                log.debug("线索[{}]无绑定角色，roleId=0", cluePO.getClueName());
            }

            try {
                clueService.addClue(cluePO);
                successCount++;
            } catch (com.wn.utils.exception.GlobalException e) {
                log.error("保存线索【{}】校验失败，错误信息：{}", cluePO.getClueName(), e.getMessage(), e);
            }
        }
        log.info("【线索信息】保存完成，成功{}条", successCount);
    }

    /**
     * 保存剧本复盘信息 ScriptReviewPO
     * 对应接口 POST /script/review/add，调用 scriptService.addReview
     * @param scriptId 已生成的剧本主键
     * @param reviewJson AI返回的reviewInfo完整json对象
     */
    private void saveReview(Long scriptId, JSONObject reviewJson, Map<String, Long> roleIdMap) {
        if (reviewJson == null || reviewJson.isEmpty()) {
            log.warn("复盘信息reviewInfo为空，跳过保存，scriptId={}", scriptId);
            return;
        }
        ScriptReviewPO reviewPO = new ScriptReviewPO();
        reviewPO.setScriptId(scriptId);

        // 用凶手角色名查真实角色ID，回填 murdererRoleId
        String murdererName = reviewJson.getString("roleName");
        Long murdererRoleId = (murdererName != null) ? roleIdMap.get(murdererName) : null;
        if (murdererRoleId == null) {
            log.warn("【复盘信息】凶手角色名[{}]匹配不到真实roleId，murdererRoleId置0", murdererName);
            murdererRoleId = 0L;
        }
        reviewPO.setMurdererRoleId(murdererRoleId);

        reviewPO.setFullReview(reviewJson.getString("fullReview") == null ? "" : reviewJson.getString("fullReview"));
        reviewPO.setCorrectEnding(reviewJson.getString("correctEnding") == null ? "" : reviewJson.getString("correctEnding"));
        reviewPO.setWrongEnding(reviewJson.getString("wrongEnding") == null ? "" : reviewJson.getString("wrongEnding"));
        reviewPO.setTrickExplanation(reviewJson.getString("trickExplanation") == null ? "" : reviewJson.getString("trickExplanation"));
        reviewPO.setTimeline(reviewJson.getString("timeline") == null ? "" : reviewJson.getString("timeline"));
        reviewPO.setMotivation(reviewJson.getString("motivation") == null ? "" : reviewJson.getString("motivation"));

        ScriptReviewPO savedReview = scriptService.addReview(reviewPO);
        log.info("【复盘信息】保存成功，scriptId={}, 凶手={}, murdererRoleId={}", scriptId, murdererName, murdererRoleId);
    }

    /**
     * 【新增方法】循环保存AI生成的角色答题题目
     * 自动替换AI输出的scriptName/roleName为真实入库scriptId、roleId
     * 调用 controller 对应 service：gameQuestionService.addQuestion(QuestionAddReq req)
     * @param realScriptId 当前已入库剧本主键
     * @param questionJsonArray AI输出questionList数组
     * @param roleNameIdMap 已缓存 roleName -> 真实roleId 映射
     */
    private void saveQuestions(Long realScriptId, JSONArray questionJsonArray, Map<String, Long> roleNameIdMap) {
        if (questionJsonArray == null || questionJsonArray.isEmpty()) {
            log.warn("AI生成题目列表questionList为空，跳过题目保存，scriptId={}", realScriptId);
            return;
        }
        int totalSuccess = 0;
        int totalSkip = 0;
        // 成功状态码 200
        final Integer SUCCESS_CODE = HttpStatus.OK.value();

        for (int i = 0; i < questionJsonArray.size(); i++) {
            JSONObject questionJson = questionJsonArray.getJSONObject(i);
            String aiRoleName = questionJson.getString("roleName");
            // 1. 匹配真实角色ID，匹配失败直接跳过该题
            Long realRoleId = roleNameIdMap.get(aiRoleName);
            if (realRoleId == null) {
                log.warn("【题目保存】无法匹配角色名{}，跳过本条题目", aiRoleName);
                totalSkip++;
                continue;
            }

            // 2. 封装接收DTO QuestionAddReq，替换为真实数据库ID
            QuestionAddReq req = new QuestionAddReq();
            req.setScriptId(realScriptId);
            req.setRoleId(realRoleId);
            req.setQuestionTitle(questionJson.getString("questionTitle"));
            req.setSortNum(questionJson.getInteger("sortNum"));
            req.setAnalysis(questionJson.getString("analysis"));

            // 3. 封装选项列表 QuestionOptionDto
            JSONArray optionJsonArr = questionJson.getJSONArray("optionList");
            if (optionJsonArr == null || optionJsonArr.size() != 4) {
                log.warn("【题目保存】角色{}题目选项数量非4条，跳过", aiRoleName);
                totalSkip++;
                continue;
            }
            java.util.List<QuestionAddReq.QuestionOptionDto> optionDtoList = new java.util.ArrayList<>();
            for (int j = 0; j < optionJsonArr.size(); j++) {
                JSONObject optJson = optionJsonArr.getJSONObject(j);
                QuestionAddReq.QuestionOptionDto optDto = new QuestionAddReq.QuestionOptionDto();
                optDto.setOptionCode(optJson.getString("optionCode"));
                optDto.setOptionContent(optJson.getString("optionContent"));
                optDto.setIsCorrect(optJson.getInteger("isCorrect"));
                optDto.setScore(optJson.getInteger("score"));
                optionDtoList.add(optDto);
            }
            req.setOptionList(optionDtoList);

            // 4. 调用GameQuestionService新增题目（适配自定义R HashMap结构）
            try {
                R addResult = gameQuestionService.addQuestion(req);
                // 从Map中取出code值
                Object codeObj = addResult.get(R.ResponseStatus.CODE.value());
                Integer code = codeObj instanceof Integer ? (Integer) codeObj : -1;
                // 取出msg
                String msg = (String) addResult.get(R.ResponseStatus.MSG.value());

                if (SUCCESS_CODE.equals(code)) {
                    totalSuccess++;
                    log.info("【题目保存成功】角色{}，排序号{}", aiRoleName, req.getSortNum());
                } else {
                    totalSkip++;
                    log.warn("【题目保存失败】角色{}，返回异常：{}", aiRoleName, msg);
                }
            } catch (Exception e) {
                totalSkip++;
                log.error("【题目保存抛出异常】角色{}，题干：{}", aiRoleName, req.getQuestionTitle(), e);
            }
        }
        log.info("【角色答题题目】批量保存完成，总条数{}，成功{}条，跳过{}条",
                questionJsonArray.size(), totalSuccess, totalSkip);
    }
    // ==================== 工具方法 ====================
    /**
     * 从AI返回内容中提取纯净JSON
     */
    /**
     * 增强版提取纯净JSON，兼容截断、注释、多余文本、残缺闭合
     */
    private String extractPureJson(String content) {
        if (content == null || content.isBlank()) return "";
        // 1. 移除markdown代码块标记
        String clean = content.replaceAll("```(json)?\\s*", "")
                .replaceAll("```\\s*", "")
                // 移除单行注释 # //
                .replaceAll("(?m)^\\s*#.*$", "")
                .replaceAll("(?m)\\s*//.*$", "")
                .trim();

        // 2. 精准匹配最外层完整大括号，容错残缺结尾
        int firstBrace = clean.indexOf('{');
        if (firstBrace == -1) return "";
        int braceCount = 0;
        int endIdx = -1;
        for (int i = firstBrace; i < clean.length(); i++) {
            char c = clean.charAt(i);
            if (c == '{') braceCount++;
            if (c == '}') braceCount--;
            if (braceCount == 0) {
                endIdx = i;
                break;
            }
        }
        // 找不到闭合 } 代表AI输出截断，直接截取到最后一个}
        if (endIdx == -1) {
            endIdx = clean.lastIndexOf('}');
            if (endIdx <= firstBrace) return "";
        }
        String jsonRaw = clean.substring(firstBrace, endIdx + 1);
        // 3. 修复JSON语法坑：末尾多余逗号
        jsonRaw = jsonRaw.replaceAll(",\\s*([}\\]])", "$1");
        return jsonRaw;
    }
}