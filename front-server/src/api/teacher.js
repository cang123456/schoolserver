import { get, post, put, del } from './request'

export const getTeacherList = (params) => get('/teachers', params)
export const createTeacher = (data) => post('/teachers', data)
export const updateTeacher = (id, data) => put(`/teachers/${id}`, data)
export const deleteTeacher = (id) => del(`/teachers/${id}`)