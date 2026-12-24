/**
 * 页面统一数据入口
 * USE_MOCK = true  → 走本地 mock（src/mock）
 * USE_MOCK = false → 走真实后端，由 src/api/adapt.js 适配为页面既有数据结构
 */
import { USE_MOCK } from '../config'
import * as mock from '../mock/index'
import * as adapter from './adapt'

const pick = (mockFn, realFn) => (...args) => (USE_MOCK ? mockFn(...args) : realFn(...args))

export const login = pick(mock.login, adapter.login)
export const logout = pick(mock.logout || (() => Promise.resolve()), adapter.logout)
export const registerAccount = pick(mock.registerAccount || (() => Promise.reject(new Error('演示模式不支持注册'))), adapter.registerAccount)
export const getRegisterClasses = pick(mock.getRegisterClasses || (() => Promise.resolve([])), adapter.getRegisterClasses)
export const getUserInfo = pick(mock.getUserInfo, adapter.getUserInfo)

export const getTodayAttendance = pick(mock.getTodayAttendance, adapter.getTodayAttendance)
export const checkIn = pick(mock.checkIn, adapter.checkIn)
export const checkOut = pick(mock.checkOut, adapter.checkOut)
export const getCheckinActions = pick(mock.getCheckinActions, adapter.getCheckinActions)
export const getReminders = pick(mock.getReminders, adapter.getReminders)

export const getAttendanceStatistics = pick(mock.getAttendanceStatistics, adapter.getAttendanceStatistics)
export const getReportRecords = pick(mock.getReportRecords, adapter.getReportRecords)
export const getMyAttendance = pick(mock.getMyAttendance, adapter.getMyAttendance)
export const getMonthlySummary = pick(mock.getMonthlySummary, adapter.getMonthlySummary)
export const getDetailStats = pick(mock.getDetailStats, adapter.getDetailStats)

export const getClassrooms = pick(mock.getClassrooms, adapter.getClassrooms)
export const bookClassroom = pick(mock.bookClassroom, adapter.bookClassroom)
export const getFreeClassrooms = pick(mock.getFreeClassrooms, adapter.getFreeClassrooms)

export const getGrades = pick(mock.getGrades, adapter.getGrades)
export const getWarnings = pick(mock.getWarnings, adapter.getWarnings)
export const getGpa = pick(mock.getGpa, adapter.getGpa)

export const getLeaves = pick(mock.getLeaves, adapter.getLeaves)
export const submitLeave = pick(mock.submitLeave, adapter.submitLeave)
export const cancelLeave = pick(mock.cancelLeave, adapter.cancelLeave)
export const uploadLeaveAttachment = pick(mock.uploadLeaveAttachment, adapter.uploadLeaveAttachment)
export const getLeaveTypes = pick(mock.getLeaveTypes, adapter.getLeaveTypes)

export const askAi = pick(mock.askAi, adapter.askAi)
export const getAiData = pick(mock.getAiData, adapter.getAiData)

export const getHomeMenus = pick(mock.getHomeMenus, adapter.getHomeMenus)
export const getTeacherData = pick(mock.getTeacherData, adapter.getTeacherData)
export const getProfileStats = pick(mock.getProfileStats, adapter.getProfileStats)