import { get, post, put, del } from './request'

export const getNoticeList = (params) => get('/notices', params)
export const createNotice = (data) => post('/notices', data)
export const updateNotice = (id, data) => put(`/notices/${id}`, data)
export const deleteNotice = (id) => del(`/notices/${id}`)