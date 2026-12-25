import service, { get, post, put, del } from './request'

/** 触发浏览器下载（后端返回 xlsx 二进制流） */
const download = async (url, params, prefix) => {
  const blob = await service.get(url, { params, responseType: 'blob' })
  const stamp = new Date().toISOString().slice(0, 10)
  const link = document.createElement('a')
  link.href = URL.createObjectURL(new Blob([blob]))
  link.download = `${prefix}_${stamp}.xlsx`
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(link.href)
}

// ------------------------------ 概览 ------------------------------
export const getDormOverview = () => get('/admin/dorm/overview')

// ------------------------------ 楼栋 ------------------------------
export const getDormBuildings = () => get('/admin/dorm/buildings')
export const createDormBuilding = (data) => post('/admin/dorm/buildings', data)
export const updateDormBuilding = (id, data) => put(`/admin/dorm/buildings/${id}`, data)
export const deleteDormBuilding = (id) => del(`/admin/dorm/buildings/${id}`)

// ------------------------------ 房间 ------------------------------
export const getDormRooms = (buildingId) => get('/admin/dorm/rooms', { buildingId })
export const createDormRoom = (data) => post('/admin/dorm/rooms', data)
export const updateDormRoom = (id, data) => put(`/admin/dorm/rooms/${id}`, data)
export const deleteDormRoom = (id) => del(`/admin/dorm/rooms/${id}`)

// ------------------------------ 床位 ------------------------------
export const getDormBeds = (roomId) => get('/admin/dorm/beds', { roomId })
export const createDormBed = (data) => post('/admin/dorm/beds', data)
export const updateDormBed = (id, data) => put(`/admin/dorm/beds/${id}`, data)
export const deleteDormBed = (id) => del(`/admin/dorm/beds/${id}`)
export const updateDormBedStatus = (id, status) => put(`/admin/dorm/beds/${id}/status`, { status })

// ------------------------------ 开放时段 ------------------------------
export const getDormSessions = () => get('/admin/dorm/sessions')
export const createDormSession = (data) => post('/admin/dorm/sessions', data)
export const updateDormSession = (id, data) => put(`/admin/dorm/sessions/${id}`, data)
export const deleteDormSession = (id) => del(`/admin/dorm/sessions/${id}`)
export const updateDormSessionStatus = (id, enabled) =>
  put(`/admin/dorm/sessions/${id}/status`, { enabled })

// ------------------------------ 分配记录 ------------------------------
export const getDormAssignments = (params) => get('/admin/dorm/assignments', params)
export const releaseDormAssignment = (id, reason) =>
  post(`/admin/dorm/assignments/${id}/release`, { reason })

// ------------------------------ 导入导出 ------------------------------
export const downloadDormTemplate = () => download('/admin/dorm/import/template', null, '宿舍资源导入模板')

export const importDormBeds = (file) => {
  const data = new FormData()
  data.append('file', file)
  return service.post('/admin/dorm/import', data)
}

export const exportDormBeds = (params) => download('/admin/dorm/export', params, '宿舍分配结果')
