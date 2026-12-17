<template>
  <!-- ============================================================ -->
  <!-- 悬浮球 -->
  <!-- ============================================================ -->
  <div class="gn-float" :class="{ 'gn-float-active': showPanel }" @click="showPanel = true">
    <div class="gn-float-ring"></div>
    <div class="gn-float-ring2"></div>
    <div class="gn-float-dot"></div>
    <svg class="gn-float-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
      <path d="M12 20h9M16.5 3.5a2.121 2.121 0 013 3L7 19l-4 1 1-4L16.5 3.5z" />
    </svg>
    <div v-if="totalAll > 0" class="gn-badge">{{ totalAll > 99 ? '99+' : totalAll }}</div>
  </div>

  <!-- ============================================================ -->
  <!-- 面板（可拖动浮动窗） -->
  <!-- ============================================================ -->
  <Teleport to="body">
    <Transition name="gn-overlay">
      <div v-if="showPanel" class="gn-wrapper">
        <!-- 仅点击关闭用，完全透明不遮挡 -->
        <div class="gn-backdrop" @click="showPanel = false"></div>
        <div class="gn-panel" :style="panelStyle">
        <div class="gn-glow gn-glow-tl"></div>
        <div class="gn-glow gn-glow-br"></div>

        <div class="gn-header" @mousedown.prevent="startDrag">
          <div class="gn-hd-left">
            <div class="gn-hd-icon">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" width="18" height="18">
                <path d="M12 20h9M16.5 3.5a2.121 2.121 0 013 3L7 19l-4 1 1-4L16.5 3.5z" />
              </svg>
            </div>
            <div>
              <h2 class="gn-title">推理助手</h2>
              <span class="gn-desc">{{ descText }}</span>
            </div>
          </div>
          <div class="gn-hd-right">
            <button class="gn-hd-btn" title="一键导出" @click="handleExport">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" width="16" height="16"><path d="M21 15v4a2 2 0 01-2 2H5a2 2 0 01-2-2v-4M7 10l5 5 5-5M12 15V3" /></svg>
            </button>
            <button class="gn-hd-btn" title="关闭" @click="showPanel = false">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" width="16" height="16"><path d="M18 6L6 18M6 6l12 12" /></svg>
            </button>
          </div>
        </div>

          <div class="gn-nav">
            <button v-for="t in tools" :key="t.key"
              :class="['gn-nav-btn', { active: activeTool === t.key }]"
              @click="activeTool = t.key">
              <span class="gn-nav-emoji">{{ t.emoji }}</span>
              <span class="gn-nav-label">{{ t.label }}</span>
            </button>
          </div>

          <div class="gn-content">
            <!-- ════ 笔记 ════ -->
            <template v-if="activeTool === 'note'">
              <div class="gn-notes">
                <div class="gn-search">
                  <svg class="gn-search-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" width="14" height="14"><circle cx="11" cy="11" r="8"/><path d="M21 21l-4.35-4.35"/></svg>
                  <input v-model="noteSearch" class="gn-search-input" placeholder="搜索推理笔记…" />
                  <button v-if="noteSearch" class="gn-search-x" @click="noteSearch = ''"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" width="13" height="13"><path d="M18 6L6 18M6 6l12 12"/></svg></button>
                </div>
                <div class="gn-tags">
                  <button v-for="t in noteTabs" :key="t.key" :class="['gn-tag', { active: activeNoteTab === t.key }]" @click="activeNoteTab = t.key">{{ t.emoji }} {{ t.label }}<span class="gn-tag-c">{{ noteCount(t.key) }}</span></button>
                </div>
                <div class="gn-composer">
                  <textarea v-model="noteInput" rows="2" maxlength="500" :placeholder="activeNoteTab === 'testimony' ? '记录一条证词…' : '记下你的疑点…'" class="gn-cmp-input" @keydown="onNoteKeydown" />
                  <div class="gn-cmp-ft">
                    <span class="gn-cmp-hint">Enter 发送 · Shift+Enter 换行</span>
                    <span class="gn-cmp-count">{{ noteInput.length }}/500</span>
                    <button :class="['gn-cmp-btn', { active: noteInput.trim() }]" :disabled="!noteInput.trim()" @click="addNote">记录</button>
                  </div>
                </div>
                <div class="gn-list" ref="noteScrollRef">
                  <template v-if="noteGroups.length === 0">
                    <div class="gn-empty"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1" width="40" height="40" style="color:#e5e7eb"><path d="M12 20h9M16.5 3.5a2.121 2.121 0 013 3L7 19l-4 1 1-4L16.5 3.5z"/></svg><p>暂无笔记</p></div>
                  </template>
                  <TransitionGroup v-else name="gn-n" tag="div" class="gn-note-wrap">
                    <template v-for="g in noteGroups" :key="g.label">
                      <div class="gn-grp-hd"><span>{{ g.label }}</span><span class="gn-grp-c">{{ g.items.length }}</span></div>
                      <div v-for="n in g.items" :key="n.id" class="gn-nt-card" :style="{ '--accent': noteColor(n.type) }">
                        <div class="gn-nt-bar"></div>
                        <div class="gn-nt-body">
                          <div class="gn-nt-meta">
                            <span class="gn-nt-type"><span class="gn-nt-dot" :style="{ background: noteColor(n.type) }"></span>{{ noteEmoji(n.type) }} {{ noteLabel(n.type) }}</span>
                            <span class="gn-nt-time">{{ fmtTime(n.ts) }}</span>
                            <span v-if="n.pinned" class="gn-nt-pin">📌</span>
                          </div>
                          <div v-if="editingId !== n.id" class="gn-nt-text" @dblclick="startEdit(n)">{{ n.content }}</div>
                          <div v-else class="gn-nt-editor">
                            <textarea v-model="editingContent" rows="3" maxlength="500" class="gn-nt-edit" ref="editRef" />
                            <div class="gn-nt-ea"><button class="gn-ebtn" @click="cancelEdit">取消</button><button class="gn-ebtn gn-ebtn-primary" :disabled="!editingContent.trim()" @click="saveEdit">保存</button></div>
                          </div>
                          <div class="gn-nt-tools">
                            <button class="gn-nt-tbtn" :class="{ active: n.pinned }" title="置顶" @click="togglePin(n.id)"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" width="13" height="13"><path d="M12 2L15.09 8.26L22 9.27L17 14.14L18.18 21.02L12 17.77L5.82 21.02L7 14.14L2 9.27L8.91 8.26L12 2z"/></svg></button>
                            <button class="gn-nt-tbtn" title="编辑" @click="startEdit(n)"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" width="13" height="13"><path d="M11 4H4a2 2 0 00-2 2v14a2 2 0 002 2h14a2 2 0 002-2v-7"/><path d="M18.5 2.5a2.121 2.121 0 013 3L12 15l-4 1 1-4 9.5-9.5z"/></svg></button>
                            <button class="gn-nt-tbtn gn-nt-tbtn-d" title="删除" @click="delNote(n.id)"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" width="13" height="13"><path d="M3 6h18M19 6v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6m3 0V4a2 2 0 012-2h4a2 2 0 012 2v2"/></svg></button>
                          </div>
                        </div>
                      </div>
                    </template>
                  </TransitionGroup>
                </div>
              </div>
            </template>

            <!-- ════ 白板（优化版）════ -->
            <template v-if="activeTool === 'board'">
              <div class="wb-root">
                <div class="wb-tbar">
                  <button class="wb-tbtn" @click="addSticky">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" width="13" height="13"><rect x="3" y="3" width="18" height="18" rx="2"/><path d="M12 8v8M8 12h8"/></svg>
                    便签
                  </button>
                  <div class="wb-sep"></div>
                  <label :class="['wb-toggle', { on: wbLineMode }]" title="连线模式">
                    <input type="checkbox" :checked="wbLineMode" @change="wbToggleLine" />
                    <span class="wb-toggle-slider"></span>
                    <span class="wb-toggle-label">连线</span>
                  </label>
                  <div v-if="wbLineMode" class="wb-line-group">
                    <select v-model="wbLineLabel" class="wb-sel" title="连线关系标签">
                      <option value="关系">🔗 关系</option>
                      <option value="怀疑">😠 怀疑</option>
                      <option value="目击">👁️ 目击</option>
                      <option value="动机">💡 动机</option>
                      <option value="矛盾">⚡ 矛盾</option>
                    </select>
                    <span class="wb-line-status">{{ wbSelected && wbLineMode ? '点击另一张便签完成连线' : '依次点击两张便签连线' }}</span>
                  </div>
                  <div class="wb-sep"></div>
                  <button class="wb-tbtn" :disabled="!wbHistory.length" @click="wbUndo" title="撤销 Ctrl+Z">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" width="13" height="13"><path d="M3 10h13a4 4 0 010 8H7"/><path d="M7 6l-4 4 4 4"/></svg>
                    撤销
                  </button>
                  <button class="wb-tbtn" @click="showWbHelp = true" title="使用教程">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" width="14" height="14"><circle cx="12" cy="12" r="10"/><path d="M9.09 9a3 3 0 015.83 1c0 2-3 3-3 3"/><path d="M12 17h.01"/></svg>
                    教程
                  </button>
                  <button class="wb-tbtn wb-tbtn-d" @click="wbClear" title="清空全部">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" width="13" height="13"><path d="M3 6h18M19 6v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6m3 0V4a2 2 0 012-2h4a2 2 0 012 2v2"/></svg>
                    清空
                  </button>
                </div>
                <div class="wb-canvas" ref="wbRef" @dblclick="wbCanvasDblclick" @keydown="wbOnKeydown" @contextmenu.prevent="wbCancelLine" @click.self="wbCancelLine" tabindex="0">
                  <svg class="wb-svg">
                    <line v-for="(ln, i) in wbLines" :key="i" :x1="ln.x1" :y1="ln.y1" :x2="ln.x2" :y2="ln.y2" :class="['wb-line', ln.label === '矛盾' ? 'wb-line-red' : '']" />
                    <text v-for="(ln, i) in wbLines" :key="'t'+i" :x="(ln.x1+ln.x2)/2" :y="(ln.y1+ln.y2)/2-10" text-anchor="middle" font-size="10" fill="#6366f1" font-weight="600">{{ ln.label }}</text>
                    <circle v-for="(ln, i) in wbLines" :key="'d'+i" :cx="ln.x1" :cy="ln.y1" r="3" fill="#6366f1" opacity="0.5"/>
                  </svg>
                  <div v-for="s in wbStickies" :key="s.id" class="wb-sticky" :style="{ left:s.x+'px', top:s.y+'px', background:s.color, width:s.w+'px' }" :class="{ selected: wbSelected === s.id }" @mousedown.stop="wbDragStart($event,s)" @click.stop="wbClickSticky(s)">
                    <div class="wb-sticky-hd">
                      <span class="wb-sticky-icon" title="点击切换类型" @click.stop="wbCycleType(s)">{{ s.type==='text'?'💬':s.type==='clue'?'🔍':'👤' }}</span>
                      <span class="wb-sticky-idx">#{{ wbStickies.indexOf(s)+1 }}</span>
                      <button class="wb-sticky-del" @click.stop="wbDelSticky(s.id)">×</button>
                    </div>
                    <div class="wb-sticky-body" contenteditable="plaintext-only" @blur="wbEditSticky(s,$event)" @mousedown.stop>{{ s.text }}</div>
                    <div class="wb-sticky-ft">
                      <button class="wb-color-dot" :style="{ background: wbNextColor(s.color) }" @click.stop="wbCycleColor(s)" title="切换颜色"></button>
                      <div class="wb-resize-handle" @mousedown.stop="wbResizeStart($event,s)"><svg viewBox="0 0 10 10"><path d="M1 9L9 1M5 9L9 5" stroke="#aaa" stroke-width="1.5"/></svg></div>
                    </div>
                  </div>
                  <div v-if="wbStickies.length === 0 && !showWbHelp" class="wb-empty" @click="showWbHelp=true" style="cursor:pointer">
                    <div class="wb-empty-icon">🎨</div>
                    <p class="wb-empty-p1">画布为空，赶快开始推理吧！</p>
                    <p class="wb-empty-p2">点击顶部「便签」按钮 或 双击画布空白处创建</p>
                    <div class="wb-empty-hints">
                      <span>✏️ 点击文字编辑</span><span>🔗 打开连线标记关系</span><span>🎯 点击?图标查看教程</span>
                    </div>
                  </div>
                  <!-- 引导气泡 -->
                  <Transition name="gn-overlay">
                    <div v-if="showWbHelp" class="wb-help-overlay" @click="showWbHelp=false">
                      <div class="wb-help-box" @click.stop>
                        <button class="wb-help-close" @click="showWbHelp=false">×</button>
                        <h3>🎨 推理白板 使用教程</h3>
                        <ul>
                          <li><b>📌 添加便签</b> — 点顶部「便签」按钮 或 双击画布空白处</li>
                          <li><b>✏️ 编辑内容</b> — 点击便签文字直接编辑（纯文本）</li>
                          <li><b>🔄 切换颜色/类型</b> — 底部 ● 换颜色，左上角图标点一下切换类型</li>
                          <li><b>↗ 缩放大小</b> — 便签右下角 <svg viewBox="0 0 10 10" width="12" height="12" style="vertical-align:middle"><path d="M1 9L9 1M5 9L9 5" stroke="#888" stroke-width="1.5"/></svg> 拖拽</li>
                          <li><b>🔗 连线标记</b> — 打开「连线」开关，依次点两张便签（选中的会闪烁提示），再选关系类型</li>
                          <li><b>❌ 取消连线</b> — 右键画布 / 按 Esc / 点同一个便签可取消选中</li>
                          <li><b>🚫 删除</b> — hover 便签后点右上角 ×</li>
                          <li><b>↩ 撤销</b> — Ctrl+Z 或点撤销按钮</li>
                        </ul>
                        <button class="wb-help-btn" @click="showWbHelp=false">知道了</button>
                      </div>
                    </div>
                  </Transition>
                </div>
  </div>
            </template>

            <!-- ════ 时间线（优化版）════ -->
            <template v-if="activeTool === 'timeline'">
              <div class="tl-root">
                <!-- 统计栏 -->
                <div class="tl-stats">
                  <span class="tl-stat-item">📋 共 <b>{{ tlEntries.length }}</b> 条</span>
                  <span class="tl-stat-item">👥 <b>{{ tlUniqueChars }}</b> 个人物</span>
                  <span class="tl-stat-item" v-if="tlTimeRange">⏱ {{ tlTimeRange }}</span>
                </div>
                <!-- 输入表单 -->
                <div class="tl-form">
                  <input v-model="tlCharacter" class="tl-inp" list="tl-char-list" placeholder="输入人物名…" />
                  <datalist id="tl-char-list"><option v-for="c in tlCharacterList" :key="c" :value="c" /></datalist>
                  <input v-model="tlTime" class="tl-inp" placeholder="时间（如 14:30）" />
                  <input v-model="tlAction" class="tl-inp tl-inp-f" placeholder="行为描述…" @keydown.enter="tlAdd" />
                  <button class="tl-add" :disabled="!tlCharacter.trim()||!tlTime||!tlAction.trim()" @click="tlAdd">+</button>
                </div>
                <!-- 时间线列表 -->
                <div v-if="tlSorted.length>0" class="tl-list">
                  <div v-for="(e,i) in tlSorted" :key="e.id" class="tl-item">
                    <div class="tl-left">
                      <div class="tl-dot" :style="{background:tlColor(e.character)}"></div>
                      <div v-if="i<tlSorted.length-1" class="tl-line"></div>
                    </div>
                    <div class="tl-card" :style="{borderLeftColor:tlColor(e.character)}">
                      <div class="tl-card-hd">
                        <!-- 行内编辑：人物 -->
                        <template v-if="tlEditId===e.id && tlEditFd==='character'">
                          <input v-model="tlEditVal" class="tl-edit-inp" @blur="tlSaveEdit(e,'character')" @keydown.enter="tlSaveEdit(e,'character')" @keydown.escape="tlCancelEdit" ref="tlEditRef" />
                        </template>
                        <template v-else>
                          <span class="tl-char" :style="{color:tlColor(e.character)}" @click="tlStartEdit(e,'character')">{{ e.character }}</span>
                        </template>
                        <!-- 行内编辑：时间 -->
                        <template v-if="tlEditId===e.id && tlEditFd==='time'">
                          <input v-model="tlEditVal" class="tl-edit-inp tl-edit-sm" @blur="tlSaveEdit(e,'time')" @keydown.enter="tlSaveEdit(e,'time')" @keydown.escape="tlCancelEdit" />
                        </template>
                        <template v-else>
                          <span class="tl-time" @click="tlStartEdit(e,'time')">{{ e.time }}</span>
                        </template>
                        <button class="tl-del" @click="tlDel(e.id)" title="删除">×</button>
                      </div>
                      <!-- 行内编辑：行为 -->
                      <template v-if="tlEditId===e.id && tlEditFd==='action'">
                        <input v-model="tlEditVal" class="tl-edit-inp" @blur="tlSaveEdit(e,'action')" @keydown.enter="tlSaveEdit(e,'action')" @keydown.escape="tlCancelEdit" />
                      </template>
                      <template v-else>
                        <p class="tl-action" @click="tlStartEdit(e,'action')">{{ e.action }}</p>
                      </template>
                    </div>
                  </div>
                </div>
                <div v-else class="tl-empty">
                  <div class="tl-empty-icon">⏳</div>
                  <p>时间线为空</p>
                  <small>输入人物名、时间和行为，自动按时间排序</small>
                </div>
              </div>
            </template>

            <!-- ════ 计分板（玩法优化版）════ -->
            <template v-if="activeTool === 'score'">
              <div class="sc-root">
                <!-- 玩法提示（可收起） -->
                <div class="sc-tip" @click="showScHelp = !showScHelp">
                  <span class="sc-tip-icon">💡</span>
                  <span class="sc-tip-text">计分板怎么用？</span>
                  <span class="sc-tip-arrow">{{ showScHelp ? '▲' : '▼' }}</span>
                </div>
                <Transition name="gn-overlay">
                  <div v-if="showScHelp" class="sc-tip-body">
                    <p>📊 <b>嫌疑计分板</b> — 跟踪每个角色的嫌疑程度</p>
                    <ul>
                      <li>发现线索指向某人 → <b>加分</b>（+1 或 +5）</li>
                      <li>有证据排除嫌疑 → <b>减分</b>（-1 或 -5）</li>
                      <li>分数越高嫌疑越大，<b>排名第一</b>的是头号嫌疑人</li>
                      <li>点击分数数字可 <b>直接输入</b> 自定义值</li>
                    </ul>
                  </div>
                </Transition>
                <!-- 统计栏 -->
                <div class="sc-stats">
                  <span class="sc-stat-item">👥 <b>{{ scList.length }}</b> 人</span>
                  <span class="sc-stat-item">📊 总分 <b>{{ scTotal }}</b></span>
                  <span class="sc-stat-item">📈 平均 <b>{{ scAvg }}</b></span>
                  <span v-if="scTopSuspicion" class="sc-stat-item sc-stat-warn">🔴 最高 <b>{{ scTopSuspicion }}</b></span>
                </div>
                <!-- 输入区 -->
                <div class="sc-form">
                  <div class="sc-input-wrap">
                    <input v-model="scInput" class="sc-inp" placeholder="输入角色名…" @keydown.enter="scAdd" />
                    <button class="sc-add-btn" :disabled="!scInput.trim() || !!scList.find(x=>x.name===scInput.trim())" @click="scAdd">＋ 添加</button>
                  </div>
                  <div class="sc-presets">
                    <button v-for="p in scPresets" :key="p" class="sc-preset-btn" @click="scAddPreset(p)">{{ p }}</button>
                  </div>
                </div>
                <!-- 列表 -->
                <div v-if="scList.length>0" class="sc-list">
                  <TransitionGroup name="sc-move" tag="div" class="sc-wrap">
                    <div v-for="(s,i) in scSorted" :key="s.name" class="sc-card" :class="{ 'sc-top': i===0 && s.score>0 }">
                      <div class="sc-rank-wrap">
                        <div :class="['sc-rank', i===0?'sc-rank-1':i===1?'sc-rank-2':i===2?'sc-rank-3':'sc-rank-n']">
                          {{ i===0?'🥇':i===1?'🥈':i===2?'🥉':i+1 }}
                        </div>
                        <div v-if="s.score>0" class="sc-rank-pct" :style="{background:scBarColor(s.score)}">{{ scPct(s.score) }}%</div>
                      </div>
                      <div class="sc-info">
                        <div class="sc-name-row">
                          <span class="sc-name">{{ s.name }}</span>
                          <span class="sc-level" :style="{color:scBarColor(s.score),background:scLevelBg(s.score)}">{{ scLevel(s.score) }}</span>
                        </div>
                        <div class="sc-bar"><div class="sc-fill" :style="{width:scPct(s.score)+'%',background:scBarColor(s.score)}"></div></div>
                      </div>
                      <!-- 分数（可点击编辑） -->
                      <template v-if="scEditName===s.name">
                        <input v-model="scEditVal" class="sc-edit-inp" @blur="scSaveEdit(s)" @keydown.enter="scSaveEdit(s)" @keydown.escape="scCancelEdit" ref="scEditRef" />
                      </template>
                      <template v-else>
                        <span class="sc-score" :style="{color:scBarColor(s.score)}" @click="scStartEdit(s)">{{ s.score }}</span>
                      </template>
                      <div class="sc-acts">
                        <button class="sc-btn" title="减5" @click="scChange(s.name,-5)">
                          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" width="11" height="11"><path d="M5 12h14"/></svg><span class="sc-btn-num">5</span>
                        </button>
                        <button class="sc-btn" title="减1" @click="scChange(s.name,-1)">
                          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" width="11" height="11"><path d="M5 12h14"/></svg>
                        </button>
                        <button class="sc-btn sc-btn-add" title="加1" @click="scChange(s.name,1)">
                          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" width="11" height="11"><path d="M12 5v14M5 12h14"/></svg>
                        </button>
                        <button class="sc-btn sc-btn-add5" title="加5" @click="scChange(s.name,5)">
                          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" width="11" height="11"><path d="M12 5v14M5 12h14"/></svg><span class="sc-btn-num">5</span>
                        </button>
                        <button class="sc-btn sc-btn-del" title="移除" @click="scDel(s.name)">
                          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" width="11" height="11"><path d="M3 6h18M19 6v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6m3 0V4a2 2 0 012-2h4a2 2 0 012 2v2"/></svg>
                        </button>
                      </div>
                    </div>
                  </TransitionGroup>
                  <div class="sc-footer">
                    <button class="sc-reset" @click="scReset">
                      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" width="13" height="13"><path d="M1 4v6h6M23 20v-6h-6"/><path d="M20.49 9A9 9 0 005.64 5.64L1 10m22 4l-4.64 4.36A9 9 0 013.51 15"/></svg>重置分数
                    </button>
                    <button class="sc-clear" @click="scClearAll">
                      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" width="13" height="13"><path d="M3 6h18M19 6v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6m3 0V4a2 2 0 012-2h4a2 2 0 012 2v2"/></svg>清空列表
                    </button>
                  </div>
                </div>
                <div v-else class="sc-empty">
                  <div class="sc-empty-icon">📊</div>
                  <p>还没有嫌疑人</p>
                  <small>添加角色后，用 +/- 累计嫌疑分数，排名越靠前嫌疑越大</small>
                </div>
              </div>
            </template>
          </div>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
