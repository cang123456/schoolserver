import { get, post, put } from './request'

export const getWarningList = (params) => get('/warnings', params)
export const handleWarning = (id, data) => put(`/warnings/${id}/handle`, data)
export const generateWarning = () => post('/warnings/generate')