import request from './request'

/** Full script update endpoint used by the backend creator API. */
export const uploadFullScript = (scriptId: number, data: unknown) =>
  request.put<number>(`/script/${scriptId}/full/update`, data)
