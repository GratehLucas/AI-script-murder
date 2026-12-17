// src/api/bgm.ts
import request from './request'

export interface StageBgm {
  bgmId: number
  stageId: number
  scriptId: number
  bgmUrl: string
  bgmName: string
  sortOrder: number
  createTime: string
}

export interface RoomState {
  roomId: string
  scriptId: number
  currentAct: number
  bgmPlaying: number
}

export const uploadBgm = (file: File, scriptId: number, stageId: number, bgmName: string) => {
  const fd = new FormData()
  fd.append('file', file)
  fd.append('scriptId', String(scriptId))
  fd.append('stageId', String(stageId))
  fd.append('bgmName', bgmName)
  fd.append('sortOrder', '1')
  return request.post<StageBgm>('/file/uploadBgm', fd, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export const getStageBgmList = (stageId: number) => {
  return request.get<StageBgm[]>(`/file/list/${stageId}`)
}

export const deleteBgm = (bgmId: number) => {
  return request.delete(`/file/bgm/${bgmId}`)
}

export const getRoomState = (roomId: string) => {
  return request.get<RoomState>(`/dm/room/state?roomId=${roomId}`)
}

export const getBgmByAct = (scriptId: number, stageNo: number) => {
  return request.get<StageBgm[]>(`/file/bgm/by-act?scriptId=${scriptId}&stageNo=${stageNo}`)
}

export const getScriptBgmList = (scriptId: number) => {
  return request.get<StageBgm[]>(`/file/list/script/${scriptId}`)
}

export const updateBgmStage = (bgmId: number, newStageId: number) => {
  return request.put(`/file/bgm/updateStage?bgmId=${bgmId}&newStageId=${newStageId}`)
}