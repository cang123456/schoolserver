import { get, post, put, del } from './request'

export const getStudentList = (params) => get('/students', params)
export const createStudent = (data) => post('/students', data)
export const updateStudent = (id, data) => put(`/students/${id}`, data)
export const deleteStudent = (id) => del(`/students/${id}`)