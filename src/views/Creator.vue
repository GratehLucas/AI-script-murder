<template>
  <div class="creator-page">
    <NavBar />

    <main class="main-content">
      <!-- 页面标题 -->
      <div class="page-header">
        <div class="header-left">
          <h1>创作者工作台</h1>
          <p>创作、管理你的剧本</p>
        </div>
        <div class="header-stats">
          <div class="stat-item">
            <span class="stat-number">{{ myScriptsCount }}</span>
            <span class="stat-label">已发布</span>
          </div>
          <div class="stat-item">
            <span class="stat-number">{{ pendingCount }}</span>
            <span class="stat-label">审核中</span>
          </div>
          <div class="stat-item">
            <span class="stat-number">{{ totalPlays }}</span>
            <span class="stat-label">总阅读</span>
          </div>
        </div>
      </div>

      <!-- Tab 切换 -->
      <div class="tab-bar">
        <el-tabs v-model="activeTab" class="custom-tabs">
          <el-tab-pane name="upload">
            <template #label>
              <span class="tab-label" :class="{ active: activeTab === 'upload' }">
                <el-icon>
                  <Edit />
                </el-icon>
                上传剧本
              </span>
            </template>
          </el-tab-pane>
          <el-tab-pane name="ai">
            <template #label>
              <span class="tab-label" :class="{ active: activeTab === 'ai' }">
                <el-icon>
                  <MagicStick />
                </el-icon>
                AI 创作
              </span>
            </template>
          </el-tab-pane>
          <el-tab-pane name="my">
            <template #label>
              <span class="tab-label" :class="{ active: activeTab === 'my' }">
                <el-icon>
                  <Document />
                </el-icon>
                我的剧本
              </span>
            </template>
          </el-tab-pane>
        </el-tabs>
      </div>

      <!-- ============================================================ -->
      <!-- Tab 1: 上传剧本 -->
      <!-- ============================================================ -->
      <div v-show="activeTab === 'upload'" class="tab-content">
        <div class="upload-card">
          <div class="upload-header">
            <div>
              <h2>上传剧本</h2>
              <span class="sub-hint">填写剧本信息，提交后等待审核</span>
            </div>
            <div class="header-actions">
              <el-button size="default" plain @click="handleSaveDraft">
                <el-icon>
                  <Document />
                </el-icon>
                保存草稿
              </el-button>
            </div>
          </div>

          <!-- ========================================================== -->
          <!-- 原有表单：一行不改 -->
          <!-- ========================================================== -->
          <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="upload-form">
            <el-row :gutter="24">
              <el-col :span="16">
                <el-form-item label="剧本名称" prop="scriptName" required>
                  <el-input v-model="form.scriptName" placeholder="给你的剧本起一个响亮的名字" maxlength="100" clearable
                    size="large" />
                  <span class="field-hint">好的名字能让玩家第一眼就记住</span>
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="定价">
                  <el-input-number v-model="form.price" :min="0" :max="999" :step="5" size="large"
                    style="width: 100%" />
                  <span class="field-hint">积分，0 表示免费</span>
                </el-form-item>
              </el-col>
            </el-row>

            <el-form-item label="封面图片">
              <div class="upload-cover">
                <el-upload class="cover-uploader" :show-file-list="false" :before-upload="beforeCoverUpload"
                  :http-request="uploadCover">
                  <img v-if="form.coverImage" :src="form.coverImage" class="cover-preview" />
                  <div v-else class="cover-placeholder">
                    <el-icon>
                      <Plus />
                    </el-icon>
                    <span>点击上传封面</span>
                    <span class="hint">支持 JPG/PNG，建议 16:9</span>
                  </div>
                </el-upload>
              </div>
            </el-form-item>

            <el-row :gutter="24">
              <el-col :span="8">
                <el-form-item label="剧本类型" prop="scriptType" required>
                  <el-select v-model="form.scriptType" placeholder="选择类型" style="width: 100%" multiple
                    size="large">
                    <el-option label="悬疑" value="悬疑" />
                    <el-option label="恐怖" value="恐怖" />
                    <el-option label="情感" value="情感" />
                    <el-option label="欢乐" value="欢乐" />
                    <el-option label="硬核" value="硬核" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="难度">
                  <el-rate v-model="form.difficulty" :max="3" :colors="['#909399', '#e6a23c', '#f56c6c']"
                    :texts="['简单', '中等', '困难']" show-text size="large" />
                </el-form-item>
              </el-col>
            </el-row>

            <el-row :gutter="24">
              <el-col :span="6">
                <el-form-item label="男性角色数">
                  <el-input-number v-model="form.maleCount" :min="0" :max="12" size="large" style="width: 100%" />
                </el-form-item>
              </el-col>
              <el-col :span="6">
                <el-form-item label="女性角色数">
                  <el-input-number v-model="form.femaleCount" :min="0" :max="12" size="large" style="width: 100%" />
                </el-form-item>
              </el-col>
              <el-col :span="6">
                <el-form-item label="总人数" prop="playerCount" required>
                  <el-input-number v-model="form.playerCount" :min="2" :max="12" size="large" disabled style="width: 100%" />
                </el-form-item>
              </el-col>
              <el-col :span="6">
                <el-form-item label="预计时长">
                  <el-input-number v-model="form.duration" :min="0" :max="480" :step="0.5" size="large"
                    style="width: 100%" />
                  <span class="field-hint">单位：小时</span>
                </el-form-item>
              </el-col>
            </el-row>

            <div class="auto-gen-roles-bar">
              <el-button type="primary" plain @click="autoGenerateRoles">
                <el-icon><MagicStick /></el-icon>
                根据男女人数自动生成角色模板
              </el-button>
              <span class="field-hint">点击后将在下方自动生成 {{ form.maleCount }} 男 {{ form.femaleCount }} 女共 {{ form.maleCount + form.femaleCount }} 个角色</span>
            </div>

            <el-form-item label="剧本简介" prop="description">
              <div class="input-with-ai">
                <el-input v-model="form.description" type="textarea" placeholder="用一段话吸引玩家，告诉他们这个剧本的独特之处" :rows="4"
                  maxlength="500" show-word-limit size="large" />
                <AiExpandButton v-model="form.description" label="剧本简介" />
              </div>
              <span class="field-hint">好的简介能大幅提升点击率</span>
            </el-form-item>

            <el-form-item label="背景故事" prop="backgroundStory">
              <div class="input-with-ai">
                <el-input v-model="form.backgroundStory" type="textarea" placeholder="构建一个引人入胜的世界观，让玩家沉浸其中" :rows="6"
                  maxlength="1000" show-word-limit size="large" />
                <AiExpandButton v-model="form.backgroundStory" label="背景故事" />
              </div>
              <span class="field-hint">背景故事是剧本的灵魂</span>
            </el-form-item>

            <!-- ========================================================== -->
            <!-- 新增：完整剧本内容（原表单后面追加） -->
            <!-- ========================================================== -->

            <!-- 分幕设计 -->
            <div class="script-extend-section">
              <div class="extend-section-title" :class="{ collapsible: true, collapsed: sectionCollapsed.acts }" @click="toggleSection('acts')">
                <span class="collapse-arrow">▶</span>
                <span class="section-icon">📖</span>
                <span>分幕设计</span>
                <span class="section-count" v-if="form.acts.length > 0">{{ form.acts.length }}幕</span>
                <el-button size="small" type="primary" plain @click.stop="addAct">
                  <el-icon>
                    <Plus />
                  </el-icon>
                  添加分幕
                </el-button>
              </div>
              <div v-if="!sectionCollapsed.acts" class="section-collapse-wrap">
                <div class="extend-section-hint">每一幕对应游戏中的一个阶段</div>

              <div v-for="(act, index) in form.acts" :key="index" class="extend-act-item">
                <div class="extend-act-header">
                  <span class="extend-act-number">第 {{ index + 1 }} 幕</span>
                  <el-button size="small" type="danger" plain @click="removeAct(index)">
                    <el-icon>
                      <Delete />
                    </el-icon>
                  </el-button>
                </div>
                <el-row :gutter="24">
                  <el-col :span="12">
                    <el-form-item label="幕名称">
                      <el-input v-model="act.actName" placeholder="如：醉香楼之夜" size="large" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="对应游戏阶段">
                      <el-select v-model="act.unlockStage" placeholder="选择阶段" size="large" style="width: 100%">
                        <el-option label="阅读剧本" value="reading" />
                        <el-option label="公聊讨论" value="discussion" />
                        <el-option label="搜证阶段" value="searching" />
                        <el-option label="投票阶段" value="voting" />
                        <el-option label="复盘阶段" value="result" />
                      </el-select>
                    </el-form-item>
                  </el-col>
                </el-row>
                <el-form-item label="推荐时长（小时）">
                  <el-input-number v-model="act.durationMinutes" :min="1" :max="60" size="large" style="width: 150px" />
                </el-form-item>
                
                <!-- BGM 上传 -->
                <el-form-item label="幕背景音乐">
                  <div style="display:flex;gap:10px;align-items:center;flex-wrap:wrap">
                    <input type="file" accept="audio/*" @change="(e: any) => act.bgmFile = e.target.files?.[0] || null" style="color:#aaa;font-size:13px" />
                    <el-input v-model="act.bgmName" placeholder="BGM名称" size="large" style="width:160px" />
                    <span v-if="act.bgmFile" style="color:#67c23a;font-size:12px">{{ act.bgmFile.name }}</span>
                  </div>
                </el-form-item>
              </div>

                <div v-if="form.acts.length === 0" class="extend-empty-tip">
                  暂无分幕，点击「添加分幕」开始设计
                </div>
              </div>
            </div>

            <!-- 角色设计 -->
            <div class="script-extend-section">
              <div class="extend-section-title" :class="{ collapsible: true, collapsed: sectionCollapsed.roles }" @click="toggleSection('roles')">
                <span class="collapse-arrow">▶</span>
                <span class="section-icon">🎭</span>
                <span>角色设计</span>
                <span class="section-count" v-if="form.roles.length > 0">{{ form.roles.length }}人</span>
                <el-button size="small" type="primary" plain @click.stop="addRole">
                  <el-icon>
                    <Plus />
                  </el-icon>
                  添加角色
                </el-button>
              </div>
              <div v-if="!sectionCollapsed.roles" class="section-collapse-wrap">
                <div class="extend-section-hint">每个角色都需要完整的剧本和秘密信息</div>

                <div v-for="(role, index) in form.roles" :key="index" class="extend-role-item">
                  <div class="extend-role-header">
                    <span class="extend-role-number">角色 {{ index + 1 }}</span>
                    <el-button size="small" type="danger" plain @click="removeRole(index)">
                      <el-icon>
                        <Delete />
                      </el-icon>
                    </el-button>
                  </div>

                  <el-row :gutter="24">
                    <el-col :span="8">
                      <el-form-item label="角色名称" required>
                        <el-input v-model="role.roleName" placeholder="如：小兰" size="large" />
                      </el-form-item>
                    </el-col>
                    <el-col :span="8">
                      <el-form-item label="性别">
                        <el-select v-model="role.gender" placeholder="选择性别" size="large" style="width: 100%">
                          <el-option label="男" value="男" />
                          <el-option label="女" value="女" />
                          <el-option label="未知" value="未知" />
                        </el-select>
                      </el-form-item>
                    </el-col>
                    <el-col :span="8">
                      <el-form-item label="年龄">
                        <el-input-number v-model="role.age" :min="0" :max="120" size="large" style="width: 100%" />
                      </el-form-item>
                    </el-col>
                  </el-row>
                  <el-form-item label="角色故事（公开剧本）" required>
                    <div class="input-with-ai">
                      <el-input v-model="role.characterStory" type="textarea" :rows="3" placeholder="这是玩家在阅读阶段看到的角色背景和故事"
                        maxlength="2000" show-word-limit size="large" />
                      <AiExpandButton v-model="role.characterStory" label="角色故事" />
                    </div>
                  </el-form-item>

                  <el-form-item label="秘密信息（仅本人可见）" required>
                    <div class="input-with-ai">
                      <el-input v-model="role.secretInfo" type="textarea" :rows="2"
                        placeholder="角色的隐藏秘密、真实身份、作案动机等，只有扮演该角色的玩家能看到" maxlength="1000" show-word-limit size="large" />
                      <AiExpandButton v-model="role.secretInfo" label="秘密信息" />
                    </div>
                  </el-form-item>
                  <div class="extend-role-stage-content">
                    <div class="extend-sub-title">
                      <span>📖 角色分幕剧本</span>
                      <span class="extend-sub-hint">每个阶段该角色看到的剧情</span>
                    </div>
                    <div v-for="(stage, stageIdx) in role.stages" :key="stageIdx" class="extend-stage-content-item">
                      <div class="extend-stage-content-header">
                        <span class="extend-stage-content-label">第 {{ stageIdx + 1 }} 幕（{{ getStageName(stage.unlockStage)
                          ||
                          '未选择阶段' }}）</span>
                        <el-button size="small" type="danger" plain @click="removeRoleStage(index, stageIdx)">
                          <el-icon>
                            <Delete />
                          </el-icon>
                        </el-button>
                      </div>
                      <el-row :gutter="24">
                        <el-col :span="12">
                          <el-form-item label="主内容">
                            <div class="input-with-ai">
                              <el-input v-model="stage.mainContent" type="textarea" :rows="2" placeholder="这一幕的主要剧情内容"
                                size="large" />
                              <AiExpandButton v-model="stage.mainContent" label="分幕内容"/>
                            </div>
                          </el-form-item>
                        </el-col>
                        <el-col :span="12">
                          <el-form-item label="提示内容（可选）">
                            <div class="input-with-ai">
                              <el-input v-model="stage.hintContent" type="textarea" :rows="2"
                                placeholder="DM 可在卡关时使用的扶车提示" size="large" />
                              <AiExpandButton v-model="stage.hintContent" label="提示内容" />
                            </div>
                          </el-form-item>
                        </el-col>
                      </el-row>
                      <el-form-item label="对应阶段">
                        <el-select v-model="stage.unlockStage" placeholder="选择阶段" size="large" style="width: 100%">
                          <el-option label="阅读剧本" value="reading" />
                          <el-option label="公聊讨论" value="discussion" />
                          <el-option label="搜证阶段" value="searching" />
                          <el-option label="投票阶段" value="voting" />
                          <el-option label="复盘阶段" value="result" />
                        </el-select>
                      </el-form-item>
                    </div>
                    <el-button size="small" plain @click="addRoleStage(index)">
                      <el-icon>
                        <Plus />
                      </el-icon>
                      为此角色添加分幕
                    </el-button>
                  </div>
                </div>

                <div v-if="form.roles.length === 0" class="extend-empty-tip">
                  暂无角色，点击「添加角色」开始设计
                </div>
              </div>
            </div>

            <!-- 线索设计 -->
            <div class="script-extend-section">
              <div class="extend-section-title" :class="{ collapsible: true, collapsed: sectionCollapsed.clues }" @click="toggleSection('clues')">
                <span class="collapse-arrow">▶</span>
                <span class="section-icon">🔍</span>
                <span>线索设计</span>
                <span class="section-count" v-if="form.clues.length > 0">{{ form.clues.length }}条</span>
                <el-button size="small" type="primary" plain @click.stop="addClue">
                  <el-icon>
                    <Plus />
                  </el-icon>
                  添加线索
                </el-button>
              </div>
              <div v-if="!sectionCollapsed.clues" class="section-collapse-wrap">
                <div class="extend-section-hint">线索会在搜证阶段被玩家发现</div>

                <div v-for="(clue, index) in form.clues" :key="index" class="extend-clue-item">
                  <div class="extend-clue-header">
                    <span class="extend-clue-number">线索 {{ index + 1 }}</span>
                    <el-button size="small" type="danger" plain @click="removeClue(index)">
                      <el-icon>
                        <Delete />
                      </el-icon>
                    </el-button>
                  </div>

                  <el-row :gutter="24">
                    <el-col :span="12">
                      <el-form-item label="线索名称" required>
                        <el-input v-model="clue.clueName" placeholder="如：染血的匕首" size="large" />
                      </el-form-item>
                    </el-col>
                    <el-col :span="12">
                      <el-form-item label="所属角色（可选）">
                        <el-select v-model="clue.roleId" placeholder="选择角色（留空为公共线索）" size="large" style="width: 100%"
                          clearable>
                          <el-option v-for="(role, idx) in form.roles" :key="idx" :label="role.roleName || `角色${idx + 1}`"
                            :value="idx" />
                        </el-select>
                      </el-form-item>
                    </el-col>
                  </el-row>

                  <el-form-item label="线索描述" required>
                    <div class="input-with-ai">
                      <el-input v-model="clue.clueDescription" type="textarea" :rows="2" placeholder="详细描述线索内容"
                        maxlength="500" show-word-limit size="large" />
                      <AiExpandButton v-model="clue.clueDescription" label="线索描述"/>
                    </div>
                  </el-form-item>

                  <el-row :gutter="24">
                    <el-col :span="8">
                      <el-form-item label="所属幕数">
                        <el-input-number v-model="clue.scence" :min="1" :max="10" size="large" style="width: 100%" />
                        <span class="field-hint">线索在第几幕出现</span>
                      </el-form-item>
                    </el-col>
                    <el-col :span="8">
                      <el-form-item label="是否公开">
                        <el-switch v-model="clue.isPublic" active-text="公开" inactive-text="私有" />
                        <span class="field-hint">公开线索所有人可见，私有仅获得者可见</span>
                      </el-form-item>
                    </el-col>
                    <el-col :span="8">
                      <el-form-item label="重要等级">
                        <el-select v-model="clue.importanceLevel" size="large" style="width: 100%">
                          <el-option label="普通" :value="1" />
                          <el-option label="重要" :value="2" />
                          <el-option label="关键" :value="3" />
                        </el-select>
                      </el-form-item>
                    </el-col>
                  </el-row>
                </div>

                <div v-if="form.clues.length === 0" class="extend-empty-tip">
                  暂无线索，点击「添加线索」开始设计
                </div>
              </div>
            </div>

            <!-- 每个角色的相关问题 -->
            <div class="script-extend-section">
              <div class="extend-section-title">
                <span>❓ 每个角色的相关问题</span>
                <span class="extend-section-hint" style="font-size: 13px; color: #555;">为每个角色配置答题，用于游戏中的答题环节</span>
              </div>

              <div v-for="(role, roleIdx) in form.roles" :key="roleIdx" class="extend-role-question-group">
                <div class="extend-role-question-header">
                  <span class="extend-role-question-label">🎭 {{ role.roleName || `角色 ${roleIdx + 1}` }}</span>
                  <el-button size="small" type="primary" plain @click="addQuestion(roleIdx)">
                    <el-icon><Plus /></el-icon>添加问题
                  </el-button>
                </div>

                <div v-if="getRoleQuestions(roleIdx).length === 0" class="extend-empty-tip" style="padding: 8px 0;">
                  暂未配置问题
                </div>

                <div v-for="(q, qIdx) in getRoleQuestions(roleIdx)" :key="qIdx" class="extend-question-item">
                  <div class="extend-question-header">
                    <span class="extend-question-number">问题 {{ qIdx + 1 }}</span>
                    <el-button size="small" type="danger" plain @click="removeQuestion(roleIdx, qIdx)">
                      <el-icon><Delete /></el-icon>
                    </el-button>
                  </div>

                  <el-row :gutter="24">
                    <el-col :span="18">
                      <el-form-item label="问题标题" required>
                        <el-input v-model="q.questionTitle" placeholder="输入问题内容" size="large" />
                      </el-form-item>
                    </el-col>
                    <el-col :span="6">
                      <el-form-item label="排序号">
                        <el-input-number v-model="q.sortNum" :min="1" :max="100" size="large" style="width: 100%" />
                      </el-form-item>
                    </el-col>
                  </el-row>

                  <!-- 选项列表 -->
                  <div class="extend-sub-title" style="margin-bottom: 8px;">
                    <span>选项</span>
                    <el-button size="small" plain @click="addOption(q)">
                      <el-icon><Plus /></el-icon>添加选项
                    </el-button>
                  </div>

                  <div v-for="(opt, optIdx) in q.optionList" :key="optIdx" class="extend-option-item">
                    <el-row :gutter="12" align="middle">
                      <el-col :span="2">
                        <span class="option-code-label">{{ opt.optionCode }}</span>
                      </el-col>
                      <el-col :span="9">
                        <el-input v-model="opt.optionContent" placeholder="选项内容" size="large" />
                      </el-col>
                      <el-col :span="4" style="text-align: center;">
                        <el-checkbox v-model="opt.isCorrect" :true-value="1" :false-value="0" size="large">
                          正确
                        </el-checkbox>
                      </el-col>
                      <el-col :span="5">
                        <el-input-number v-model="opt.score" :min="0" :max="100" size="large" style="width: 100%;" />
                      </el-col>
                      <el-col :span="2" style="text-align: right;">
                        <el-button size="small" type="danger" plain @click="removeOption(roleIdx, qIdx, optIdx)">
                          <el-icon><Delete /></el-icon>
                        </el-button>
                      </el-col>
                    </el-row>
                  </div>

                  <div v-if="q.optionList.length === 0" class="extend-empty-tip" style="padding: 6px 0; font-size: 13px;">
                    暂无选项，点击「添加选项」
                  </div>

                  <el-form-item label="解析">
                    <div class="input-with-ai">
                      <el-input v-model="q.analysis" type="textarea" :rows="2" placeholder="正确答案解析说明" size="large" />
                      <AiExpandButton v-model="q.analysis" label="题目解析" />
                    </div>
                  </el-form-item>
                </div>
              </div>

              <div v-if="form.roles.length === 0" class="extend-empty-tip">
                请先在角色设计中添加角色，再为每个角色配置问题
              </div>
            </div>

            <!-- 复盘内容 -->
            <div class="script-extend-section">
              <div class="extend-section-title">
                <span>📋 复盘内容</span>
              </div>
              <div class="extend-section-hint">游戏结束后展示给所有玩家的真相</div>

              <el-form-item label="凶手角色" required>
                <el-select v-model="form.murdererRoleId" placeholder="选择凶手角色，无凶手剧本请选「无凶手」" size="large" style="width: 100%">
                  <!-- 数字0，加冒号 -->
                  <el-option label="无凶手" :value="0" />
                  <el-option 
                    v-for="(role, idx) in form.roles" 
                    :key="idx" 
                    :label="role.roleName || `角色${idx + 1}`"
                    :value="idx + 1" 
                  />
                </el-select>
              </el-form-item>

              <el-form-item label="完整复盘">
                <div class="input-with-ai">
                  <el-input v-model="form.fullReview" type="textarea" :rows="4" placeholder="完整的故事真相，DM 在复盘时念给所有玩家"
                    maxlength="5000" show-word-limit size="large" />
                  <AiExpandButton v-model="form.fullReview" label="完整复盘"/>
                </div>
              </el-form-item>

              <el-row :gutter="24">
                <el-col :span="12">
                  <el-form-item label="正确结局">
                    <div class="input-with-ai">
                      <el-input v-model="form.correctEnding" type="textarea" :rows="3" placeholder="玩家投票选出真凶时触发的结局"
                        maxlength="1000" show-word-limit size="large" />
                      <AiExpandButton v-model="form.correctEnding" label="正确结局"/>
                    </div>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="错误结局">
                    <div class="input-with-ai">
                      <el-input v-model="form.wrongEnding" type="textarea" :rows="3" placeholder="玩家投错人时触发的结局"
                        maxlength="1000" show-word-limit size="large" />
                      <AiExpandButton v-model="form.wrongEnding" label="错误结局"/>
                    </div>
                  </el-form-item>
                </el-col>
              </el-row>

              <el-form-item label="手法解释">
                <div class="input-with-ai">
                  <el-input v-model="form.trickExplanation" type="textarea" :rows="3" placeholder="核心诡计解析，密室手法、作案诡计等"
                    maxlength="2000" show-word-limit size="large" />
                  <AiExpandButton v-model="form.trickExplanation" label="手法解释"/>
                </div>
              </el-form-item>

              <el-row :gutter="24">
                <el-col :span="12">
                  <el-form-item label="时间线">
                    <div class="input-with-ai">
                      <el-input v-model="form.timeline" type="textarea" :rows="3" placeholder="梳理所有人行动顺序"
                        maxlength="1000" show-word-limit size="large" />
                      <AiExpandButton v-model="form.timeline" label="时间线"/>
                    </div>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="作案动机">
                    <div class="input-with-ai">
                      <el-input v-model="form.motivation" type="textarea" :rows="3" placeholder="人物恩怨与行凶缘由"
                        maxlength="1000" show-word-limit size="large" />
                      <AiExpandButton v-model="form.motivation" label="作案动机"/>
                    </div>
                  </el-form-item>
                </el-col>
              </el-row>
            </div>

            <!-- 原有提交按钮 -->
            <div class="form-actions">
              <el-button size="large" plain @click="handleSaveDraft">
                保存草稿
              </el-button>
              <el-button type="primary" size="large" :loading="submitting" @click="handleSubmit">
                <el-icon>
                  <Edit />
                </el-icon>
               {{ isEditMode ? '保存修改' : '提交审核' }}
              </el-button>
            </div>

          </el-form>
        </div>
      </div>

      <!-- ============================================================ -->
      <!-- Tab 2: AI 创作（跳转到独立页面） -->
      <!-- ============================================================ -->
      <div v-show="activeTab === 'ai'" class="tab-content">
        <div class="ai-redirect-card">
          <div class="redirect-icon">
            <el-icon size="32"><MagicStick /></el-icon>
          </div>
          <h2>AI 剧本生成</h2>
          <p class="redirect-desc">使用 AI 快速生成完整剧本，填写创意灵感即可自动生成</p>
          <router-link to="/ai-create">
            <el-button type="primary" size="large" class="btn-go-ai">
              <el-icon><MagicStick /></el-icon>
              前往 AI 创作
            </el-button>
          </router-link>
        </div>
      </div>

      <div v-show="activeTab === 'my'" class="tab-content">
        <MyScripts
          ref="myScriptsRef"
          @go-upload="activeTab = 'upload'"
          @edit="handleEditScript"
        />
      </div>
    </main>           
    <BottomNav />     
    <!-- 右下角悬浮按钮 -->
    <div class="float-buttons">
      <el-tooltip content="一键到底" placement="left">
        <el-button class="float-btn" circle @click="scrollToBottom">
          <el-icon><ArrowDown /></el-icon>
        </el-button>
      </el-tooltip>
    </div>
  </div>              
