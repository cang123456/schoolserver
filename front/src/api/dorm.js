/**
 * 宿舍随心选接口封装
 * 后端统一返回 { code, msg, data }，request 已解包业务码；失败时 err.code / err.message 为后端错误码与提示
 */
import { get, post } from './request'

/**
 * 当前/最近选房批次状态
 * @returns {Promise<{sessionId:number|null,sessionName:string|null,status:string,startTime:string|null,endTime:string|null,serverTime:string}>}
 */
export function getActiveSession(options = {}) {
  return get('/dorm/session/active', {}, options)
}

/**
 * 启用楼栋列表（后端已按学生性别过滤，含空闲/总床位统计）
 */
export function getDormBuildings(options = {}) {
  return get('/dorm/buildings', {}, options)
}

/**
 * 楼栋下启用房间列表
 */
export function getDormRooms(buildingId, options = {}) {
  return get(`/dorm/buildings/${buildingId}/rooms`, {}, options)
}

/**
 * 房间下床位列表（status：0 空闲 / 1 已分配 / 2 停用；available 为后端计算的可选标记）
 */
export function getDormBeds(roomId, options = {}) {
  return get(`/dorm/rooms/${roomId}/beds`, {}, options)
}

/**
 * 提交选房
 */
export function selectDormBed(bedId, options = {}) {
  return post('/dorm/select', { bedId }, options)
}

/**
 * 我的宿舍（当前有效分配）
 */
export function getMyDorm(options = {}) {
  return get('/dorm/mine', {}, options)
}
