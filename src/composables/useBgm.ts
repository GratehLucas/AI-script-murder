// src/composables/useBgm.ts
import { ref } from 'vue'
import { getStageBgmList, type StageBgm } from '@/api/bgm'
import wsService from '@/services/websocket'

export function useBgm() {
  const bgmList = ref<StageBgm[]>([])
  const currentBgm = ref<StageBgm | null>(null)
  const playing = ref(false)
  const bgmEnabled = ref(true)
  let _audio: HTMLAudioElement | null = null

  function setAudioEl(el: HTMLAudioElement) {
    _audio = el
  }

  /** 播放/暂停 — 同键切换 */
  function togglePlay() {
    if (!_audio || !currentBgm.value) return
    if (playing.value) {
      _audio.pause()
      playing.value = false
    } else {
      _audio.play().catch(() => {})
      playing.value = true
    }
  }

  /** 停止 */
  function stopBgm() {
    if (_audio) {
      _audio.pause()
      _audio.currentTime = 0
    }
    playing.value = false
  }

  /** 开启/关闭BGM — 同键切换 */
  function toggleEnabled() {
    bgmEnabled.value = !bgmEnabled.value
    if (!bgmEnabled.value) {
      _audio?.pause()
      playing.value = false
    } else if (currentBgm.value && _audio) {
      _audio.src = currentBgm.value.bgmUrl
      _audio.play().catch(() => {})
      playing.value = true
    }
  }

  /** 加载某幕BGM，自动播放第一首 */
  async function loadStageBgm(stageId: number) {
    if (!bgmEnabled.value) return
    try {
      const res = await getStageBgmList(stageId)
      if (res.code === 200 && res.data?.length) {
        bgmList.value = res.data
        currentBgm.value = res.data[0]
        if (_audio) {
          _audio.src = res.data[0].bgmUrl
          _audio.play().catch(() => {})
          playing.value = true
        }
      } else {
        bgmList.value = []
        currentBgm.value = null
      }
    } catch { }
  }

  function playBgm(bgm: StageBgm) {
    currentBgm.value = bgm
    if (_audio) {
      _audio.src = bgm.bgmUrl
      _audio.play().catch(() => {})
      playing.value = true
    }
  }

  function handleBgmControl(data: { action: string; bgmUrl?: string }) {
    if (!bgmEnabled.value) return
    const { action, bgmUrl } = data
    if (bgmUrl && (action === 'play' || action === 'resume')) {
      if (_audio) {
        _audio.src = bgmUrl
        _audio.play().catch(() => {})
        playing.value = true
      }
    } else if (action === 'pause') {
      _audio?.pause()
      playing.value = false
    } else if (action === 'stop') {
      if (_audio) { _audio.pause(); _audio.currentTime = 0 }
      playing.value = false
    }
  }

  function bindWs() { wsService.on('bgm_control', handleBgmControl) }
  function unbindWs() { wsService.off('bgm_control', handleBgmControl) }

  return {
    bgmList, currentBgm, playing, bgmEnabled,
    setAudioEl, togglePlay, stopBgm, toggleEnabled,
    loadStageBgm, playBgm, bindWs, unbindWs
  }
}