</template>

<script setup lang="ts">
import MyScripts from '@/views/MyScripts.vue'
import { ref, reactive,watch, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Plus,
  Edit,
  MagicStick,
  Document,
  Delete,
  ArrowDown
} from '@element-plus/icons-vue'
import type { Script } from '@/api/script' 
import NavBar from '@/components/NavBar.vue'
import BottomNav from '@/components/BottomNav.vue'
import {
  addScript,
  uploadScriptCover,
  addScriptStage,
  addScriptRole,
  fullUpdateScript,
  getScriptFullDetail,
  addRoleStageContent,
  addReview as apiAddReview
} from '@/api/script'
// ✅ 改名：线索新增接口用 apiAddClue，避免和下面表单操作的 addClue 冲突
import { gameQuestionApi } from '@/api/questions'
import AiExpandButton from '@/components/AiExpandButton.vue'
import { useRoute } from 'vue-router'
import { addClue as apiAddClue, getScriptDetail } from '@/api/script'
import { uploadBgm, deleteBgm, getScriptBgmList, updateBgmStage } from '@/api/bgm'
// ============================================================
// 类型定义
// ============================================================
interface RoleStage {
  mainContent: string
  hintContent: string
  unlockStage: string
}

interface Role {
  roleName: string
  gender: string
  age: number
  characterStory: string
  secretInfo: string
  stages: RoleStage[]
}

