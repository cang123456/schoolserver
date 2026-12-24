import { get, post, put, del } from './request'

// ===== 当前登录人的菜单与权限标识 =====
export const getMenus = () => get('/auth/menus')
export const getPerms = () => get('/auth/perms')

// ===== 字典 =====
export const getDictTypes = () => get('/system/dict/types')
export const getDictData = (dictType) => get(`/system/dict/data/${dictType}`)

// ===== 参数配置 =====
export const getConfigList = () => get('/system/config')
export const updateConfig = (data) => put('/system/config', data)

// ===== 角色 =====
export const getRoleList = () => get('/system/roles')
export const createRole = (data) => post('/system/roles', data)
export const updateRole = (id, data) => put(`/system/roles/${id}`, data)
export const deleteRole = (id) => del(`/system/roles/${id}`)
export const getRoleMenus = (id) => get(`/system/roles/${id}/menus`)
export const assignRoleMenus = (id, menuIds) => put(`/system/roles/${id}/menus`, { menuIds })

// ===== 菜单 =====
export const getMenuTree = () => get('/system/menus')
export const createMenu = (data) => post('/system/menus', data)
export const updateMenu = (id, data) => put(`/system/menus/${id}`, data)
export const deleteMenu = (id) => del(`/system/menus/${id}`)

// ===== 日志 =====
export const getOperLogList = (params) => get('/system/oper-log', params)
export const getLoginLogList = (params) => get('/system/login-log', params)