import { get, post, put, del } from './request'

export const getCourseList = (params) => get('/courses', params)
export const createCourse = (data) => post('/courses', data)
export const updateCourse = (id, data) => put(`/courses/${id}`, data)
export const deleteCourse = (id) => del(`/courses/${id}`)