interface Act {
  actName: string
  actDescription: string
  durationMinutes: number
  unlockStage: string
  stageId?: number
  bgmUrl?: string
  bgmName?: string
  bgmFile?: File
}

interface Clue {
  clueName: string
  clueDescription: string
  roleId: number | null
  scence: number
  isPublic: boolean
  importanceLevel: number
}

interface QuestionOption {
  optionCode: string
  optionContent: string
  isCorrect: 0 | 1
  score: number
}

interface Question {
  roleId: number
  questionTitle: string
  sortNum: number
  analysis: string
  optionList: QuestionOption[]
}

const route = useRoute()

// ============================================================
// 状态
// ============================================================
const activeTab = ref('upload')
const submitting = ref(false)
const formRef = ref()
const pendingCoverFile = ref<File | null>(null)
const myScriptsCount = ref(0)
const pendingCount = ref(0)
const totalPlays = ref(0)

// ============================================================
// 原有表单数据 + 新增字段
// ============================================================
const form = reactive({
  // 原有字段
  scriptId: undefined as number | undefined,
  scriptName: '',
  coverImage: '',
  scriptType: [] as string[],
  difficulty: 2,
  playerCount: 6,
  maleCount: 3,
  femaleCount: 3,
  duration: 2,
  description: '',
  backgroundStory: '',
  price: 0,
  author: '',
  isAiGenerated: 0,
  status: 0,
  playCount: 0,
  rating: 0,

  // 新增字段
  acts: [] as Act[],
  roles: [] as Role[],
  clues: [] as Clue[],
  questions: [] as Question[],
  murdererRoleId: null as number | null,
  fullReview: '',
  correctEnding: '',
  wrongEnding: '',
  trickExplanation: '',
  timeline: '',
  motivation: ''
})

