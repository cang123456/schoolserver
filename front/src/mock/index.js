import * as db from './data'

const clone = (val) => JSON.parse(JSON.stringify(val))

function reply(data, delay = 160) {
  return new Promise((resolve) => {
    setTimeout(() => resolve(clone(data)), delay)
  })
}

function nowTime() {
  const d = new Date()
  const h = String(d.getHours()).padStart(2, '0')
  const m = String(d.getMinutes()).padStart(2, '0')
  return `${h}:${m}`
}

export function login(payload = {}) {
  return reply({
    token: 'mock-token-hnau-2026',
    user: db.user,
    account: payload.account || db.user.studentNo
  })
}

export function getUserInfo() {
  return reply(db.user)
}

export function getTodayAttendance() {
  return reply(db.todayAttendance)
}

export function checkIn() {
  return reply({ success: true, time: nowTime(), location: db.todayAttendance.location, wifi: 'iHNAU-Stu' })
}

export function checkOut() {
  return reply({ success: true, time: nowTime() })
}

export function getCheckinActions() {
  return reply(db.checkinActions)
}

export function getReminders() {
  return reply(db.reminders)
}

export function getAttendanceStatistics() {
  return reply(db.attendanceStatistics)
}

export function getReportRecords(params = {}) {
  let list = db.reportRecords
  if (params.type && params.type !== '全部') {
    list = list.filter((item) => item.type === params.type)
  }
  if (params.start && params.end) {
    list = list.filter((item) => item.date >= params.start && item.date <= params.end)
  }
  return reply(list)
}

export function getMyAttendance(weekIndex = 0) {
  const week = db.attendanceWeeks[weekIndex] || db.attendanceWeeks[0]
  return reply({
    month: '2026年12月',
    week,
    weeks: db.attendanceWeeks.map((w, i) => ({ index: i, label: w.label, range: w.range }))
  })
}

export function getMonthlySummary() {
  return reply(db.monthlySummary)
}

export function getClassrooms() {
  return reply(db.classrooms)
}

export function bookClassroom(id) {
  return reply({ success: true, id })
}

export function getFreeClassrooms(params = {}) {
  let list = db.freeRooms
  if (params.building && params.building !== '全部') {
    list = list.filter((item) => item.building === params.building)
  }
  if (params.period) {
    list = list.filter((item) => item.period === params.period)
  }
  if (params.capacity && params.capacity !== '全部') {
    const need = parseInt(params.capacity, 10) || 0
    list = list.filter((item) => item.capacity >= need)
  }
  return reply({ filters: db.freeRoomFilters, list })
}

export function getGrades(params = {}) {
  let list = db.grades
  if (params.type && params.type !== '全部') {
    list = list.filter((item) => item.type === params.type)
  }
  if (params.keyword) {
    list = list.filter((item) => item.name.indexOf(params.keyword) > -1)
  }
  return reply(list)
}

export function getWarnings() {
  return reply(db.warningInfo)
}

export function getDetailStats() {
  return reply(db.detailStats)
}

export function getGpa() {
  return reply(db.gpaData)
}

export function getLeaves() {
  return reply(db.leaves)
}

export function submitLeave(data = {}) {
  return reply({ success: true, id: Date.now(), data })
}

/** mock 模式下不真正上传，返回一个占位地址 */
export function uploadLeaveAttachment() {
  return reply('/files/mock/leave-attachment.jpg')
}

export function cancelLeave(id, reason = '') {
  return reply({ success: true, id, reason, attendanceRolledBack: 0 })
}

export function getLeaveTypes() {
  return reply(db.leaveTypes)
}

export function askAi(question = '') {
  return reply({ question, answer: db.aiAnswer })
}

export function getAiData() {
  return reply({ tip: db.aiTip, functions: db.aiFunctions })
}

export function getHomeMenus() {
  return reply({ user: db.user, menus: db.homeMenus })
}

export function getTeacherData() {
  return reply({
    semesters: db.semesters,
    current: db.semesters[0],
    menus: db.teacherMenus,
    user: db.user
  })
}

export function getProfileStats() {
  return reply({ user: db.user, stats: db.profileStats })
}