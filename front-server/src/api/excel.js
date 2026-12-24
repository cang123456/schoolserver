import service from './request'

/** 触发浏览器下载（后端返回 xlsx 二进制流） */
const download = async (url, params, prefix) => {
  const blob = await service.get(url, { params, responseType: 'blob' })
  const stamp = new Date().toISOString().slice(0, 10)
  const link = document.createElement('a')
  link.href = URL.createObjectURL(new Blob([blob]))
  link.download = `${prefix}_${stamp}.xlsx`
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(link.href)
}

/** 上传导入文件，返回 {total, success, fail, errors} */
const upload = async (url, file) => {
  const data = new FormData()
  data.append('file', file)
  return service.post(url, data)
}

export const exportStudents = (params) => download('/students/export', params, '学生名单')

export const downloadStudentTemplate = () => download('/students/template', null, '学生导入模板')

export const importStudents = (file) => upload('/students/import', file)

export const exportGrades = (params) => download('/grades/export', params, '成绩列表')

export const downloadGradeTemplate = () => download('/grades/template', null, '成绩导入模板')

export const importGrades = (file) => upload('/grades/import', file)

export const exportAttendance = (params) => download('/attendance/records/export', params, '考勤记录')

export const exportWarnings = (params) => download('/warnings/export', params, '学业预警')