// 折叠状态：分幕、角色、线索
const sectionCollapsed = reactive({
  acts: false,
  roles: false,
  clues: false
})

// 是否处于编辑模式
const isEditMode = ref(false)

// 填充编辑数据（点击编辑时调用）
const fillEditData = async (script: Script) => {
  isEditMode.value = true
  activeTab.value = 'upload'
  
  try {
    const res: any = await getScriptFullDetail(script.scriptId)
    if (res.code === 200) {
      const d = res.data
      
      // ========================================================
      // 1. 基本信息（scriptInfo 就是 ScriptPO）
      // ========================================================
      form.scriptId = script.scriptId
      form.scriptName = d.scriptInfo.scriptName
      form.coverImage = d.scriptInfo.coverImage || ''
      form.scriptType = d.scriptInfo.scriptType ? d.scriptInfo.scriptType.split(',') : []
      form.difficulty = d.scriptInfo.difficulty
      form.playerCount = d.scriptInfo.playerCount
      form.maleCount = d.scriptInfo.maleCount
      form.femaleCount = d.scriptInfo.femaleCount
      form.duration = d.scriptInfo.duration
      form.description = d.scriptInfo.description
      form.backgroundStory = d.scriptInfo.backgroundStory
      form.price = Number(d.scriptInfo.price) || 0
      form.author = d.scriptInfo.author
      form.isAiGenerated = d.scriptInfo.isAiGenerated
      form.status = d.scriptInfo.status
      form.playCount = d.scriptInfo.playCount
      form.rating = d.scriptInfo.rating
      
      // ========================================================
      // 2. 分幕（后端叫 stages，前端叫 acts）
      // ========================================================
      form.acts = (d.stages || []).map((stage: any) => ({
        actName: stage.stageName,
        actDescription: stage.stageDescription || '',
        durationMinutes: stage.durationMinutes || 10,
        unlockStage: stage.unlockStage || '',
        stageId: stage.stageId
      }))
      
      // 加载已有 BGM，按 stageId 挂到对应分幕上
      loadBgmListForEdit(script.scriptId)
      
      // ========================================================
      // 3. 角色（后端嵌套了 roleInfo + stageContents）
      // ========================================================
      // 先建立「真实 roleId → 数组索引」的映射
      const roleIdToIndex: Record<number, number> = {}
      
      form.roles = (d.roles || []).map((roleVO: any, index: number) => {
        const role = roleVO.roleInfo
        // 记录映射关系，后面线索、提示、复盘要用
        roleIdToIndex[role.roleId] = index
        
        return {
          roleName: role.roleName,
          gender: role.gender,
          age: role.age || 0,
          characterStory: role.characterStory || '',
          secretInfo: role.secretInfo || '',
          // 后端叫 stageContents，前端叫 stages
          stages: (roleVO.stageContents || []).map((sc: any) => ({
            mainContent: sc.mainContent || '',
            hintContent: sc.hintContent || '',
            unlockStage: sc.unlockStage || ''
          }))
        }
      })
      
      // ========================================================
      // 4. 线索（roleId 要从真实 ID 转成数组索引）
      // ========================================================
      form.clues = (d.clues || []).map((clue: any) => ({
        clueName: clue.clueName,
        clueDescription: clue.clueDescription || clue.clueContent || '',
        // ⚠️ roleId 从真实 ID 转成数组索引
        roleId: clue.roleId != null ? roleIdToIndex[clue.roleId] ?? null : null,
        scence: clue.scence || clue.scene || 1,
        // ⚠️ isPublic 后端可能是 0/1 数字，转成 boolean
        isPublic: clue.isPublic === 1 || clue.isPublic === true,
        importanceLevel: clue.importanceLevel || 1
      }))
      
// ========================================================
      // 5. 每个角色的相关问题（roleId 要从真实 ID 转成数组索引）
      // ========================================================
      form.questions = []
      if (d.questions && Array.isArray(d.questions)) {
        for (const q of d.questions) {
          form.questions.push({
            roleId: q.roleId != null ? roleIdToIndex[q.roleId] ?? -1 : -1,
            questionTitle: q.questionTitle || '',
            sortNum: q.sortNum || 1,
            analysis: q.analysis || '',
            optionList: (q.options || []).map((opt: any) => ({
              optionCode: opt.optionCode,
              optionContent: opt.optionContent,
              isCorrect: opt.isCorrect as 0 | 1,
              score: opt.score
            }))
          })
        }
      }
      
      // ========================================================
      // 6. 复盘（murdererRoleId 要从真实 ID 转成数组索引）
      // ========================================================
      // ========================================================
// 6. 复盘（murdererRoleId 要从真实 ID 转成数组索引）
// ========================================================
      if (d.review) {
        if (d.review.murdererRoleId === 0) {
          form.murdererRoleId = 0
        } else if (d.review.murdererRoleId != null) {
          const realIndex = roleIdToIndex[d.review.murdererRoleId]
          // 存在对应角色索引，+1匹配下拉value
          form.murdererRoleId = realIndex !== undefined ? realIndex + 1 : null
        } else {
          form.murdererRoleId = null
        }
        form.fullReview = d.review.fullReview || ''
        form.correctEnding = d.review.correctEnding || ''
        form.wrongEnding = d.review.wrongEnding || ''
        form.trickExplanation = d.review.trickExplanation || ''
        form.timeline = d.review.timeline || ''
        form.motivation = d.review.motivation || ''
      } else {
        form.murdererRoleId = null
        form.fullReview = ''
        form.correctEnding = ''
        form.wrongEnding = ''
        form.trickExplanation = ''
        form.timeline = ''
        form.motivation = ''
      }
      
      ElMessage.success('剧本数据加载完成')
    } else {
      ElMessage.error(res.msg || '加载失败')
    }
  } catch (err) {
    console.error('加载剧本详情失败:', err)
    ElMessage.error('加载剧本详情失败')
  }
}
// ============================================================
// 原有校验规则（不动）
// ============================================================
const rules = {
  scriptName: [
    { required: true, message: '请输入剧本名称', trigger: 'blur' },
    { min: 2, max: 100, message: '长度在 2 到 100 个字符', trigger: 'blur' }
  ],
  scriptType: [
    { required: true, message: '请选择剧本类型', trigger: 'change' }
  ],
  playerCount: [
    { required: true, message: '请输入玩家人数', trigger: 'blur' },
    { type: 'number', min: 2, max: 12, message: '玩家人数在 2-12 人之间', trigger: 'blur' }
  ],
  description: [
    { max: 500, message: '简介不能超过500字', trigger: 'blur' }
  ],
  backgroundStory: [
    { max: 1000, message: '背景故事不能超过1000字', trigger: 'blur' }
  ]
}

// 新增 ref
const myScriptsRef = ref()
// ✅ 新增：切换到我的剧本 tab 时自动刷新列表
watch(activeTab, (newTab) => {
  if (newTab === 'my') {
    myScriptsRef.value?.loadScripts()
  }
})

// 男女人数变更时自动计算总人数
watch([() => form.maleCount, () => form.femaleCount], ([male, female]) => {
  form.playerCount = male + female
})

// 编辑剧本（后续扩展）
const handleEditScript = (script: Script) => {
  // console.log('编辑剧本:', script)
   fillEditData(script)
  // 可以跳转到上传 tab 并填充数据
  // activeTab.value = 'upload'
  // fillFormData(script)
}

// 编辑模式加载 BGM 列表（已有 BGM 显示在界面上）
const loadBgmListForEdit = async (scriptId: number) => {
  try {
    const res: any = await getScriptBgmList(scriptId)
    if (res.code === 200 && res.data?.length) {
      res.data.forEach((bgm: any) => {
        const act = form.acts.find(a => a.stageId === bgm.stageId)
        if (act) {
          act.bgmUrl = bgm.bgmUrl
          act.bgmName = bgm.bgmName || '未命名BGM'
        }
      })
    }
  } catch {
    // 静默失败
  }
}

// 提交后上传 BGM（新建模式用 stageIdMap，编辑模式用 act.stageId）
const uploadBgmBatch = async (scriptId: number, stageIdMap?: Map<number, number>) => {
  // 先查已有 BGM，上传新 BGM 前需要删旧的
  let existingBgms: any[] = []
  try {
    const res: any = await getScriptBgmList(scriptId)
    if (res.code === 200 && res.data?.length) existingBgms = res.data
  } catch { /* 静默 */ }

  for (let i = 0; i < form.acts.length; i++) {
    const act = form.acts[i]
    if (!act.bgmFile) continue
    const stageId = stageIdMap ? stageIdMap.get(i) : act.stageId
    if (!stageId) {
      console.warn(`分幕 ${i} 无 stageId，跳过 BGM 上传`)
      continue
    }

    // 如果有旧 BGM，先删掉
    const oldBgm = existingBgms.find((b: any) => b.stageId === stageId)
    if (oldBgm?.bgmId) {
      try {
        await deleteBgm(oldBgm.bgmId)
      } catch (e) {
        console.warn(`删除旧BGM失败:`, e)
      }
    }

    try {
      await uploadBgm(act.bgmFile, scriptId, stageId, act.bgmName || act.actName || `第${i + 1}幕BGM`)
    } catch (bgmErr) {
      console.warn('BGM上传失败:', bgmErr)
    }
  }
}
// ============================================================
// 原有函数（完全保留）
// ============================================================
const beforeCoverUpload = (file: File) => {
  const isImage = file.type.startsWith('image/')
  const isLt5M = file.size / 1024 / 1024 < 5
  if (!isImage) {
    ElMessage.warning('只能上传图片文件')
    return false
  }
  if (!isLt5M) {
    ElMessage.warning('图片大小不能超过 5MB')
    return false
  }
  return true
}

