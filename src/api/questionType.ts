// 答题提交入参
export interface AnswerSubmitReq {
  questionId: number
  selectCodes: string[]
}

// 新增/编辑题目入参
export interface QuestionOptionDto {
  optionCode: string
  optionContent: string
  isCorrect: 0 | 1
  score: number
}

export interface QuestionAddReq {
  scriptId: number
  roleId: number
  questionTitle: string
  sortNum: number
  analysis: string
  optionList: QuestionOptionDto[]
}

// 选项VO
export interface QuestionOptionVO {
  id: number
  questionId: number
  scriptId: number
  roleId: number
  optionCode: string
  optionContent: string
  isCorrect: number
  score: number
}

// 题目详情VO
export interface QuestionDetailVO {
  id: number
  scriptId: number
  roleId: number
  questionTitle: string
  sortNum: number
  analysis: string
  options: QuestionOptionVO[]
}

// 答题返回结果
export interface AnswerResultVO {
  totalScore: number
  analysis: string
}

// 统一后端返回封装
export interface R<T = any> {
  code: number
  msg: string
  data: T
}