import request from './request'
import type {
  R,
  QuestionAddReq,
  AnswerSubmitReq,
  QuestionDetailVO,
  AnswerResultVO
} from './questionType'

export const gameQuestionApi = {
  /**
   * 玩家根据剧本+角色查询题目
   */
  getQuestionByRole: (scriptId: number, roleId: number): Promise<R<QuestionDetailVO[]>> => {
    return request({
      url: `/game/question/${scriptId}/${roleId}`,
      method: 'GET'
    })
  },

  /**
   * 后台新增题目
   */
  addQuestion: (data: QuestionAddReq): Promise<R<QuestionDetailVO>> => {
    return request({
      url: '/game/question/add',
      method: 'POST',
      data
    })
  },

  /**
   * 提交答题（增加 roomId 参数）
   */
  submitAnswer: (
    scriptId: number,
    roleId: number,
    data: AnswerSubmitReq,
    roomId: string  // 新增参数
  ): Promise<R<AnswerResultVO>> => {
    return request({
      url: `/game/question/answer/submit/${scriptId}/${roleId}`,
      method: 'POST',
      params: { roomId },  //通过 params 传递 roomId
      data
    })
  },

  /**
   * 获取玩家在房间内的总得分
   */
  getPlayerTotalScore: (roomId: string): Promise<R<{ totalScore: number }>> => {
    return request({
      url: `/game/question/stats/${roomId}`,
      method: 'GET'
    })
  },

  /**
   * 后台查询剧本全部题目
   */
  listAllQuestionByScript: (scriptId: number): Promise<R<QuestionDetailVO[]>> => {
    return request({
      url: `/game/question/script/${scriptId}/all`,
      method: 'GET'
    })
  },

  /**
   * 获取题目详情
   */
  getQuestionDetail: (id: number): Promise<R<QuestionDetailVO>> => {
    return request({
      url: `/game/question/detail/${id}`,
      method: 'GET'
    })
  },

  /**
   * 编辑题目
   */
  editQuestion: (id: number, data: QuestionAddReq): Promise<R<QuestionDetailVO>> => {
    return request({
      url: `/game/question/edit/${id}`,
      method: 'PUT',
      data
    })
  },

  /**
   * 删除题目
   */
  deleteQuestion: (id: number): Promise<R<null>> => {
    return request({
      url: `/game/question/${id}`,
      method: 'DELETE'
    })
  }
}