const uploadCover = async (options: any) => {
  const { file, onSuccess, onError } = options
  pendingCoverFile.value = file

  if (form.scriptId) {
    try {
      const res: any = await uploadScriptCover(file, form.scriptId)
      onSuccess(res)
      if (res.code === 200) {
        form.coverImage = res.data || ''
        ElMessage.success('封面上传成功')
      } else {
        ElMessage.error(res.msg || '上传失败')
      }
    } catch (error: any) {
      ElMessage.error(error.message || '上传失败')
      onError(error)
    }
  } else {
    ElMessage.info('封面已暂存，提交剧本时将自动上传')
    onSuccess({ code: 200, msg: '暂存成功' })
  }
}

const handleSaveDraft = () => {
  ElMessage.info('草稿保存功能开发中...')
}

const handleSubmit = async () => {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }

  // 验证角色数量
  if (form.roles.length !== form.playerCount) {
    ElMessage.warning(`玩家人数为 ${form.playerCount}，但只设计了 ${form.roles.length} 个角色`)
    return
  }

  for (const role of form.roles) {
    if (role.stages.length === 0) {
      ElMessage.warning(`角色「${role.roleName || '未命名'}」缺少分幕剧本`)
      return
    }
  }

  if (form.acts.length === 0) {
    ElMessage.warning('请至少添加一个分幕')
    return
  }
  // 验证问题：如果有填写题目，则标题和选项不能为空
  for (const question of form.questions) {
    if (!question.questionTitle.trim()) {
      ElMessage.warning('请填写完整的问题标题')
      return
    }
    if (question.optionList.length === 0) {
      ElMessage.warning(`问题「${question.questionTitle}」缺少选项，请至少添加一个选项`)
      return
    }
    for (const opt of question.optionList) {
      if (!opt.optionContent.trim()) {
        ElMessage.warning(`问题「${question.questionTitle}」中存在选项内容为空`)
        return
      }
    }
  }
  submitting.value = true

  try {
    // ============================================================
    // ✅ 新增：判断是编辑模式还是新增模式
    // ============================================================
    if (isEditMode.value && form.scriptId) {
      // ---- 编辑模式：调用全量更新接口 ----
      await submitAsUpdate()
    } else {
      // ---- 新增模式：走原来的分步提交逻辑 ----
      await submitAsCreate()
    }

    await ElMessageBox.confirm(
      `剧本「${form.scriptName}」已${isEditMode.value ? '更新' : '提交审核'}，请等待管理员审核。`,
      '提交成功',
      {
        confirmButtonText: '知道了',
        showCancelButton: false,
        type: 'success'
      }
    )

    // 重置表单
    resetForm()
    if (isEditMode.value) {
      activeTab.value = 'my'
      // 等 tab 切换完成后再刷新
      setTimeout(() => {
        myScriptsRef.value?.loadScripts()
      }, 100)
    }
  } catch (err: any) {
    if (err !== 'cancel') {
      console.error('提交失败:', err)
      ElMessage.error(err.message || '提交失败，请稍后重试')
    }
  } finally {
    submitting.value = false
  }
}

// ✅ 修改后：编辑模式提交（完整对齐后端 ScriptFullUploadReq）
const submitAsUpdate = async () => {
  const userInfo = JSON.parse(localStorage.getItem('userInfo') || '{}')

  // ============================================================
  // 严格按照后端 ScriptFullUploadReq 结构组装
  // ============================================================
  const updateData = {
    // 1. 剧本基本信息
    scriptInfo: {
      scriptName: form.scriptName,
      coverImage: form.coverImage || null,
      scriptType: form.scriptType.join(','),
      difficulty: form.difficulty,
      playerCount: form.playerCount,
      maleCount: form.maleCount,
      femaleCount: form.femaleCount,
      duration: form.duration,
      description: form.description,
      backgroundStory: form.backgroundStory,
      price: form.price,
      author: form.author || userInfo.username || '用户',
      isAiGenerated: 0,
      status: 0, // 重新提交审核
      playCount: form.playCount,
      rating: form.rating
    },

    // 2. 分幕列表
    acts: form.acts.map(act => ({
      actName: act.actName,
      actDescription: act.actDescription,
      durationMinutes: act.durationMinutes,
      unlockStage: act.unlockStage
    })),

    // 3. 角色列表（含角色分幕）
    roles: form.roles.map(role => ({
      roleName: role.roleName,
      gender: role.gender,
      age: role.age,
      characterStory: role.characterStory,
      secretInfo: role.secretInfo,
      stages: role.stages.map(stage => ({
        mainContent: stage.mainContent,
        hintContent: stage.hintContent,
        unlockStage: stage.unlockStage
      }))
    })),

    // 4. 线索列表
    // ⚠️ 后端 roleId 接收的是数组索引，前端存的就是索引，直接传
    clues: form.clues.map(clue => ({
      clueName: clue.clueName,
      clueDescription: clue.clueDescription,
      roleId: clue.roleId,
      scence: clue.scence,
      isPublic: clue.isPublic,
      importanceLevel: clue.importanceLevel
    })),

// 5. 问题列表
    questions: form.questions.map(q => ({
      roleId: q.roleId,
      questionTitle: q.questionTitle,
      sortNum: q.sortNum,
      analysis: q.analysis,
      options: q.optionList
    })),
    
    // 6. 复盘内容
    review: {
      // 前端0=无凶手，角色value=idx+1，减1转回数组索引
      murdererRoleId: form.murdererRoleId === 0 ? 0 : (form.murdererRoleId ? form.murdererRoleId - 1 : null),
      fullReview: form.fullReview,
      correctEnding: form.correctEnding,
      wrongEnding: form.wrongEnding,
      trickExplanation: form.trickExplanation,
      timeline: form.timeline,
      motivation: form.motivation
    }
  }

  // 调用全量更新接口
  const res: any = await fullUpdateScript(form.scriptId!, updateData)
  
  if (res.code !== 200) {
    throw new Error(res.msg || '更新失败')
  }

  // 封面上传、分幕创建（略）
  if (pendingCoverFile.value) {
    const coverRes: any = await uploadScriptCover(pendingCoverFile.value, form.scriptId!)
    if (coverRes.code === 200) {
      form.coverImage = coverRes.data || ''
    }
  }

  // ========== BGM 处理 ==========
  // 全量更新会删除旧分幕重建，旧 stageId 全部失效，新 stageId 按 index 对应
  //
  // 关键修复：用 act.stageId（fillEditData 保存的旧 stageId）作为 Map key
  // 来查找旧 BGM，而不是用数组下标 oldBgmList[i]
  // 因为用户可能增删分幕，数组下标和旧数据顺序不一致

  // 1. 全量更新前查出旧 BGM，按 stageId 建立 Map
  const oldBgmByStageId = new Map<number, any>()
  try {
    const oldRes: any = await getScriptBgmList(form.scriptId!)
    if (oldRes.code === 200 && oldRes.data?.length) {
      for (const bgm of oldRes.data) {
        oldBgmByStageId.set(bgm.stageId, bgm)
      }
    }
  } catch { /* 静默 */ }

  // 2. 获取新 stageId（按 index 对应）
  const detailRes: any = await getScriptDetail(form.scriptId!)
  if (detailRes.code === 200 && detailRes.data?.stages?.length) {
    const newStageIdMap = new Map<number, number>()
    detailRes.data.stages.forEach((s: any, idx: number) => {
      newStageIdMap.set(idx, s.stageId)
    })

    // 记录已处理的旧 BGM ID
    const handledBgmIds = new Set<number>()

    // 3. 逐幕处理 BGM
    for (let i = 0; i < form.acts.length; i++) {
      const act = form.acts[i]
      const newStageId = newStageIdMap.get(i)
      if (!newStageId) continue

      // ✅ 用旧 stageId（fillEditData 时保存的）去 Map 里找旧 BGM
      const oldBgm = act.stageId != null ? oldBgmByStageId.get(act.stageId) : undefined

      if (act.bgmFile) {
        // 用户选了新文件 → 删除旧 BGM（OSS+DB），上传新 BGM
        if (oldBgm?.bgmId) {
          handledBgmIds.add(oldBgm.bgmId)
          try { await deleteBgm(oldBgm.bgmId) } catch { /* 静默 */ }
        }
        try {
          await uploadBgm(act.bgmFile, form.scriptId!, newStageId, act.bgmName || act.actName || `第${i + 1}幕BGM`)
        } catch (bgmErr) {
          console.warn('BGM上传失败:', bgmErr)
        }
      } else if (oldBgm?.bgmId) {
        // 用户没动 BGM，但有旧记录 → 迁移到新 stageId
        handledBgmIds.add(oldBgm.bgmId)
        try {
          await updateBgmStage(oldBgm.bgmId, newStageId)
        } catch (e) {
          console.warn('BGM迁移失败:', e)
        }
      }
    }

    // 4. 删除未被任何分幕引用的旧 BGM（用户删除了某分幕，其 BGM 变成孤儿）
    for (const [, bgm] of oldBgmByStageId) {
      if (!handledBgmIds.has(bgm.bgmId)) {
        try { await deleteBgm(bgm.bgmId) } catch { /* 静默 */ }
      }
    }
  }
}
// ✅ 新增：新增模式提交（把原来的逻辑抽成函数）
const submitAsCreate = async () => {
  const userInfo = JSON.parse(localStorage.getItem('userInfo') || '{}')

  const submitData = {
    scriptName: form.scriptName,
    coverImage: null,
    scriptType: form.scriptType.join(','),
    difficulty: form.difficulty,
    playerCount: form.playerCount,
    maleCount: form.maleCount,
    femaleCount: form.femaleCount,
    duration: form.duration,
    description: form.description,
    backgroundStory: form.backgroundStory,
    price: form.price,
    author: form.author || userInfo.username || '用户',
    isAiGenerated: 0,
    status: 0,
    playCount: 0,
    rating: 0
  }

  const res: any = await addScript(submitData)
  const scriptId = res.data
  form.scriptId = scriptId

  if (!scriptId) {
    throw new Error('创建剧本失败')
  }

  if (pendingCoverFile.value) {
    const coverRes: any = await uploadScriptCover(pendingCoverFile.value, scriptId)
    if (coverRes.code === 200) {
      form.coverImage = coverRes.data || ''
    }
  }

  // 1. 保存分幕
  const stageIdMap = new Map<number, number>()
  for (let i = 0; i < form.acts.length; i++) {
    const act = form.acts[i]
    const stageRes: any = await addScriptStage({
      scriptId,
      stageNo: i + 1,
      stageName: act.actName || `第${i + 1}幕`,
      stageDescription: act.actDescription || '',
      unlockStage: act.unlockStage || 'reading'
    })
    const stageId = stageRes.data?.stageId || stageRes.data
    stageIdMap.set(i, stageId)
  }

  // 2. 保存角色 + 角色分幕
  const roleIdMap = new Map<number, number>()
  for (let i = 0; i < form.roles.length; i++) {
    const role = form.roles[i]
    const roleRes: any = await addScriptRole({
      scriptId,
      roleName: role.roleName,
      gender: role.gender,
      age: role.age,
      characterStory: role.characterStory,
      secretInfo: role.secretInfo
    })
    const roleId = roleRes.data?.roleId || roleRes.data
    roleIdMap.set(i, roleId)

    for (let j = 0; j < role.stages.length; j++) {
      const stage = role.stages[j]
      const stageId = stageIdMap.get(j)
      if (!stageId) continue

      await addRoleStageContent({
        scriptId,
        roleId,
        stageId,
        mainContent: stage.mainContent,
        hintContent: stage.hintContent || '',
        unlockStage: stage.unlockStage || 'reading'
      })
    }
  }

  // 3. 保存线索
  if (form.clues.length > 0) {
    for (const clue of form.clues) {
      const roleId = clue.roleId !== null ? roleIdMap.get(clue.roleId) : null
      await apiAddClue({
        scriptId,
        clueName: clue.clueName,
        clueDescription: clue.clueDescription,
        roleId: roleId,
        scene: clue.scence || 0,
        isPublic: clue.isPublic ? 1 : 0,
        unlockCondition: '',
        importanceLevel: clue.importanceLevel || 1
      })
    }
  }

  // 4. 保存问题
  for (const question of form.questions) {
    const realRoleId = roleIdMap.get(question.roleId)
    if (!realRoleId) continue
    await gameQuestionApi.addQuestion({
      scriptId,
      roleId: realRoleId,
      questionTitle: question.questionTitle,
      sortNum: question.sortNum,
      analysis: question.analysis || '',
      optionList: question.optionList
    })
  }

  // 5. 保存复盘
  if (form.fullReview || form.correctEnding || form.wrongEnding) {
    const murdererRoleId = form.murdererRoleId === 0 ? 0 : (form.murdererRoleId ? roleIdMap.get(form.murdererRoleId - 1) : null)
    await apiAddReview({
      scriptId,
      murdererRoleId: murdererRoleId,
      fullReview: form.fullReview,
      correctEnding: form.correctEnding,
      wrongEnding: form.wrongEnding,
      trickExplanation: form.trickExplanation,
      timeline: form.timeline,
      motivation: form.motivation
    })
  }

  // 6. 上传 BGM
  await uploadBgmBatch(scriptId, stageIdMap)
}

