import { get, post, put, del } from './request'

export const getClassroomList = (params) => get('/classrooms', params)
export const getFreeClassrooms = (params) => get('/classrooms/free', params)
export const createClassroom = (data) => post('/classrooms', data)
export const updateClassroom = (id, data) => put(`/classrooms/${id}`, data)
export const deleteClassroom = (id) => del(`/classrooms/${id}`)