import { ref, computed, watch, nextTick } from 'vue'

/* ================================================================
   类型
   ================================================================ */
interface Note { id: string; type: 'testimony' | 'doubt'; content: string; ts: number; pinned?: boolean }
interface Sticky { id: string; x: number; y: number; w: number; text: string; type: 'text'|'clue'|'char'; color: string }
interface WbLine { from: string; to: string; x1: number; y1: number; x2: number; y2: number; label: string }
interface TlEntry { id: string; character: string; time: string; action: string }

/* ================================================================
   常量
   ================================================================ */
const K = { note:'scriptMurderNotes', wb:'scriptMurderWB', tl:'scriptMurderTL', sc:'scriptMurderSC' }
const tools = [ { key:'note', emoji:'📋', label:'笔记' }, { key:'board', emoji:'🎨', label:'白板' }, { key:'timeline', emoji:'⏳', label:'时间线' }, { key:'score', emoji:'📊', label:'计分板' } ]
const noteTabs = [ { key:'all' as const, emoji:'📋', label:'全部' }, { key:'testimony' as const, emoji:'🗣️', label:'证词' }, { key:'doubt' as const, emoji:'❓', label:'疑点' } ]
const cc = ['#6366f1','#ef4444','#f59e0b','#10b981','#ec4899','#8b5cf6','#14b8a6','#f97316']
const scC = ['#fef3c7','#dbeafe','#d1fae5','#fce7f3','#e0e7ff','#f5f5f4']

