import { get, post, put, del } from './request'

export const getAttendanceRecords = (params) => get('/attendance/records', params)
export const createAttendanceRecord = (data) => post('/attendance/records', data)
export const updateAttendanceRecord = (id, data) => put(`/attendance/records/${id}`, data)
export const deleteAttendanceRecord = (id) => del(`/attendance/records/${id}`)

export const getAttendanceStatistics = (params) => get('/attendance/statistics', params)

export const getAttendanceRules = () => get('/attendance/rules')
export const updateAttendanceRule = (id, data) => put(`/attendance/rules/${id}`, data)