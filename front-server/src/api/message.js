import { get, put } from './request'

export const getMyMessages = (params) => get('/messages/my', params)
export const getMessagePage = (params) => get('/messages/page', params)
export const readMessage = (id) => put(`/messages/${id}/read`)
export const readAllMessages = () => put('/messages/read-all')
export const getUnreadCount = () => get('/messages/unread-count')