/* ================================================================
   面板
   ================================================================ */
const showPanel = ref(false)
const activeTool = ref('note')
const descText = computed(() => ({ note:'记录证词与疑点', board:'自由拼贴推理元素', timeline:'梳理不在场证明', score:'标记各角色疑点' })[activeTool.value]||'')

/* ================================================================
   拖拽
   ================================================================ */
const panelPos = ref({ x: window.innerWidth - 640, y: 80 })
const panelStyle = computed(() => ({
  position: 'fixed' as const,
  left: `${panelPos.value.x}px`,
  top: `${panelPos.value.y}px`,
  zIndex: 100001,
}))
let dragData: { ox: number; oy: number } | null = null

const startDrag = (e: MouseEvent) => {
  if ((e.target as HTMLElement).closest('button')) return
  dragData = { ox: e.clientX - panelPos.value.x, oy: e.clientY - panelPos.value.y }
  document.addEventListener('mousemove', onDrag)
  document.addEventListener('mouseup', endDrag)
}
const onDrag = (e: MouseEvent) => {
  if (!dragData) return
  const mw = window.innerWidth - 60
  const mh = window.innerHeight - 60
  panelPos.value = {
    x: Math.max(0, Math.min(e.clientX - dragData.ox, mw)),
    y: Math.max(0, Math.min(e.clientY - dragData.oy, mh)),
  }
}
const endDrag = () => {
  dragData = null
  document.removeEventListener('mousemove', onDrag)
  document.removeEventListener('mouseup', endDrag)
  try { localStorage.setItem('gn_panel_pos', JSON.stringify(panelPos.value)) } catch {}
}
// 恢复上次位置
try {
  const p = localStorage.getItem('gn_panel_pos')
  if (p) { const o = JSON.parse(p); if (typeof o.x === 'number' && typeof o.y === 'number') panelPos.value = o }
} catch {}

/* ================================================================
   笔记
   ================================================================ */
const notes = ref<Note[]>([]); const noteSearch = ref(''); const activeNoteTab = ref<'all'|'testimony'|'doubt'>('all')
const noteInput = ref(''); const editingId = ref<string|null>(null); const editingContent = ref('')
const noteScrollRef = ref<HTMLElement|null>(null); const editRef = ref<HTMLElement|null>(null)

const filtered = computed(() => { let l=notes.value; if(activeNoteTab.value!=='all') l=l.filter(n=>n.type===activeNoteTab.value); if(noteSearch.value) {const q=noteSearch.value.toLowerCase(); l=l.filter(n=>n.content.toLowerCase().includes(q))}; return l })
const noteGroups = computed(() => { const p=filtered.value.filter(n=>n.pinned); const r=filtered.value.filter(n=>!n.pinned); const nw=new Date(), td=new Date(nw.getFullYear(),nw.getMonth(),nw.getDate()).getTime(), yd=td-86400000; const g:{label:string;items:Note[]}[]=[]; if(p.length) g.push({label:'📌 已置顶',items:p}); const t=r.filter(n=>n.ts>=td), y=r.filter(n=>n.ts>=yd&&n.ts<td), e=r.filter(n=>n.ts<yd); if(t.length) g.push({label:'今天',items:t}); if(y.length) g.push({label:'昨天',items:y}); if(e.length) g.push({label:'更早',items:e}); return g })
const noteCount=(t:string)=>t==='all'?notes.value.length:notes.value.filter(n=>n.type===t).length
const noteColor=(t:string)=>({testimony:'#10b981',doubt:'#ef4444'})[t]||'#888'
const noteEmoji=(t:string)=>({testimony:'🗣️',doubt:'❓'})[t]||'📝'
const noteLabel=(t:string)=>({testimony:'证词',doubt:'疑点'})[t]||t
const fmtTime=(ts:number)=>{const d=new Date(ts);return `${(d.getMonth()+1).toString().padStart(2,'0')}/${d.getDate().toString().padStart(2,'0')} ${d.getHours().toString().padStart(2,'0')}:${d.getMinutes().toString().padStart(2,'0')}`}
const totalAll = computed(()=>notes.value.length)

const addNote = () => { const c=noteInput.value.trim(); if(!c) return; const type=activeNoteTab.value!=='all'?activeNoteTab.value:'doubt' as const; notes.value.unshift({id:gid(),type,content:c,ts:Date.now(),pinned:false}); save(K.note,notes.value); noteInput.value=''; nextTick(()=>noteScrollRef.value?.scrollTo({top:0,behavior:'smooth'})) }
const onNoteKeydown=(e:KeyboardEvent)=>{if(e.key==='Enter'&&!e.shiftKey){e.preventDefault();addNote()}}
const startEdit=async(n:Note)=>{editingId.value=n.id;editingContent.value=n.content;await nextTick();editRef.value?.focus()}
const cancelEdit=()=>{editingId.value=null;editingContent.value=''}
const saveEdit=()=>{const c=editingContent.value.trim();if(!c||!editingId.value)return;const n=notes.value.find(x=>x.id===editingId.value);if(n){n.content=c;n.ts=Date.now();save(K.note,notes.value)};editingId.value=null;editingContent.value=''}
const delNote=(id:string)=>{notes.value=notes.value.filter(x=>x.id!==id);if(editingId.value===id)cancelEdit();save(K.note,notes.value)}
const togglePin=(id:string)=>{const n=notes.value.find(x=>x.id===id);if(n){n.pinned=!n.pinned;save(K.note,notes.value)}}

