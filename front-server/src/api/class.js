import { get, post, put, del } from './request'

export const getClassList = (params) => get('/classes', params)
export const getClassAll = () => get('/classes/all')
export const createClass = (data) => post('/classes', data)
export const updateClass = (id, data) => put(`/classes/${id}`, data)
export const deleteClass = (id) => del(`/classes/${id}`)