// ✅ 新增：重置表单（抽出来复用）
const resetForm = () => {
  formRef.value?.resetFields()
  isEditMode.value = false
  form.scriptId = undefined
  form.scriptName = ''
  form.coverImage = ''
  form.scriptType = []
  form.difficulty = 2
  form.playerCount = 6
  form.maleCount = 3
  form.femaleCount = 3
  form.duration = 120
  form.description = ''
  form.backgroundStory = ''
  form.price = 0
  form.author = ''
  form.isAiGenerated = 0
  form.status = 0
  form.playCount = 0
  form.rating = 0
  form.acts = []
  form.roles = []
  form.clues = []
  form.questions = []
  form.murdererRoleId = null
  form.fullReview = ''
  form.correctEnding = ''
  form.wrongEnding = ''
  form.trickExplanation = ''
  form.timeline = ''
  form.motivation = ''
  pendingCoverFile.value = null
}


// ============================================================
// 新增函数（分幕、角色、线索、提示、复盘操作）
// ============================================================
const toggleSection = (section: 'acts' | 'roles' | 'clues') => {
  sectionCollapsed[section] = !sectionCollapsed[section]
}

const scrollToBottom = () => {
  const formActions = document.querySelector('.form-actions')
  if (formActions) {
    formActions.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }
}

const getStageName = (stage: string): string => {
  const map: Record<string, string> = {
    reading: '阅读剧本',
    discussion: '公聊讨论',
    searching: '搜证阶段',
    voting: '投票阶段',
    result: '复盘阶段'
  }
  return map[stage] || ''
}

const addAct = () => {
  form.acts.push({
    actName: '',
    actDescription: '',
    durationMinutes: 10,
    unlockStage: ''
  })
}

const removeAct = (index: number) => {
  form.acts.splice(index, 1)
}

const addRole = () => {
  form.roles.push({
    roleName: '',
    gender: '未知',
    age: 0,
    characterStory: '',
    secretInfo: '',
    stages: []
  })
}

const autoGenerateRoles = async () => {
  const maleCount = form.maleCount || 0
  const femaleCount = form.femaleCount || 0
  const total = maleCount + femaleCount

  if (total === 0) {
    ElMessage.warning('请先设置男女人数')
    return
  }

  if (form.roles.length > 0) {
    try {
      await ElMessageBox.confirm(
        `当前已有 ${form.roles.length} 个角色，是否根据男女人数重新生成？\n已有角色内容将被清空。`,
        '确认重新生成',
        { confirmButtonText: '重新生成', cancelButtonText: '取消', type: 'warning' }
      )
    } catch {
      return
    }
  }

  const newRoles = []
  for (let i = 0; i < maleCount; i++) {
    newRoles.push({
      roleName: `男角色${i + 1}`,
      gender: '男',
      age: 25,
      characterStory: '',
      secretInfo: '',
      stages: []
    })
  }
  for (let i = 0; i < femaleCount; i++) {
    newRoles.push({
      roleName: `女角色${i + 1}`,
      gender: '女',
      age: 25,
      characterStory: '',
      secretInfo: '',
      stages: []
    })
  }

  form.roles = newRoles
  form.clues.forEach(c => { c.roleId = null })
   form.questions = []
  form.murdererRoleId = null

  ElMessage.success(`已生成 ${total} 个角色模板（${maleCount}男 ${femaleCount}女）`)
}

const removeRole = (index: number) => {
  form.roles.splice(index, 1)
  form.clues.forEach(c => {
    if (c.roleId === index) c.roleId = null
  })
  form.questions = form.questions.filter(q => q.roleId !== index)
  form.questions.forEach(q => {
    if (q.roleId > index) q.roleId--
  })
  if (form.murdererRoleId === index) form.murdererRoleId = null
}

const addRoleStage = (roleIndex: number) => {
  form.roles[roleIndex].stages.push({
    mainContent: '',
    hintContent: '',
    unlockStage: ''
  })
}

const removeRoleStage = (roleIndex: number, stageIndex: number) => {
  form.roles[roleIndex].stages.splice(stageIndex, 1)
}

const addClue = () => {
  form.clues.push({
    clueName: '',
    clueDescription: '',
    roleId: null,
    scence: 1,
    isPublic: false,
    importanceLevel: 1
  })
}

const removeClue = (index: number) => {
  form.clues.splice(index, 1)
}

const addQuestion = (roleIdx: number) => {
  form.questions.push({
    roleId: roleIdx,
    questionTitle: '',
    sortNum: getRoleQuestions(roleIdx).length + 1,
    analysis: '',
    optionList: [
      { optionCode: 'A', optionContent: '', isCorrect: 0, score: 0 },
      { optionCode: 'B', optionContent: '', isCorrect: 0, score: 0 },
      { optionCode: 'C', optionContent: '', isCorrect: 0, score: 0 },
      { optionCode: 'D', optionContent: '', isCorrect: 0, score: 0 }
    ]
  })
}

const removeQuestion = (roleIdx: number, qIdx: number) => {
  const roleQuestions = form.questions.filter(q => q.roleId === roleIdx)
  const target = roleQuestions[qIdx]
  if (target) {
    const globalIdx = form.questions.indexOf(target)
    if (globalIdx !== -1) form.questions.splice(globalIdx, 1)
  }
}

const addOption = (q: Question) => {
  const nextCode = String.fromCharCode(65 + q.optionList.length)
  q.optionList.push({
    optionCode: nextCode,
    optionContent: '',
    isCorrect: 0,
    score: 0
  })
}

const removeOption = (roleIdx: number, qIdx: number, optIdx: number) => {
  const roleQuestions = form.questions.filter(q => q.roleId === roleIdx)
  const target = roleQuestions[qIdx]
  if (target) {
    target.optionList.splice(optIdx, 1)
  }
}

