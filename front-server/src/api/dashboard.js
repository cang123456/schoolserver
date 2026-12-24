import { get } from './request'

export const getOverview = () => get('/dashboard/overview')
export const getTrend = (params) => get('/dashboard/trend', params)
export const getDistribution = () => get('/dashboard/distribution')