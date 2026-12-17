import request from './request'

/** 帖子响应 */
export interface PostResp {
  id: number
  userId: number
  nickname: string
  avatar: string
  title: string
  content: string
  images: string
  likes: number
  comments: number
  liked: boolean
  createdAt: string
}

/** 评论响应 */
export interface CommentResp {
  id: number
  userId: number
  nickname: string
  avatar: string
  content: string
  createdAt: string
}

/** 分页响应 */
export interface PageResp<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}

/** 发布帖子 */
export const createPost = (title: string, content: string, images?: string) => {
  return request.post('/api/community/post', { title, content, images })
}

/** 获取帖子列表 */
export const getPosts = (page = 0, size = 20) => {
  return request.get<PageResp<PostResp>>('/api/community/posts', { params: { page, size } })
}

/** 删除帖子 */
export const deletePost = (id: number) => {
  return request.delete(`/api/community/post/${id}`)
}

/** 获取帖子详情 */
export const getPostDetail = (id: number) => {
  return request.get<PostResp>(`/api/community/post/${id}`)
}

/** 点赞/取消点赞 */
export const toggleLike = (postId: number) => {
  return request.post(`/api/community/post/${postId}/like`)
}

/** 获取评论列表 */
export const getComments = (postId: number, page = 0, size = 20) => {
  return request.get<PageResp<CommentResp>>(`/api/community/post/${postId}/comments`, { params: { page, size } })
}

/** 添加评论 */
export const addComment = (postId: number, content: string) => {
  return request.post('/api/community/comment', { content }, { params: { postId } })
}

/** 删除评论 */
export const deleteComment = (commentId: number) => {
  return request.delete(`/api/community/comment/${commentId}`)
}