const getRoleQuestions = (roleIdx: number) => {
  return form.questions.filter(q => q.roleId === roleIdx)
}
</script>
<style scoped lang="scss">
.creator-page {
  min-height: 100vh;
  background: #0a0a0f;
  padding-bottom: 80px;
  background-image:
    radial-gradient(ellipse at 10% 20%, rgba(184, 155, 107, 0.02) 0%, transparent 50%),
    radial-gradient(ellipse at 90% 80%, rgba(184, 155, 107, 0.02) 0%, transparent 50%);
}

.main-content {
  max-width: 1100px;
  margin: 0 auto;
  padding: 80px 24px 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 32px;
  padding: 20px 28px;
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 16px;
  backdrop-filter: blur(10px);

  .header-left {
    h1 {
      font-size: 28px;
      font-weight: 600;
      color: #f0ece4;
      margin-bottom: 4px;
      letter-spacing: 1px;

      &::before {
        content: '';
        display: inline-block;
        width: 4px;
        height: 28px;
        background: #b89b6b;
        margin-right: 14px;
        border-radius: 2px;
        vertical-align: middle;
      }
    }

    p {
      font-size: 14px;
      color: #666;
      padding-left: 18px;
    }
  }

  .header-stats {
    display: flex;
    gap: 40px;

    .stat-item {
      text-align: center;

      .stat-number {
        display: block;
        font-size: 24px;
        font-weight: 600;
        color: #f0ece4;
        letter-spacing: 1px;
      }

      .stat-label {
        font-size: 12px;
        color: #555;
        margin-top: 2px;
      }
    }
  }
}

.tab-bar {
  margin-bottom: 28px;

  .custom-tabs {
    :deep(.el-tabs__header) {
      margin-bottom: 0;
      border-bottom: 1px solid rgba(255, 255, 255, 0.04);
    }

    :deep(.el-tabs__item) {
      color: #666;
      font-size: 15px;
      padding: 0 28px;
      height: 48px;
      line-height: 48px;
      font-weight: 400;
      transition: all 0.3s ease;

      &:hover {
        color: #c9ae7e;
      }

      &.is-active {
        color: #b89b6b;
        font-weight: 500;
      }
    }

    :deep(.el-tabs__active-bar) {
      background: #b89b6b;
      height: 2px;
      border-radius: 2px;
    }
  }

  .tab-label {
    display: flex;
    align-items: center;
    gap: 8px;

    .el-icon {
      font-size: 17px;
    }
  }
}

.tab-content {
  min-height: 400px;
}

.ai-redirect-card {
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 20px;
  padding: 60px 44px;
  text-align: center;
  backdrop-filter: blur(10px);
  transition: all 0.3s ease;

  &:hover {
    border-color: rgba(255, 255, 255, 0.06);
  }

  .redirect-icon {
    width: 64px;
    height: 64px;
    border-radius: 16px;
    background: linear-gradient(135deg, rgba(184, 155, 107, 0.15), rgba(184, 155, 107, 0.05));
    border: 1px solid rgba(184, 155, 107, 0.1);
    display: inline-flex;
    align-items: center;
    justify-content: center;
    color: #b89b6b;
    margin-bottom: 20px;
  }

  h2 {
    font-size: 22px;
    font-weight: 500;
    color: #f0ece4;
    margin: 0 0 10px;
    letter-spacing: 0.5px;
  }

  .redirect-desc {
    font-size: 14px;
    color: #555;
    margin: 0 0 28px;
  }

  .btn-go-ai {
    background: linear-gradient(135deg, #b89b6b, #c9ae7e);
    border: none;
    color: #0a0a0f;
    font-weight: 500;
    border-radius: 10px;
    padding: 12px 40px;
    font-size: 15px;
    letter-spacing: 1px;
    transition: all 0.3s ease;
    text-decoration: none;

    &:hover {
      background: linear-gradient(135deg, #c9ae7e, #d4be8e);
      transform: translateY(-2px);
      box-shadow: 0 8px 30px rgba(184, 155, 107, 0.2);
    }

    .el-icon { margin-right: 6px; }
  }
}

.upload-card {
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 20px;
  padding: 40px 44px;
  backdrop-filter: blur(10px);
  transition: all 0.3s ease;

  &:hover {
    border-color: rgba(255, 255, 255, 0.06);
  }
}

.upload-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 32px;
  padding-bottom: 20px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.04);

  h2 {
    font-size: 20px;
    font-weight: 500;
    color: #f0ece4;
    letter-spacing: 0.5px;
  }

  .sub-hint {
    font-size: 13px;
    color: #555;
    display: block;
    margin-top: 2px;
  }

  .header-actions {
    .el-button.is-plain {
      color: #888;
      border-color: rgba(255, 255, 255, 0.06);
      border-radius: 10px;

      &:hover {
        color: #eaeaea;
        border-color: rgba(255, 255, 255, 0.12);
        background: rgba(255, 255, 255, 0.03);
      }
    }
  }
}

.upload-form {
  :deep(.el-form-item) {
    margin-bottom: 24px;
  }

  :deep(.el-form-item__label) {
    color: #aaa;
    font-weight: 400;
    font-size: 14px;
    padding-bottom: 6px;

    &::before {
      color: #b89b6b !important;
    }
  }

  :deep(.el-input__wrapper) {
    background: rgba(255, 255, 255, 0.03) !important;
    border: 1px solid rgba(255, 255, 255, 0.06) !important;
    border-radius: 10px !important;
    box-shadow: none !important;
    transition: all 0.3s ease;

    .el-input__inner {
      color: #f0ece4 !important;
      font-size: 14px;

      &::placeholder {
        color: #444 !important;
      }
    }

    &:hover {
      border-color: rgba(255, 255, 255, 0.1) !important;
      background: rgba(255, 255, 255, 0.05) !important;
    }

    &.is-focus {
      border-color: #b89b6b !important;
      box-shadow: 0 0 0 4px rgba(184, 155, 107, 0.06) !important;
      background: rgba(255, 255, 255, 0.04) !important;
    }
  }

  :deep(.el-textarea__inner) {
    background: rgba(255, 255, 255, 0.03) !important;
    border: 1px solid rgba(255, 255, 255, 0.06) !important;
    border-radius: 10px !important;
    color: #f0ece4 !important;
    box-shadow: none !important;
    font-size: 14px;
    transition: all 0.3s ease;
    line-height: 1.7;

    &::placeholder {
      color: #444 !important;
    }

    &:hover {
      border-color: rgba(255, 255, 255, 0.1) !important;
    }

    &:focus {
      border-color: #b89b6b !important;
      box-shadow: 0 0 0 4px rgba(184, 155, 107, 0.06) !important;
    }
  }

  :deep(.el-input-number) {
    .el-input__wrapper {
      background: rgba(255, 255, 255, 0.03) !important;
      border: 1px solid rgba(255, 255, 255, 0.06) !important;
      border-radius: 10px !important;
      box-shadow: none !important;

      .el-input__inner {
        color: #f0ece4 !important;
      }

      &.is-focus {
        border-color: #b89b6b !important;
        box-shadow: 0 0 0 4px rgba(184, 155, 107, 0.06) !important;
      }
    }

    .el-input-number__decrease,
    .el-input-number__increase {
      background: transparent !important;
      border: none !important;
      color: #666 !important;

      &:hover {
        color: #eaeaea !important;
      }
    }
  }

  :deep(.el-select) {
    .el-input__wrapper {
      background: rgba(255, 255, 255, 0.03) !important;
      border: 1px solid rgba(255, 255, 255, 0.06) !important;
      border-radius: 10px !important;
      box-shadow: none !important;

      .el-input__inner {
        color: #f0ece4 !important;
      }

      &.is-focus {
        border-color: #b89b6b !important;
        box-shadow: 0 0 0 4px rgba(184, 155, 107, 0.06) !important;
      }
    }

    .el-select__tags-text {
      color: #aa7e26 !important;
    }

    .el-tag {
      background: rgba(184, 155, 107, 0.1) !important;
      border-color: rgba(184, 155, 107, 0.15) !important;
      border-radius: 6px !important;

      .el-tag__close {
        color: #888 !important;

        &:hover {
          color: #f0ece4 !important;
          background: rgba(184, 155, 107, 0.2) !important;
        }
      }
    }

    .el-select-dropdown {
      background: #1a1a1f !important;
      border: 1px solid rgba(255, 255, 255, 0.06) !important;
      border-radius: 10px !important;
      box-shadow: 0 8px 30px rgba(0, 0, 0, 0.5) !important;

      .el-select-dropdown__item {
        color: #aaa !important;
        padding: 10px 20px !important;
        font-size: 14px !important;

        &:hover {
          background: rgba(184, 155, 107, 0.06) !important;
          color: #f0ece4 !important;
        }

        &.is-selected {
          color: #b89b6b !important;
          background: rgba(184, 155, 107, 0.08) !important;
          font-weight: 500 !important;
        }

        .el-icon {
          color: #b89b6b !important;
        }
      }

      .el-scrollbar__thumb {
        background: rgba(255, 255, 255, 0.06) !important;

        &:hover {
          background: rgba(255, 255, 255, 0.1) !important;
        }
      }
    }
  }

  :deep(.el-rate) {
    .el-rate__text {
      color: #888 !important;
      font-size: 14px;
      margin-left: 8px;
    }
  }

  :deep(.el-input__count),
  :deep(.el-textarea__count) {
    background: rgba(255, 255, 255, 0.03) !important;
    color: #888 !important;
    padding: 2px 10px !important;
    border-radius: 4px !important;
    font-size: 12px !important;

    .el-input__count-inner,
    .el-textarea__count-inner {
      color: #888 !important;
    }
  }

  :deep(.el-input__count.is-warning),
  :deep(.el-textarea__count.is-warning) {
    color: #e6a23c !important;
    background: rgba(230, 162, 60, 0.08) !important;

    .el-input__count-inner,
    .el-textarea__count-inner {
      color: #e6a23c !important;
    }
  }

  :deep(.el-input__count.is-error),
  :deep(.el-textarea__count.is-error) {
    color: #f56c6c !important;
    background: rgba(245, 108, 108, 0.08) !important;

    .el-input__count-inner,
    .el-textarea__count-inner {
      color: #f56c6c !important;
    }
  }

  .field-hint {
    font-size: 12px;
    color: #444;
    display: block;
    margin-top: 6px;
    font-style: italic;
  }
}