/* ================================================================
   白板（优化版）
   ================================================================ */
const wbStickies = ref<Sticky[]>([])
const wbLines = ref<WbLine[]>([])
const wbSelected = ref<string|null>(null)
const wbLineMode = ref(false)
const wbLineLabel = ref('关系')
const wbDragD = ref<{id:string;ox:number;oy:number}|null>(null)
const wbResizeD = ref<{id:string;ow:number;ox:number}|null>(null)
const wbRef = ref<HTMLElement|null>(null)
const showWbHelp = ref(false)
// 撤销栈：存 { stickies, lines } 快照
const wbHistory = ref<{s:Sticky[];l:WbLine[]}[]>([])
const MAX_HISTORY = 20

// 保存快照（用于撤销）
const wbSnapshot = () => {
  wbHistory.value.push({ s: JSON.parse(JSON.stringify(wbStickies.value)), l: JSON.parse(JSON.stringify(wbLines.value)) })
  if (wbHistory.value.length > MAX_HISTORY) wbHistory.value.shift()
  wbPersist()
}

// 添加便签
const addSticky = () => {
  const id = 's_'+Date.now()
  const types: Sticky['type'][] = ['text','clue','char']
  const n = wbStickies.value.length
  wbStickies.value.push({ id, x: 30+(n%3)*55, y: 20+(n%4)*35, w: 160, text: '双击编辑', type: types[n%3], color: scC[n%scC.length] })
  wbSnapshot()
}

// 删除便签
const wbDelSticky = (id: string) => {
  wbSnapshot()
  wbStickies.value = wbStickies.value.filter(x => x.id !== id)
  wbLines.value = wbLines.value.filter(x => x.from !== id && x.to !== id)
  if (wbSelected.value === id) wbSelected.value = null
}

// 点击便签（连线模式/选中）
const wbClickSticky = (s: Sticky) => {
  if (wbLineMode.value) {
    // 连线模式：点击同一个取消选中，点击不同的创建连线
    if (!wbSelected.value) { wbSelected.value = s.id; return }
    if (wbSelected.value === s.id) { wbSelected.value = null; return }
    const f = wbStickies.value.find(x=>x.id===wbSelected.value)
    const t = wbStickies.value.find(x=>x.id===s.id)
    if (f && t) {
      wbSnapshot()
      wbLines.value.push({ from:f.id, to:t.id, x1:f.x+f.w/2, y1:f.y+30, x2:t.x+t.w/2, y2:t.y+30, label:wbLineLabel.value })
    }
    wbSelected.value = null
    return
  }
  wbSelected.value = s.id
}

// 拖拽
const wbDragStart = (e: MouseEvent, s: Sticky) => {
  const el = (e.target as HTMLElement).closest('.wb-sticky')! as HTMLElement
  const r = el.getBoundingClientRect()
  wbDragD.value = { id: s.id, ox: e.clientX - r.left, oy: e.clientY - r.top }
  const mv = (ev: MouseEvent) => {
    if (!wbDragD.value) return
    const sz = wbRef.value; if (!sz) return
    const cr = sz.getBoundingClientRect()
    const ss = wbStickies.value.find(x=>x.id===wbDragD.value!.id)
    if (!ss) return
    ss.x = Math.max(0, Math.min(ev.clientX - cr.left - wbDragD.value.ox, cr.width - ss.w))
    ss.y = Math.max(0, Math.min(ev.clientY - cr.top - wbDragD.value.oy, cr.height - 80))
    wbUpdateLines()
  }
  const up = () => { wbDragD.value = null; wbPersist(); document.removeEventListener('mousemove',mv); document.removeEventListener('mouseup',up) }
  document.addEventListener('mousemove',mv); document.addEventListener('mouseup',up)
}

// 缩放
const wbResizeStart = (e: MouseEvent, s: Sticky) => {
  e.preventDefault(); e.stopPropagation()
  wbResizeD.value = { id: s.id, ow: s.w, ox: e.clientX }
  const mv = (ev: MouseEvent) => {
    if (!wbResizeD.value) return
    const ss = wbStickies.value.find(x=>x.id===wbResizeD.value!.id)
    if (!ss) return
    ss.w = Math.max(100, Math.min(wbResizeD.value.ow + (ev.clientX - wbResizeD.value.ox), 400))
    wbUpdateLines()
  }
  const up = () => { wbResizeD.value = null; wbSnapshot(); document.removeEventListener('mousemove',mv); document.removeEventListener('mouseup',up) }
  document.addEventListener('mousemove',mv); document.addEventListener('mouseup',up)
}

// 更新连线位置
const wbUpdateLines = () => {
  wbLines.value = wbLines.value.map(ln => {
    const f = wbStickies.value.find(x=>x.id===ln.from); const t = wbStickies.value.find(x=>x.id===ln.to)
    return f&&t ? { ...ln, x1: f.x+f.w/2, y1: f.y+30, x2: t.x+t.w/2, y2: t.y+30 } : ln
  })
}

// 编辑内容
const wbEditSticky = (s: Sticky, e: Event) => {
  s.text = (e.target as HTMLElement).innerText
  wbSnapshot()
}

// 双击画布添加
const wbCanvasDblclick = (e: MouseEvent) => {
  const t = e.target as HTMLElement
  if (t.closest('.wb-sticky')) return
  const el = wbRef.value; if (!el) return
  const r = el.getBoundingClientRect()
  wbStickies.value.push({ id:'s_'+Date.now(), x:e.clientX-r.left-80, y:e.clientY-r.top-30, w:160, text:'新线索', type:'clue', color:scC[wbStickies.value.length%scC.length] })
  wbSnapshot()
}

// 清空
const wbClear = () => { wbSnapshot(); wbStickies.value=[]; wbLines.value=[]; wbSelected.value=null }

// 切换颜色（循环）
const wbNextColor = (c:string) => { const i=scC.indexOf(c); return scC[(i+1)%scC.length] }
const wbCycleColor = (s:Sticky) => { s.color = wbNextColor(s.color); wbSnapshot() }

// 切换连线模式
const wbToggleLine = () => {
  wbLineMode.value = !wbLineMode.value
  if (!wbLineMode.value) wbSelected.value = null
}

// 取消连线选中
const wbCancelLine = () => {
  if (wbLineMode.value && wbSelected.value) {
    wbSelected.value = null
  }
}

// 点击图标切换便签类型
const wbCycleType = (s: Sticky) => {
  const types: Sticky['type'][] = ['text', 'clue', 'char']
  const i = types.indexOf(s.type)
  s.type = types[(i + 1) % types.length]
  wbSnapshot()
}

// 白板首次使用自动弹出教程
const wbTutorialShown = ref(false)
const wbShowFirstTutorial = () => {
  if (wbTutorialShown.value) return
  const done = localStorage.getItem('wb_tutorial_done')
  if (!done) {
    showWbHelp.value = true
    localStorage.setItem('wb_tutorial_done', '1')
  }
  wbTutorialShown.value = true
}

// 撤销
const wbUndo = () => {
  if (!wbHistory.value.length) return
  const prev = wbHistory.value.pop()!
  wbStickies.value = prev.s
  wbLines.value = prev.l
  wbSelected.value = null
  wbPersist()
}

// 键盘快捷键
const wbOnKeydown = (e: KeyboardEvent) => {
  if ((e.ctrlKey || e.metaKey) && e.key === 'z') { e.preventDefault(); wbUndo() }
  if (e.key === 'Escape') { wbCancelLine(); return }
  if (e.key === 'Delete' || e.key === 'Backspace') {
    if (wbSelected.value && !(e.target as HTMLElement).closest('.wb-sticky-body')) {
      wbDelSticky(wbSelected.value); wbSelected.value = null
    }
  }
}

const wbPersist = () => save(K.wb, { s:wbStickies.value, l:wbLines.value })

/* ================================================================
   时间线
   ================================================================ */
const tlEntries = ref<TlEntry[]>([]); const tlCharacter=ref(''); const tlTime=ref(''); const tlAction=ref('')
const tlCharacterList = computed(() => { const s=new Set(tlEntries.value.map(e=>e.character)); return [...s] })
const tlUniqueChars = computed(() => new Set(tlEntries.value.map(e=>e.character)).size)
const tlTimeRange = computed(() => {
  if (tlEntries.value.length < 2) return ''
  const times = [...tlEntries.value].map(e=>e.time).sort()
  return `${times[0]} ~ ${times[times.length-1]}`
})
const tlSorted = computed(() => [...tlEntries.value].sort((a,b)=>a.time.localeCompare(b.time)))
const tlColor=(c:string)=>{let h=0;for(let i=0;i<c.length;i++)h+=c.charCodeAt(i);return cc[h%cc.length]}
const tlAdd=()=>{const c=tlCharacter.value.trim();if(!c||!tlTime.value||!tlAction.value.trim())return;tlEntries.value.push({id:gid(),character:c,time:tlTime.value,action:tlAction.value.trim()});tlAction.value='';tlCharacter.value='';tlTime.value='';save(K.tl,tlEntries.value)}
const tlDel=(id:string)=>{tlEntries.value=tlEntries.value.filter(e=>e.id!==id);if(tlEditId.value===id)tlCancelEdit();save(K.tl,tlEntries.value)}
// 行内编辑
const tlEditId = ref<string|null>(null)
const tlEditFd = ref<'character'|'time'|'action'|null>(null)
const tlEditVal = ref('')
const tlEditRef = ref<HTMLElement|null>(null)
const tlStartEdit = async (e: TlEntry, fd: 'character'|'time'|'action') => {
  tlEditId.value = e.id; tlEditFd.value = fd; tlEditVal.value = e[fd]
  await nextTick(); tlEditRef.value?.focus()
}
const tlSaveEdit = (e: TlEntry, fd: 'character'|'time'|'action') => {
  const v = tlEditVal.value.trim()
  if (v) { (e as any)[fd] = v; save(K.tl, tlEntries.value) }
  tlEditId.value = null; tlEditFd.value = null; tlEditVal.value = ''
}
const tlCancelEdit = () => { tlEditId.value = null; tlEditFd.value = null; tlEditVal.value = '' }

