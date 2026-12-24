import { get, put } from './request'

export const getLeaveList = (params) => get('/leaves', params)
export const approveLeave = (id, data) => put(`/leaves/${id}/approve`, data)