.upload-cover {
  .cover-uploader {
    .cover-placeholder {
      width: 240px;
      height: 140px;
      border: 2px dashed rgba(255, 255, 255, 0.06);
      border-radius: 14px;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      cursor: pointer;
      transition: all 0.3s ease;
      color: #555;
      background: rgba(255, 255, 255, 0.02);

      &:hover {
        border-color: rgba(184, 155, 107, 0.2);
        color: #888;
        background: rgba(255, 255, 255, 0.04);
        transform: translateY(-2px);
      }

      .el-icon {
        font-size: 36px;
        margin-bottom: 8px;
        color: #666;
      }

      span {
        font-size: 13px;
        color: #888;
      }

      .hint {
        font-size: 11px;
        color: #444;
        margin-top: 4px;
        font-style: italic;
      }
    }

    .cover-preview {
      width: 240px;
      height: 140px;
      object-fit: cover;
      border-radius: 14px;
      cursor: pointer;
      border: 1px solid rgba(255, 255, 255, 0.06);
      transition: all 0.3s ease;

      &:hover {
        transform: scale(1.02);
        box-shadow: 0 8px 30px rgba(0, 0, 0, 0.3);
      }
    }
  }
}

.form-actions {
  display: flex;
  gap: 14px;
  justify-content: flex-end;
  padding-top: 28px;
  margin-top: 8px;
  border-top: 1px solid rgba(255, 255, 255, 0.04);

  .el-button.is-plain {
    border: 1px solid rgba(255, 255, 255, 0.06);
    color: #888;
    border-radius: 10px;
    padding: 12px 32px;
    font-weight: 400;
    transition: all 0.3s ease;

    &:hover {
      border-color: rgba(255, 255, 255, 0.12);
      color: #eaeaea;
      background: rgba(255, 255, 255, 0.03);
    }
  }

  .el-button--primary {
    background: #b89b6b;
    border: none;
    color: #0a0a0f;
    font-weight: 500;
    border-radius: 10px;
    padding: 12px 40px;
    letter-spacing: 1px;
    transition: all 0.3s ease;

    &:hover {
      background: #c9ae7e;
      transform: translateY(-2px);
      box-shadow: 0 8px 30px rgba(184, 155, 107, 0.15);
    }

    .el-icon {
      margin-right: 6px;
    }
  }
}

.input-with-ai {
  position: relative;
  display: flex;
  flex-direction: column;
  width: 100%;

  .el-textarea,
  .el-input {
    width: 100%;
  }

  .ai-expand-btn {
    align-self: flex-end;
    margin-top: 6px;
    flex-shrink: 0;
  }
}

.my-scripts-placeholder {
  padding: 80px 0;

  :deep(.el-empty__description) {
    color: #666;
  }

  :deep(.el-button--primary) {
    background: #b89b6b;
    border: none;
    color: #0a0a0f;
    border-radius: 10px;

    &:hover {
      background: #c9ae7e;
    }
  }
}


.script-extend-section {
  margin-top: 32px;
  padding-top: 24px;
  border-top: 1px solid rgba(255, 255, 255, 0.06);

  .extend-section-title {
    display: flex;
    align-items: center;
    gap: 10px;
    font-size: 16px;
    font-weight: 500;
    color: #eaeaea;
    margin-bottom: 2px;

    .el-button {
      margin-left: auto;
    }
  }

  .extend-section-hint {
    font-size: 13px;
    color: #555;
    margin-bottom: 16px;
    padding-left: 0;
  }
}

.auto-gen-roles-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
  padding: 12px 16px;
  background: rgba(79, 70, 229, 0.06);
  border: 1px dashed rgba(79, 70, 229, 0.3);
  border-radius: 8px;

  .field-hint {
    margin: 0;
  }
}

.extend-act-item,
.extend-role-item,
.extend-clue-item,
.extend-hint-item,
.extend-question-item{
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.05);
  border-radius: 12px;
  padding: 16px 20px;
  margin-bottom: 16px;

  &:hover {
    background: rgba(255, 255, 255, 0.04);
  }

  .extend-act-header,
  .extend-role-header,
  .extend-clue-header,
  .extend-hint-header,
  .extend-question-header,
  .extend-role-question-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 12px;
    padding-bottom: 8px;
    border-bottom: 1px solid rgba(255, 255, 255, 0.04);

    .extend-act-number,
    .extend-role-number,
    .extend-clue-number,
    .extend-hint-number,
    .extend-question-number,
    .extend-role-question-label{
      font-size: 14px;
      font-weight: 500;
      color: #b89b6b;
    }
  }
}

.extend-role-stage-content {
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid rgba(255, 255, 255, 0.04);

  .extend-sub-title {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 14px;
    color: #aaa;
    margin-bottom: 10px;

    .extend-sub-hint {
      font-size: 12px;
      color: #555;
    }
  }

  .extend-stage-content-item {
    background: rgba(255, 255, 255, 0.02);
    border-radius: 8px;
    padding: 12px 16px;
    margin-bottom: 10px;

    .extend-stage-content-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 8px;

      .extend-stage-content-label {
        font-size: 13px;
        color: #888;
      }
    }
  }
}
/* 角色问题组 */
.extend-role-question-group {
  margin-bottom: 20px;
  padding: 12px 16px;
  background: rgba(255, 255, 255, 0.01);
  border: 1px solid rgba(255, 255, 255, 0.04);
  border-radius: 12px;

  &:hover {
    background: rgba(255, 255, 255, 0.03);
  }
}

/* 选项行 */
.extend-option-item {
  padding: 6px 12px;
  margin-bottom: 6px;
  background: rgba(255, 255, 255, 0.02);
  border-radius: 8px;
  border: 1px solid rgba(255, 255, 255, 0.04);

  &:hover {
    background: rgba(255, 255, 255, 0.04);
  }
}
.option-code-label {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: rgba(184, 155, 107, 0.15);
  color: #b89b6b;
  font-size: 13px;
  font-weight: 600;
}
.extend-empty-tip {
  padding: 20px;
  text-align: center;
  color: #444;
  font-size: 14px;
}

/* =============================================================
   折叠板块样式
   ============================================================= */

.extend-section-title.collapsible {
  cursor: pointer;
  user-select: none;
  transition: all 0.2s ease;

  &:hover {
    color: #f0ece4;

    .collapse-arrow {
      color: #b89b6b;
    }
  }

  .collapse-arrow {
    font-size: 10px;
    color: #666;
    transition: transform 0.25s ease;
    flex-shrink: 0;
  }

  &.collapsed .collapse-arrow {
    transform: rotate(90deg);
  }

  .section-icon {
    font-size: 16px;
    line-height: 1;
  }

  .section-count {
    font-size: 12px;
    color: #888;
    background: rgba(255, 255, 255, 0.04);
    padding: 1px 10px;
    border-radius: 10px;
    margin-left: 0;
    font-weight: 400;
    white-space: nowrap;
  }
}

.section-collapse-wrap {
  overflow: hidden;
}

/* =============================================================
   右下角悬浮按钮
   ============================================================= */

.float-buttons {
  position: fixed;
  right: 32px;
  bottom: 100px;
  z-index: 999;
  display: flex;
  flex-direction: column;
  gap: 10px;

  .float-btn {
    width: 44px;
    height: 44px;
    background: rgba(184, 155, 107, 0.15);
    border: 1px solid rgba(184, 155, 107, 0.2);
    color: #b89b6b;
    font-size: 18px;
    backdrop-filter: blur(4px);
    box-shadow: 0 4px 16px rgba(0, 0, 0, 0.25);
    transition: all 0.25s ease;

    &:hover {
      background: rgba(184, 155, 107, 0.25);
      border-color: rgba(184, 155, 107, 0.4);
      color: #d4be8e;
      transform: translateY(-2px);
      box-shadow: 0 6px 24px rgba(184, 155, 107, 0.15);
    }

    .el-icon {
      font-size: 18px;
    }
  }
}

/* =============================================================
   响应式：只追加，不影响原有
   ============================================================= */

@media (max-width: 1024px) {
  .upload-card {
    padding: 28px 24px;
  }

  .page-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 16px;

    .header-stats {
      width: 100%;
      justify-content: space-around;
    }
  }
}

@media (max-width: 768px) {
  .upload-card {
    padding: 20px 16px;
    border-radius: 14px;
  }

  .upload-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;

    .header-actions {
      width: 100%;
    }
  }

  .form-actions {
    flex-direction: column;

    .el-button {
      width: 100%;
      justify-content: center;
    }
  }

  .upload-cover {

    .cover-placeholder,
    .cover-preview {
      width: 100% !important;
      height: 180px !important;
    }
  }

  .page-header {
    padding: 16px 20px;

    .header-left h1 {
      font-size: 22px;
    }

    .header-stats {
      gap: 20px;

      .stat-item .stat-number {
        font-size: 20px;
      }
    }
  }

  .tab-bar .custom-tabs :deep(.el-tabs__item) {
    padding: 0 16px;
    font-size: 13px;
  }

  .extend-act-item,
  .extend-role-item,
  .extend-clue-item,
  .extend-hint-item,
  .extend-question-item {
    padding: 12px 14px;
  }
}
</style>