/* ================================================================
   计分板
   ================================================================ */
const scList = ref<{name:string;score:number}[]>([]); const scInput=ref(''); const showScHelp = ref(false)
const scPresets = ['嫌疑人A','嫌疑人B','目击者','侦探']
const scSorted = computed(()=>[...scList.value].sort((a,b)=>b.score-a.score))
const scTotal = computed(()=>scList.value.reduce((s,x)=>s+x.score,0))
const scAvg = computed(()=>scList.value.length?Math.round(scTotal.value/scList.value.length*10)/10:'-')
const scMaxScore = computed(()=>Math.max(...scList.value.map(s=>s.score),1))
const scTopSuspicion = computed(() => {
  if (!scList.value.length) return ''
  const top = [...scList.value].sort((a,b)=>b.score-a.score)[0]
  return top.score > 0 ? top.name : ''
})
const scBarColor=(s:number)=>s>=15?'#ef4444':s>=10?'#f59e0b':s>=5?'#f97316':'#10b981'
const scLevel=(s:number)=>s>=15?'重大嫌疑':s>=10?'高度怀疑':s>=5?'中度怀疑':s>=1?'低度怀疑':'无嫌疑'
const scLevelBg=(s:number)=>s>=15?'#fef2f2':s>=10?'#fffbeb':s>=5?'#fff7ed':s>=1?'#f0fdf4':'#f5f5f5'
const scPct=(s:number)=>Math.round(s/scMaxScore.value*100)
const scAdd=()=>{const n=scInput.value.trim();if(!n||scList.value.find(x=>x.name===n))return;scList.value.push({name:n,score:0});scInput.value='';save(K.sc,scList.value)}
const scAddPreset=(p:string)=>{if(!scList.value.find(x=>x.name===p)){scList.value.push({name:p,score:0});save(K.sc,scList.value)}}
const scChange=(name:string,d:number)=>{const s=scList.value.find(x=>x.name===name);if(s){s.score=Math.max(0,s.score+d);save(K.sc,scList.value)}}
const scDel=(name:string)=>{scList.value=scList.value.filter(x=>x.name!==name);if(scEditName.value===name)scCancelEdit();save(K.sc,scList.value)}
const scReset=()=>{scList.value.forEach(s=>s.score=0);save(K.sc,scList.value)}
const scClearAll=()=>{scList.value=[];scEditName.value=null;save(K.sc,scList.value)}
// 分数行内编辑
const scEditName = ref<string|null>(null); const scEditVal = ref(''); const scEditRef = ref<HTMLElement|null>(null)
const scStartEdit = async (s: {name:string;score:number}) => { scEditName.value=s.name; scEditVal.value=String(s.score); await nextTick(); scEditRef.value?.focus() }
const scSaveEdit = (s: {name:string;score:number}) => { const v=parseInt(scEditVal.value); if(!isNaN(v)&&v>=0){s.score=v;save(K.sc,scList.value)}; scEditName.value=null }
const scCancelEdit = () => { scEditName.value = null }

/* ================================================================
   通用
   ================================================================ */
const gid=()=>Date.now().toString(36)+'_'+Math.random().toString(36).slice(2,5)
const save=(k:string,d:any)=>{try{localStorage.setItem(k,JSON.stringify(d))}catch{}}
const load=(k:string)=>{try{const r=localStorage.getItem(k);return r?JSON.parse(r):null}catch{return null}}

const handleExport = () => {
  let t=''
  if(activeTool.value==='note') t=notes.value.map(n=>`[${n.type}] ${fmtTime(n.ts)}\n${n.content}`).join('\n\n')
  else if(activeTool.value==='board') t='白板:\n'+wbStickies.value.map(s=>`  ${s.type}: ${s.text}`).join('\n')+'\n\n连线:\n'+wbLines.value.map(l=>`  ${l.from}→${l.to}(${l.label})`).join('\n')
  else if(activeTool.value==='timeline') t=tlSorted.value.map(e=>`${e.time} ${e.character}: ${e.action}`).join('\n')
  else t=scSorted.value.map(s=>`${s.name}: ${s.score}分`).join('\n')
  navigator.clipboard.writeText(t).catch(()=>{})
}

watch(showPanel, v => { if(v){noteReload();const w=load(K.wb);if(w){wbStickies.value=w.s||[];wbLines.value=w.l||[];wbHistory.value=[]};const t=load(K.tl);if(t)tlEntries.value=t;const s=load(K.sc);if(s)scList.value=s;if(activeTool.value==='board')wbShowFirstTutorial()} })
watch(activeTool, v => { if(v==='board') wbShowFirstTutorial() })
const noteReload=()=>{const r=load(K.note);if(r)notes.value=r}
noteReload()
</script>

<style scoped>
/* ============================================================
   悬浮球
   ============================================================ */
