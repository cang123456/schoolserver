import { get, post, put, del } from './request'

export const getGradeList = (params) => get('/grades', params)
export const getGradeDistribution = () => get('/grades/distribution')
export const createGrade = (data) => post('/grades', data)
export const updateGrade = (id, data) => put(`/grades/${id}`, data)
export const deleteGrade = (id) => del(`/grades/${id}`)