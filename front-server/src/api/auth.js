import { get, post } from './request'

export const login = (data) => post('/auth/login', data)
export const getUserInfo = () => get('/auth/info')
export const logout = () => post('/auth/logout')