.gn-float{position:fixed;bottom:100px;right:24px;z-index:9995;width:50px;height:50px;border-radius:50%;display:flex;align-items:center;justify-content:center;cursor:pointer;user-select:none;background:#1a1a2e;box-shadow:0 4px 20px rgba(26,26,46,.35);transition:transform .3s cubic-bezier(.34,1.56,.64,1),box-shadow .3s}
.gn-float:hover{transform:scale(1.08) translateY(-2px);box-shadow:0 8px 28px rgba(26,26,46,.45)}
.gn-float:active{transform:scale(.92)}.gn-float-active{transform:scale(.92)!important}
.gn-float-ring{position:absolute;inset:-4px;border-radius:50%;border:1.5px solid rgba(99,102,241,.15);animation:f1 3s ease-in-out infinite}
.gn-float-ring2{position:absolute;inset:-8px;border-radius:50%;border:1px solid rgba(99,102,241,.08);animation:f2 3.5s ease-in-out infinite .5s}
@keyframes f1{0%,100%{transform:scale(1);opacity:1}50%{transform:scale(1.12);opacity:.3}}
@keyframes f2{0%,100%{transform:scale(1);opacity:.6}50%{transform:scale(1.18);opacity:.1}}
.gn-float-dot{position:absolute;top:11px;right:11px;width:6px;height:6px;border-radius:50%;background:#6366f1;animation:dot 2s ease-in-out infinite}
@keyframes dot{0%,100%{opacity:1}50%{opacity:.3}}
.gn-float-icon{position:relative;z-index:1;color:#fff;width:19px;height:19px}
.gn-badge{position:absolute;top:-3px;right:-3px;min-width:18px;height:18px;border-radius:9px;background:#ef4444;color:#fff;font-size:10px;font-weight:700;display:flex;align-items:center;justify-content:center;padding:0 4px;box-shadow:0 2px 6px rgba(239,68,68,.4);z-index:2}

/* ============================================================
   浮动窗口（无遮罩，可拖拽）
   ============================================================ */
.gn-wrapper{position:fixed;inset:0;z-index:99999;pointer-events:none}
.gn-backdrop{position:fixed;inset:0;pointer-events:auto}
.gn-panel{position:fixed;width:560px;height:min(80vh,680px);background:rgba(255,255,255,.97);border-radius:16px;box-shadow:0 8px 40px rgba(0,0,0,.18),0 0 0 1px rgba(255,255,255,.5);display:flex;flex-direction:column;overflow:hidden;animation:gnIn .25s cubic-bezier(.16,1,.3,1);user-select:none;pointer-events:auto}
@keyframes gnIn{from{opacity:0;transform:scale(.95)translateY(-8px)}to{opacity:1;transform:scale(1)translateY(0)}}
.gn-panel:active{transition:none}
.gn-glow{position:absolute;width:260px;height:120px;pointer-events:none;border-radius:50%;filter:blur(60px)}.gn-glow-tl{top:-60px;left:-60px;background:rgba(99,102,241,.07)}.gn-glow-br{bottom:-60px;right:-60px;background:rgba(239,68,68,.05)}
.gn-header{display:flex;align-items:center;justify-content:space-between;padding:16px 20px 0;flex-shrink:0;z-index:1;cursor:grab;user-select:none}
.gn-header:active{cursor:grabbing}
.gn-hd-left{display:flex;align-items:center;gap:10px;pointer-events:none}
.gn-hd-icon{width:34px;height:34px;border-radius:10px;background:linear-gradient(135deg,#1a1a2e,#2d2d4a);color:#fff;display:flex;align-items:center;justify-content:center;flex-shrink:0}
.gn-title{font-size:17px;font-weight:700;color:#1a1a2e;margin:0;line-height:1.3}
.gn-desc{font-size:12px;color:#b0b0b0}.gn-hd-right{display:flex;gap:4px}
.gn-hd-btn{width:32px;height:32px;border-radius:8px;border:none;background:transparent;color:#c0c0c0;cursor:pointer;display:flex;align-items:center;justify-content:center;transition:all .15s}
.gn-hd-btn:hover{background:#f0f0f8;color:#6366f1}
.gn-nav{display:flex;gap:3px;padding:12px 20px 0;flex-shrink:0;z-index:1}
.gn-nav-btn{position:relative;display:flex;align-items:center;gap:5px;padding:7px 13px;border-radius:9px;border:none;background:transparent;color:#888;cursor:pointer;font-size:13px;font-weight:500;transition:all .2s;font-family:inherit}
.gn-nav-btn:hover{background:#f5f5fa;color:#555}
.gn-nav-btn.active{background:#1a1a2e;color:#fff;box-shadow:0 2px 10px rgba(26,26,46,.15)}
.gn-nav-emoji{font-size:14px}.gn-nav-label{font-size:12.5px}
.gn-content{flex:1;overflow:hidden;display:flex;flex-direction:column;padding:10px 20px 16px}

/* ---- 笔记 ---- */
.gn-notes{display:flex;flex-direction:column;height:100%;overflow:hidden}
.gn-search{position:relative;flex-shrink:0;margin-bottom:10px}
.gn-search-icon{position:absolute;left:11px;top:50%;transform:translateY(-50%);color:#d0d0d0;pointer-events:none}
.gn-search-input{width:100%;height:35px;border:1.5px solid #eee;border-radius:9px;padding:0 32px 0 33px;font-size:13px;outline:none;background:#f8f9fc;transition:all .2s;font-family:inherit;box-sizing:border-box}
.gn-search-input:focus{border-color:#1a1a2e;background:#fff;box-shadow:0 0 0 3px rgba(26,26,46,.04)}
.gn-search-x{position:absolute;right:6px;top:50%;transform:translateY(-50%);width:22px;height:22px;border-radius:5px;border:none;background:transparent;color:#ccc;cursor:pointer;display:flex;align-items:center;justify-content:center}
.gn-search-x:hover{background:#f0f0f5;color:#888}
.gn-tags{display:flex;gap:5px;flex-shrink:0;margin-bottom:8px}
.gn-tag{display:flex;align-items:center;gap:4px;padding:5px 9px;border-radius:7px;border:1px solid transparent;background:transparent;cursor:pointer;font-size:12px;color:#999;transition:all .15s;font-family:inherit}
.gn-tag:hover{background:#f5f5fa;color:#666}.gn-tag.active{background:#fff;border-color:#e8e8f0;color:#1a1a2e;font-weight:600;box-shadow:0 1px 3px rgba(0,0,0,.02)}
.gn-tag-c{font-size:10px;padding:0 5px;border-radius:5px;background:rgba(0,0,0,.03);color:#bbb}.gn-tag.active .gn-tag-c{background:rgba(26,26,46,.05);color:#888}
.gn-composer{background:#f8f9fc;border:1.5px solid #eee;border-radius:11px;padding:10px 12px;flex-shrink:0;margin-bottom:8px;transition:all .2s}
.gn-composer:focus-within{border-color:#1a1a2e;background:#fff;box-shadow:0 0 0 3px rgba(26,26,46,.04)}
.gn-cmp-input{width:100%;border:none;background:transparent;resize:none;font-size:13px;line-height:1.6;color:#111;outline:none;font-family:inherit;min-height:30px}
.gn-cmp-input::placeholder{color:#ccc}.gn-cmp-ft{display:flex;align-items:center;gap:8px;margin-top:4px;padding-top:5px;border-top:1px solid #eee}
.gn-cmp-hint{font-size:10.5px;color:#d0d0d0;flex:1}.gn-cmp-count{font-size:10.5px;color:#ddd}
.gn-cmp-btn{padding:4px 11px;border:none;border-radius:6px;background:#d1d5db;color:#fff;font-size:11.5px;font-weight:600;cursor:pointer;transition:all .15s;font-family:inherit}
.gn-cmp-btn.active{background:#1a1a2e;box-shadow:0 2px 8px rgba(26,26,46,.2)}.gn-cmp-btn.active:hover{transform:translateY(-1px)}.gn-cmp-btn:disabled{cursor:not-allowed}
.gn-list{flex:1;overflow-y:auto;margin:0 -4px;padding:0 4px}.gn-note-wrap{display:flex;flex-direction:column;gap:3px}
.gn-grp-hd{display:flex;align-items:center;justify-content:space-between;padding:8px 2px 3px;margin-top:2px;font-size:12px;font-weight:600;color:#b0b0b0;letter-spacing:.3px}
.gn-grp-c{font-size:10px;color:#ddd}.gn-grp-hd:first-child{padding-top:2px;margin-top:0}
.gn-nt-card{display:flex;background:#fff;border:1px solid #f0f0f5;border-radius:9px;overflow:hidden;transition:all .2s}
.gn-nt-card:hover{border-color:#e0e0ee;box-shadow:0 2px 8px rgba(0,0,0,.03)}
.gn-nt-bar{width:3px;flex-shrink:0;background:var(--accent,#888)}.gn-nt-body{flex:1;padding:9px 11px;min-width:0}
.gn-nt-meta{display:flex;align-items:center;gap:6px;margin-bottom:3px}
.gn-nt-type{font-size:11px;font-weight:600;display:flex;align-items:center;gap:4px;color:#888}
.gn-nt-dot{width:6px;height:6px;border-radius:50%;display:inline-block}.gn-nt-time{font-size:10.5px;color:#ccc}.gn-nt-pin{font-size:10px}
.gn-nt-text{font-size:13px;line-height:1.7;color:#333;white-space:pre-wrap;word-break:break-word;cursor:default}
.gn-nt-editor{display:flex;flex-direction:column;gap:6px}
.gn-nt-edit{width:100%;border:1.5px solid #d0d5e0;border-radius:7px;padding:7px 9px;font-size:13px;line-height:1.6;resize:vertical;outline:none;font-family:inherit;box-sizing:border-box}
.gn-nt-edit:focus{border-color:#1a1a2e;box-shadow:0 0 0 2px rgba(26,26,46,.04)}.gn-nt-ea{display:flex;justify-content:flex-end;gap:6px}
.gn-ebtn{padding:4px 10px;border:none;border-radius:6px;font-size:11.5px;font-weight:500;cursor:pointer;transition:all .15s;font-family:inherit;background:#f3f4f6;color:#888}
.gn-ebtn:hover{background:#e5e7eb;color:#555}.gn-ebtn-primary{background:#1a1a2e;color:#fff}
.gn-ebtn-primary:hover{transform:translateY(-1px);box-shadow:0 2px 8px rgba(26,26,46,.2)}.gn-ebtn-primary:disabled{opacity:.4;cursor:not-allowed;transform:none;box-shadow:none}
.gn-nt-tools{display:flex;gap:2px;margin-top:3px;padding-top:3px;border-top:1px solid #f5f5fa;opacity:0;transition:opacity .15s}
.gn-nt-card:hover .gn-nt-tools{opacity:1}
.gn-nt-tbtn{width:24px;height:24px;border-radius:5px;border:none;background:transparent;color:#ccc;cursor:pointer;display:flex;align-items:center;justify-content:center;transition:all .12s}
.gn-nt-tbtn:hover{background:#f3f4f6;color:#6366f1}.gn-nt-tbtn.active{color:#f59e0b}.gn-nt-tbtn-d:hover{background:#fef2f2;color:#ef4444}
.gn-empty{display:flex;flex-direction:column;align-items:center;justify-content:center;gap:8px;padding:40px 20px;color:#d0d0d0;font-size:13px;font-weight:500}

/* ============================================================
   白板
   ============================================================ */
.wb-root{display:flex;flex-direction:column;height:100%;overflow:hidden}
.wb-tbar{display:flex;gap:4px;padding:6px 8px;background:#f8f9fc;border-radius:9px;flex-shrink:0;align-items:center;flex-wrap:wrap}
.wb-tbtn{display:flex;align-items:center;gap:4px;padding:5px 9px;border:none;border-radius:6px;background:#fff;border:1px solid #eee;color:#555;font-size:12px;font-weight:500;cursor:pointer;transition:all .12s;font-family:inherit}
.wb-tbtn:hover{border-color:#1a1a2e;color:#1a1a2e}.wb-tbtn:disabled{opacity:.3;cursor:not-allowed}
.wb-tbtn-d:hover{border-color:#ef4444;color:#ef4444}.wb-sep{width:1px;height:18px;background:#eee;margin:0 2px}
.wb-toggle{display:flex;align-items:center;gap:5px;padding:5px 8px;border-radius:6px;background:#fff;border:1px solid #eee;font-size:12px;color:#888;cursor:pointer;transition:all .12s;user-select:none}
.wb-toggle.on{border-color:#6366f1;color:#6366f1;background:#f0f0ff}.wb-toggle input{display:none}
.wb-toggle-slider{width:16px;height:10px;border-radius:5px;background:#ddd;position:relative;transition:all .2s}
.wb-toggle.on .wb-toggle-slider{background:#6366f1}
.wb-toggle-slider::after{content:'';position:absolute;left:2px;top:1px;width:8px;height:8px;border-radius:50%;background:#fff;transition:all .15s}
.wb-toggle.on .wb-toggle-slider::after{left:6px}
.wb-sel{padding:4px 7px;border-radius:6px;border:1px solid #eee;font-size:11.5px;outline:none;background:#fff;font-family:inherit;color:#555;cursor:pointer}
.wb-sel:disabled{opacity:.4;cursor:not-allowed}
.wb-toggle-label{font-size:11.5px;font-weight:500;user-select:none}
.wb-line-group{display:flex;align-items:center;gap:6px;animation:lgIn .2s ease}
@keyframes lgIn{from{opacity:0;transform:translateX(-4px)}to{opacity:1;transform:translateX(0)}}
.wb-line-status{font-size:10.5px;color:#999;white-space:nowrap;padding:2px 8px;background:#f0f0ff;border-radius:4px;color:#6366f1}
.wb-canvas{flex:1;position:relative;background:#fafbfc;border-radius:9px;margin-top:6px;overflow:hidden;border:1px solid #f0f0f5;min-height:280px;outline:none}
.wb-canvas:focus{box-shadow:0 0 0 1px #1a1a2e}
.wb-svg{position:absolute;inset:0;width:100%;height:100%;pointer-events:none;z-index:1}
.wb-line{stroke:#6366f1;stroke-width:2;stroke-dasharray:5 3}.wb-line-red{stroke:#ef4444;stroke-dasharray:4 4}
.wb-sticky{position:absolute;z-index:2;min-height:56px;border-radius:9px;padding:5px 8px;cursor:grab;box-shadow:0 2px 8px rgba(0,0,0,.06);transition:box-shadow .2s;font-size:12.5px;line-height:1.5}
.wb-sticky:hover{box-shadow:0 4px 14px rgba(0,0,0,.1)}
.wb-sticky.selected{box-shadow:0 0 0 2px #1a1a2e,0 4px 14px rgba(0,0,0,.12)!important;z-index:3}
.wb-sticky.selected::after{content:'';position:absolute;inset:-3px;border-radius:11px;border:2px solid #6366f1;opacity:.5;animation:wbPulse 1.2s ease-in-out infinite;pointer-events:none}
@keyframes wbPulse{0%,100%{opacity:.3;transform:scale(1)}50%{opacity:.6;transform:scale(1.03)}}
.wb-sticky-hd{display:flex;align-items:center;gap:4px;margin-bottom:2px;padding-right:18px}
.wb-sticky-icon{font-size:11px}.wb-sticky-idx{font-size:9px;font-weight:700;color:rgba(0,0,0,.2)}
.wb-sticky-del{position:absolute;top:3px;right:4px;width:18px;height:18px;border-radius:50%;border:none;background:rgba(0,0,0,.06);color:#999;cursor:pointer;display:flex;align-items:center;justify-content:center;font-size:14px;opacity:0;transition:opacity .15s;line-height:1}
.wb-sticky:hover .wb-sticky-del{opacity:1}.wb-sticky-del:hover{background:rgba(239,68,68,.15);color:#ef4444}
.wb-sticky-body{outline:none;min-height:18px;word-break:break-word;color:#333}
.wb-sticky-ft{display:flex;align-items:center;justify-content:space-between;margin-top:4px;opacity:0;transition:opacity .15s}
.wb-sticky:hover .wb-sticky-ft{opacity:1}
.wb-color-dot{width:14px;height:14px;border-radius:50%;border:1.5px solid rgba(0,0,0,.08);cursor:pointer;transition:all .15s;flex-shrink:0}
.wb-color-dot:hover{transform:scale(1.25)}
.wb-resize-handle{width:18px;height:14px;cursor:se-resize;display:flex;align-items:center;justify-content:center;border-radius:3px;transition:background .15s}
.wb-resize-handle:hover{background:rgba(0,0,0,.06)}
.wb-resize-handle svg{width:10px;height:10px}
.wb-empty{position:absolute;top:50%;left:50%;transform:translate(-50%,-50%);text-align:center;color:#ccc;pointer-events:auto;animation:wbf 2.5s ease-in-out infinite alternate}
@keyframes wbf{from{transform:translate(-50%,-50%) translateY(0)}to{transform:translate(-50%,-50%) translateY(-3px)}}
.wb-empty-icon{font-size:36px;margin-bottom:8px}
.wb-empty-p1{font-size:14px;font-weight:600;color:#999;margin:0 0 4px}
.wb-empty-p2{font-size:12px;color:#ccc;margin:0 0 10px}
.wb-empty-hints{display:flex;gap:8px;justify-content:center;flex-wrap:wrap}
.wb-empty-hints span{font-size:10.5px;color:#ddd;background:#f5f5fa;padding:3px 8px;border-radius:5px;border:1px solid #eee}

/* 白板引导气泡 */
.wb-help-overlay{position:absolute;inset:0;z-index:10;background:rgba(10,10,20,.45);backdrop-filter:blur(4px);display:flex;align-items:center;justify-content:center;animation:fi .2s ease}
@keyframes fi{from{opacity:0}to{opacity:1}}
.wb-help-box{background:#fff;border-radius:14px;padding:24px 28px;max-width:380px;width:90%;box-shadow:0 16px 48px rgba(0,0,0,.15);position:relative}
.wb-help-close{position:absolute;top:10px;right:12px;width:24px;height:24px;border-radius:50%;border:none;background:transparent;color:#aaa;font-size:20px;cursor:pointer;display:flex;align-items:center;justify-content:center}
.wb-help-close:hover{background:#f0f0f5;color:#555}
.wb-help-box h3{font-size:16px;font-weight:700;color:#1a1a2e;margin:0 0 12px}
.wb-help-box ul{list-style:none;margin:0;padding:0;display:flex;flex-direction:column;gap:6px}
.wb-help-box li{font-size:13px;color:#555;line-height:1.6;padding-left:0}
.wb-help-box li b{color:#1a1a2e}
.wb-help-btn{display:block;margin:16px auto 0;padding:7px 28px;border:none;border-radius:8px;background:#1a1a2e;color:#fff;font-size:13px;font-weight:600;cursor:pointer;transition:all .15s;font-family:inherit}
.wb-help-btn:hover{transform:translateY(-1px);box-shadow:0 2px 10px rgba(26,26,46,.2)}

/* 时间线 */
.tl-root{display:flex;flex-direction:column;height:100%;overflow:hidden}
.tl-stats{display:flex;gap:10px;flex-shrink:0;padding:0 0 8px;flex-wrap:wrap}
.tl-stat-item{font-size:11.5px;color:#999;background:#f5f5fa;padding:3px 10px;border-radius:6px}
.tl-stat-item b{color:#1a1a2e;font-weight:700}
.tl-form{display:flex;gap:5px;flex-shrink:0;padding-bottom:8px}
.tl-inp{flex:1;min-width:60px;height:34px;border:1.5px solid #eee;border-radius:8px;padding:0 9px;font-size:13px;outline:none;background:#f8f9fc;font-family:inherit;transition:border-color .2s;box-sizing:border-box}
.tl-inp:focus{border-color:#1a1a2e;background:#fff;box-shadow:0 0 0 3px rgba(26,26,46,.04)}
.tl-inp-f{flex:2;min-width:100px}
.tl-add{height:34px;width:34px;border:none;border-radius:8px;background:#1a1a2e;color:#fff;font-size:18px;font-weight:600;cursor:pointer;transition:all .15s;display:flex;align-items:center;justify-content:center;flex-shrink:0}
.tl-add:hover{transform:translateY(-1px);box-shadow:0 2px 8px rgba(26,26,46,.2)}.tl-add:disabled{opacity:.3;cursor:not-allowed;transform:none}
.tl-list{flex:1;overflow-y:auto;padding:4px 0}
.tl-item{display:flex;gap:10px;position:relative;min-height:50px;padding-left:4px}
.tl-left{display:flex;flex-direction:column;align-items:center;width:16px;flex-shrink:0}
.tl-dot{width:10px;height:10px;border-radius:50%;margin-top:6px;z-index:1;border:2px solid #fff;box-shadow:0 0 0 1.5px #eee;transition:transform .2s}
.tl-item:hover .tl-dot{transform:scale(1.4)}
.tl-line{width:2px;flex:1;background:#eee;margin:2px 0}
.tl-card{flex:1;background:#fff;border:1px solid #f0f0f5;border-radius:8px;border-left:3px solid;padding:7px 10px;margin-bottom:6px;transition:all .2s}
.tl-card:hover{border-color:#e0e0ee;box-shadow:0 2px 8px rgba(0,0,0,.03)}
.tl-card-hd{display:flex;align-items:center;gap:6px;margin-bottom:2px;flex-wrap:wrap}
.tl-char{font-size:12px;font-weight:700;cursor:pointer;border-bottom:1px dashed transparent;transition:border-color .15s}
.tl-char:hover{border-bottom-color:currentColor}
.tl-time{font-size:11px;color:#999;cursor:pointer;border-bottom:1px dashed transparent}
.tl-time:hover{border-bottom-color:#ccc}
.tl-del{margin-left:auto;width:18px;height:18px;border-radius:5px;border:none;background:transparent;color:#ccc;cursor:pointer;display:flex;align-items:center;justify-content:center;font-size:14px;transition:all .12s}
.tl-del:hover{background:#fef2f2;color:#ef4444}
.tl-action{font-size:12.5px;color:#555;margin:0;line-height:1.6;cursor:pointer;border-bottom:1px dashed transparent;transition:border-color .15s}
.tl-action:hover{border-bottom-color:#ccc}
/* 行内编辑输入框 */
.tl-edit-inp{font-size:12px;padding:2px 6px;border:1.5px solid #6366f1;border-radius:5px;outline:none;background:#fff;font-family:inherit;width:auto;min-width:60px;max-width:200px;box-shadow:0 0 0 2px rgba(99,102,241,.1)}
.tl-edit-sm{min-width:50px;max-width:80px}
/* 空状态 */
.tl-empty{display:flex;flex-direction:column;align-items:center;justify-content:center;padding:36px 20px;color:#ccc;animation:tle 2s ease-in-out infinite alternate}
@keyframes tle{from{transform:translateY(0)}to{transform:translateY(-3px)}}
.tl-empty-icon{font-size:32px;margin-bottom:6px}.tl-empty p{font-size:13.5px;font-weight:500;margin:0 0 2px}
.tl-empty small{font-size:11px;color:#ddd}

/* ============================================================
   计分板
   ============================================================ */
.sc-root{display:flex;flex-direction:column;height:100%;overflow:hidden}
.sc-stats{display:flex;gap:10px;flex-shrink:0;padding:0 0 8px;flex-wrap:wrap}
.sc-stat-item{font-size:11.5px;color:#999;background:#f5f5fa;padding:3px 10px;border-radius:6px}
.sc-stat-item b{color:#1a1a2e;font-weight:700}
.sc-form{flex-shrink:0;padding-bottom:8px;display:flex;flex-direction:column;gap:6px}
.sc-input-wrap{display:flex;gap:5px}
.sc-inp{flex:1;height:34px;border:1.5px solid #eee;border-radius:8px;padding:0 9px;font-size:13px;outline:none;background:#f8f9fc;font-family:inherit;transition:border-color .2s;box-sizing:border-box}
.sc-inp:focus{border-color:#1a1a2e;background:#fff;box-shadow:0 0 0 3px rgba(26,26,46,.04)}
.sc-add-btn{height:34px;padding:0 12px;border:none;border-radius:8px;background:#1a1a2e;color:#fff;font-size:12.5px;font-weight:600;cursor:pointer;transition:all .15s;font-family:inherit;white-space:nowrap;flex-shrink:0}
.sc-add-btn:hover{transform:translateY(-1px);box-shadow:0 2px 8px rgba(26,26,46,.2)}
.sc-add-btn:disabled{opacity:.3;cursor:not-allowed;transform:none;box-shadow:none}
.sc-presets{display:flex;gap:4px;flex-wrap:wrap}
.sc-preset-btn{padding:3px 9px;border-radius:6px;border:1px solid #eee;background:#fff;font-size:11.5px;color:#888;cursor:pointer;transition:all .12s;font-family:inherit}
.sc-preset-btn:hover{border-color:#1a1a2e;color:#1a1a2e;background:#f8f9fc}
.sc-list{flex:1;overflow-y:auto;padding:2px 0}
.sc-wrap{display:flex;flex-direction:column;gap:5px}
.sc-card{display:flex;align-items:center;gap:8px;padding:8px 10px;background:#fff;border:1px solid #f0f0f5;border-radius:9px;transition:all .2s}
.sc-card:hover{border-color:#e0e0ee;box-shadow:0 2px 8px rgba(0,0,0,.03)}
.sc-card.sc-top{background:linear-gradient(135deg,#fefce8,#fef3c7);border-color:#fde68a}
.sc-rank-wrap{display:flex;flex-direction:column;align-items:center;gap:2px;min-width:36px;flex-shrink:0}
.sc-rank{font-size:16px;font-weight:800;display:flex;align-items:center;justify-content:center;width:30px;height:30px;border-radius:7px;color:#fff}
.sc-rank-1{background:linear-gradient(135deg,#f59e0b,#ef4444);box-shadow:0 2px 6px rgba(245,158,11,.2)}
.sc-rank-2{background:linear-gradient(135deg,#9ca3af,#6b7280);box-shadow:0 2px 6px rgba(156,163,175,.2)}
.sc-rank-3{background:linear-gradient(135deg,#d97706,#92400e);box-shadow:0 2px 6px rgba(217,119,6,.2)}
.sc-rank-n{background:transparent;color:#ccc;font-size:13px;font-weight:700}
.sc-rank-pct{font-size:8.5px;color:#fff;padding:1px 5px;border-radius:4px;font-weight:600;line-height:1.4}
.sc-info{flex:1;min-width:0}
.sc-name{font-size:13px;font-weight:600;color:#1a1a2e;display:block;margin-bottom:3px}
.sc-bar{height:5px;border-radius:3px;background:#f0f0f5;overflow:hidden}
.sc-fill{height:100%;border-radius:3px;transition:width .35s cubic-bezier(.34,1.56,.64,1)}
.sc-score{font-size:16px;font-weight:800;min-width:32px;text-align:center;font-variant-numeric:tabular-nums;cursor:pointer;padding:2px 4px;border-radius:5px;transition:background .15s;user-select:none}
.sc-score:hover{background:rgba(0,0,0,.04)}
.sc-edit-inp{width:44px;font-size:14px;font-weight:700;padding:2px 4px;border:1.5px solid #6366f1;border-radius:5px;outline:none;background:#fff;font-family:inherit;text-align:center;box-shadow:0 0 0 2px rgba(99,102,241,.1)}
.sc-acts{display:flex;gap:2px;flex-shrink:0;opacity:0;transition:opacity .15s}
.sc-card:hover .sc-acts{opacity:1}
.sc-btn{width:26px;height:26px;border-radius:6px;border:1px solid transparent;background:#f3f4f6;color:#888;cursor:pointer;display:flex;align-items:center;justify-content:center;transition:all .12s;gap:1px}
.sc-btn:hover{background:#e5e7eb;color:#555;border-color:#e0e0e8}
.sc-btn-add:hover{background:#ecfdf5;color:#10b981;border-color:#a7f3d0}
.sc-btn-add5:hover{background:#ecfdf5;color:#10b981;border-color:#a7f3d0}
.sc-btn-del:hover{background:#fef2f2;color:#ef4444;border-color:#fecaca}
.sc-btn-num{font-size:8px;font-weight:700}
.sc-reset{display:flex;align-items:center;justify-content:center;gap:5px;padding:7px 14px;border:1px dashed #e0e0e8;border-radius:8px;background:transparent;color:#b0b0b0;font-size:12px;cursor:pointer;transition:all .15s;font-family:inherit;flex:1}
.sc-reset:hover{border-color:#ccc;color:#888;background:#fafbfc}
.sc-clear{display:flex;align-items:center;justify-content:center;gap:5px;padding:7px 14px;border:1px dashed #e0e0e8;border-radius:8px;background:transparent;color:#fca5a5;font-size:12px;cursor:pointer;transition:all .15s;font-family:inherit;flex:1}
.sc-clear:hover{border-color:#fecaca;color:#ef4444;background:#fef2f2}
.sc-footer{display:flex;gap:6px;flex-shrink:0;padding-top:6px}
/* 计分板玩法提示 */
.sc-tip{display:flex;align-items:center;gap:6px;padding:6px 10px;background:#f0f0ff;border-radius:8px;cursor:pointer;flex-shrink:0;margin-bottom:6px;border:1px solid #e0e0ff;transition:background .15s}
.sc-tip:hover{background:#e8e8ff}
.sc-tip-icon{font-size:13px;line-height:1}.sc-tip-text{font-size:12px;color:#6366f1;font-weight:500;flex:1}
.sc-tip-arrow{font-size:9px;color:#a5b4fc}
.sc-tip-body{font-size:12px;color:#555;background:#fafafa;border-radius:8px;padding:10px 14px;margin:-2px 0 8px;border:1px solid #f0f0f5;flex-shrink:0}
.sc-tip-body p{margin:0 0 6px;font-size:12.5px}.sc-tip-body ul{margin:0;padding-left:18px;display:flex;flex-direction:column;gap:3px}
.sc-tip-body li{font-size:12px;line-height:1.6;color:#666}
.sc-name-row{display:flex;align-items:center;gap:6px;margin-bottom:3px}
.sc-level{font-size:10px;font-weight:600;padding:1px 7px;border-radius:4px;line-height:1.6}
.sc-stat-warn{background:#fef2f2!important;color:#ef4444!important}
.sc-stat-warn b{color:#dc2626!important}
.sc-empty{display:flex;flex-direction:column;align-items:center;justify-content:center;padding:36px 20px;color:#ccc;animation:sce2 2s ease-in-out infinite alternate}
@keyframes sce2{from{transform:translateY(0)}to{transform:translateY(-3px)}}
.sc-empty-icon{font-size:32px;margin-bottom:6px}.sc-empty p{font-size:13.5px;font-weight:500;margin:0 0 2px}
.sc-empty small{font-size:11px;color:#ddd}

/* ============================================================
   动画
   ============================================================ */
.gn-overlay-enter-active{animation:oee .25s ease}.gn-overlay-leave-active{animation:oel .2s ease}
@keyframes oee{from{opacity:0}to{opacity:1}}@keyframes oel{from{opacity:1}to{opacity:0}}

/* gn-n-* TransitionGroup for notes */
.gn-n-enter-active{animation:nte .25s cubic-bezier(.16,1,.3,1)}.gn-n-leave-active{animation:ntl .2s ease}
.gn-n-move{transition:transform .25s ease}
@keyframes nte{from{opacity:0;transform:translateY(8px)scale(.97)}to{opacity:1;transform:translateY(0)scale(1)}}
@keyframes ntl{from{opacity:1;transform:scale(1)}to{opacity:0;transform:scale(.94)}}

/* sc-move-* TransitionGroup for scoreboard */
.sc-move-enter-active{animation:sce .25s cubic-bezier(.16,1,.3,1)}.sc-move-leave-active{animation:scl .2s ease;position:absolute}
.sc-move-move{transition:transform .25s ease}
@keyframes sce{from{opacity:0;transform:translateX(-10px)scale(.96)}to{opacity:1;transform:translateX(0)scale(1)}}
@keyframes scl{from{opacity:1;transform:scale(1)}to{opacity:0;transform:scale(.9)}}

/* ============================================================
   滚动条
   ============================================================ */
.gn-list::-webkit-scrollbar,.tl-list::-webkit-scrollbar,.sc-list::-webkit-scrollbar{width:4px}
.gn-list::-webkit-scrollbar-track,.tl-list::-webkit-scrollbar-track,.sc-list::-webkit-scrollbar-track{background:transparent}
.gn-list::-webkit-scrollbar-thumb,.tl-list::-webkit-scrollbar-thumb,.sc-list::-webkit-scrollbar-thumb{background:#e5e7eb;border-radius:3px}
.gn-list::-webkit-scrollbar-thumb:hover,.tl-list::-webkit-scrollbar-thumb:hover,.sc-list::-webkit-scrollbar-thumb:hover{background:#d1d5db}

/* ============================================================
   响应式
   ============================================================ */
@media(max-width:640px){
  .gn-wrapper{pointer-events:none}
  .gn-panel{width:calc(100vw - 16px)!important;height:90vh!important;left:8px!important;border-radius:14px}
  .gn-nav{gap:2px}.gn-nav-btn{padding:5px 8px;font-size:11.5px}.gn-nav-label{display:none}
  .wb-tbar{gap:2px;padding:4px 5px}.wb-tbtn{padding:3px 6px;font-size:11px}
  .wb-sel{font-size:10.5px;padding:2px 5px;max-width:60px}
  .wb-help-box{padding:16px 16px;max-width:95%}.wb-help-box h3{font-size:14px}.wb-help-box li{font-size:12px}
  .tl-form{flex-wrap:wrap}.tl-inp{min-width:50px;font-size:12px;height:30px}.tl-add{height:30px;width:30px;font-size:16px}
  .tl-stats{gap:6px}.tl-stat-item{font-size:10.5px;padding:2px 8px}
  .tl-edit-inp{font-size:11px;min-width:50px}
  .sc-card{padding:6px 8px}.sc-score{font-size:13px;min-width:26px}.sc-name{font-size:12px}
  .sc-stat-item{font-size:10.5px;padding:2px 8px}.sc-rank{width:26px;height:26px;font-size:14px}
  .sc-acts{opacity:1}.sc-btn{width:24px;height:24px}
  .gn-hd-btn{width:28px;height:28px}
}
@media(max-width:400px){
  .wb-sticky{font-size:11px;min-height:44px;padding:3px 6px}
  .wb-sticky-hd{gap:2px}.wb-sticky-icon{font-size:10px}
  .wb-resize-handle{width:14px;height:12px}.wb-color-dot{width:12px;height:12px}
  .gn-title{font-size:15px}
}
</style>