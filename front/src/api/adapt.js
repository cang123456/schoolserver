/**
 * 后端接口 → 页面既有数据结构的适配层
 * 所有页面使用的数据结构保持不变，只在这里做字段映射与降级派生
 */
import { get, post, put, uploadFile, clearToken } from './request'
import { USER_KEY, TOKEN_KEY, USE_MOCK, BASE_URL } from '../config'

const pad2 = (n) => String(n).padStart(2, '0')
const ymd = (d) => `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())}`
const ym = (d) => `${d.getFullYear()}-${pad2(d.getMonth() + 1)}`
const monthText = (d) => `${d.getFullYear()}年${d.getMonth() + 1}月`
const hm = (str) => (str ? String(str).slice(11, 16) : '')
const hms = (str) => (str ? String(str).slice(0, 19).replace('T', ' ') : '')
const dayOf = (str) => Number(String(str).slice(8, 10))
const WEEKDAYS = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

/** 考勤状态 → 页面中文 */
const STATUS_TEXT = { NORMAL: '正常', LATE: '迟到', EARLY: '早退', ABSENT: '缺勤', LEAVE: '请假' }
/** 请假状态 → 页面中文/颜色 */
const LEAVE_STATUS = {
  PENDING: { text: '待审批', color: '#F5A93C' },
  APPROVED: { text: '已通过', color: '#3AAC6E' },
  REJECTED: { text: '已驳回', color: '#F56C6C' },
  CANCELLED: { text: '已撤销', color: '#9AA5A0' }
}
/** 预警等级 → 页面中文 */
const LEVEL_TEXT = { HIGH: '重度', MEDIUM: '中度', LOW: '轻度' }

/** 打卡方式：后端 type → 页面按钮 id */
const OPTION_ID = {
  LOCATION_IN: 'location-in',
  ATTENDANCE_IN: 'attendance-in',
  LOCATION_OUT: 'location-out',
  QRCODE_IN: 'scan',
  FACE_IN: 'face',
  QUICK_IN: 'one-key'
}
/** 打卡按钮的图标/配色（与页面设计保持一致，不取后端配色） */
const ACTION_UI = {
  'location-in': { icon: 'location', color: '#3AAC6E', bg: '#EAF7F0' },
  'attendance-in': { icon: 'list', color: '#3AAC6E', bg: '#EAF7F0' },
  'location-out': { icon: 'location', color: '#3981ED', bg: '#EAF2FF' },
  scan: { icon: 'scan', color: '#F5A93C', bg: '#FFF4E3' },
  face: { icon: 'face', color: '#F5A93C', bg: '#FFF4E3' },
  'one-key': { icon: 'check-circle', color: '#3981ED', bg: '#EAF2FF' }
}
/** 请假类型图标/底色（后端只给名称/说明/颜色） */
const LEAVE_TYPE_UI = {
  事假: { id: 'personal', icon: 'user', bg: '#FFF4E3' },
  病假: { id: 'sick', icon: 'temp', bg: '#EAF2FF' },
  公假: { id: 'public', icon: 'award', bg: '#EAF7F0' },
  其他: { id: 'other', icon: 'doc', bg: '#F0EEFE' }
}
/** 常用服务入口（前端路由配置，后端无对应接口） */
const HOME_MENUS = [
  { key: 'attendance', name: '我的考勤', icon: 'clock', url: '/pages/my-attendance/index' },
  { key: 'leave', name: '我的请假', icon: 'doc', url: '/pages/leave/index' },
  { key: 'grade', name: '成绩查询', icon: 'award', url: '/pages/grade/index' },
  { key: 'classroom', name: '空教室查询', icon: 'school', url: '/pages/classroom/index' },
  { key: 'dorm', name: '宿舍随心选', icon: 'home', url: '/pages/dorm/index' },
  { key: 'message', name: '消息通知', icon: 'bell', url: '/pages/warning/index' },
  { key: 'warning', name: '学业预警', icon: 'alert', url: '/pages/detail/index' },
  { key: 'setting', name: '设置', icon: 'settings', url: '/pages/ai/index' }
]
/** 教师工作台入口（后端无教师工作台接口，保留本地配置） */
const TEACHER_MENUS = [
  { key: 'students', name: '学生名单', icon: 'users', tag: '', url: '/pages/detail/index' },
  { key: 'input', name: '成绩录入', icon: 'edit', tag: '待录入 12', tagType: 'blue', url: '/pages/grade/index' },
  { key: 'approve', name: '请假审批', icon: 'check-circle', tag: '3', tagType: 'red', url: '/pages/leave/index' },
  { key: 'center', name: '学生中心', icon: 'user', tag: '', url: '/pages/profile/index' }
]
/** 空教室筛选器（前端筛选项，后端只提供房间数据） */
const FREE_ROOM_FILTERS = [
  { key: 'building', label: '教学楼', value: '教学楼A', options: ['全部', '教学楼A', '教学楼B', '实验楼C'] },
  { key: 'period', label: '时间段', value: '08:00-10:00', options: ['08:00-10:00', '10:00-12:00', '14:00-16:00', '16:00-18:00'] },
  { key: 'capacity', label: '容量', value: '全部', options: ['全部', '40人以上', '60人以上', '100人以上'] }
]
/** AI 功能入口：按后端推荐问题关键词派生 */
const AI_FUNC_UI = [
  { words: ['考勤', '签到', '迟到'], key: 'attendance', name: '我的考勤', icon: 'clock', color: '#3AAC6E', bg: '#EAF7F0', url: '/pages/my-attendance/index' },
  { words: ['绩点', '成绩', '分数'], key: 'grade', name: '成绩查询', icon: 'award', color: '#3981ED', bg: '#EAF2FF', url: '/pages/grade/index' },
  { words: ['教室', '自习'], key: 'room', name: '空教室', icon: 'school', color: '#3AAC6E', bg: '#EAF7F0', url: '/pages/classroom/index' },
  { words: ['请假'], key: 'leave', name: '请假申请', icon: 'doc', color: '#F5A93C', bg: '#FFF4E3', url: '/pages/leave/index' },
  { words: ['待处理', '消息', '通知'], key: 'message', name: '消息通知', icon: 'bell', color: '#7B6CF6', bg: '#F0EEFE', url: '/pages/warning/index' }
]
const AI_FUNC_FALLBACK = [
  { key: 'grade', name: '成绩查询', desc: '查本学期成绩', icon: 'award', color: '#3981ED', bg: '#EAF2FF', url: '/pages/grade/index' },
  { key: 'room', name: '空教室', desc: '找自习教室', icon: 'school', color: '#3AAC6E', bg: '#EAF7F0', url: '/pages/classroom/index' },
  { key: 'leave', name: '请假申请', desc: '在线提交请假', icon: 'doc', color: '#F5A93C', bg: '#FFF4E3', url: '/pages/leave/index' },
  { key: 'course', name: '课程表', desc: '本周课程安排', icon: 'grid', color: '#7B6CF6', bg: '#F0EEFE', url: '/pages/free-room/index' }
]

/* ------------------------------- 通用工具 ------------------------------- */

const round1 = (n) => Math.round(Number(n || 0) * 10) / 10

function maskPhone(phone) {
  const p = String(phone || '')
  return p.length === 11 ? `${p.slice(0, 3)}****${p.slice(7)}` : p
}

/** 学期编码 2026-2027-1 → 2026-2027学年第一学期 */
function semesterText(code) {
  const s = String(code || '')
  const m = s.match(/^(\d{4})-(\d{4})-([12])$/)
  if (!m) return s
  return `${m[1]}-${m[2]}学年${m[3] === '1' ? '第一' : '第二'}学期`
}

/** 当前学期（后端不返回，按自然月推导） */
function currentSemester() {
  const d = new Date()
  const y = d.getFullYear()
  const m = d.getMonth() + 1
  if (m >= 8) return { text: `${y}-${y + 1}学年第一学期`, start: `${y}-08-01` }
  if (m === 1) return { text: `${y - 1}-${y}学年第一学期`, start: `${y - 1}-08-01` }
  return { text: `${y - 1}-${y}学年第二学期`, start: `${y}-02-01` }
}

/** 分数 → 等级 */
function levelOf(score) {
  const s = Number(score || 0)
  if (s >= 90) return 'A'
  if (s >= 85) return 'B+'
  if (s >= 80) return 'B'
  if (s >= 75) return 'B-'
  if (s >= 70) return 'C+'
  if (s >= 60) return 'C'
  return 'D'
}

/** 周一对齐的日期（本地时区） */
function mondayOf(date) {
  const d = new Date(date.getFullYear(), date.getMonth(), date.getDate())
  const day = d.getDay() || 7
  d.setDate(d.getDate() - day + 1)
  return d
}

function addDays(date, n) {
  const d = new Date(date.getFullYear(), date.getMonth(), date.getDate())
  d.setDate(d.getDate() + n)
  return d
}

/** ISO 周序号 */
function isoWeekNo(date) {
  const d = new Date(date.getFullYear(), date.getMonth(), date.getDate())
  const day = d.getDay() || 7
  d.setDate(d.getDate() + 4 - day)
  const yearStart = new Date(d.getFullYear(), 0, 1)
  return Math.ceil(((d - yearStart) / 86400000 + 1) / 7)
}

/** 时间字符串 → 当天分钟数（用于打卡时间趋势图） */
function minutesOf(timeStr) {
  const t = String(timeStr || '').slice(11, 19) || String(timeStr || '')
  const parts = t.split(':')
  if (parts.length < 2) return 0
  return Number(parts[0]) * 60 + Number(parts[1])
}

function floorOf(roomNo) {
  const m = String(roomNo || '').match(/\d/)
  return m ? `${m[0]}层` : ''
}

/* ------------------------------- 登录 / 用户 ------------------------------- */

export function mapUser(u = {}) {
  const realName = u.realName || u.username || ''
  return {
    id: u.id || null,
    name: realName,
    gender: u.gender || '',
    studentNo: u.studentNo || '',
    className: u.className || '',
    college: u.college || '',
    major: u.major || '',
    phone: maskPhone(u.phone),
    avatarText: realName.slice(0, 1) || '农',
    username: u.username || '',
    role: u.role || 'student',
    classId: u.classId || null,
    email: u.email || ''
  }
}

let userCache = null

/** 当前登录用户（缓存一次） */
export async function currentUser() {
  if (userCache) return userCache
  if (USE_MOCK) {
    const cached = uni.getStorageSync(USER_KEY)
    userCache = mapUser(cached || {})
    return userCache
  }
  userCache = mapUser(await get('/auth/info'))
  return userCache
}

export async function login(payload = {}) {
  const username = (payload.username || payload.account || '').trim()
  const data = await post('/auth/login', { username, password: payload.password || '' }, { silent: true })
  uni.setStorageSync(TOKEN_KEY, data.token)
  uni.setStorageSync(USER_KEY, data.user)
  userCache = mapUser(data.user)
  return { token: data.token, user: userCache, account: username }
}

/** 学生自助注册 */
export function registerAccount(payload = {}) {
  return post('/auth/register', payload, { silent: true })
}

/** 注册页可选班级列表 */
export function getRegisterClasses() {
  return get('/auth/classes', {}, { silent: true })
}

/** 退出登录：清理本地登录态与用户缓存 */
export async function logout() {
  try {
    await post('/auth/logout', {}, { silent: true })
  } catch (e) {
    // 令牌已失效时忽略服务端登出失败，仍清理本地状态
  }
  clearToken()
  userCache = null
}

export function getUserInfo() {
  return currentUser()
}

/* ------------------------------- 今日考勤 / 打卡 ------------------------------- */

async function currentRule() {
  try {
    const list = await get('/attendance/rules', {}, { silent: true })
    return (list && list[0]) || {}
  } catch (e) {
    return {}
  }
}

export async function getTodayAttendance() {
  const now = new Date()
  const today = ymd(now)
  const [att, rule, records] = await Promise.all([
    get('/attendance/today'),
    currentRule(),
    get('/attendance/records', { page: 1, size: 20, startDate: today, endDate: today }, { silent: true }).catch(() => null)
  ])
  const first = ((records && records.records) || [])[0] || {}
  const deadline = rule.workStart || '08:00'
  return {
    date: today,
    weekday: WEEKDAYS[now.getDay()],
    deadline,
    tip: att.reminder || `智能提醒：今日 ${deadline} 前完成签到`,
    signInDone: !!att.signedIn,
    signInTime: hm(att.signInTime),
    signOutDone: !!att.signedOut,
    signOutTime: hm(att.signOutTime),
    location: rule.address || '河南农业大学龙子湖校区',
    wifi: rule.wifiName || '',
    course: first.courseName || '',
    status: att.status || ''
  }
}

export async function checkIn(payload = {}) {
  const today = await get('/attendance/today')
  let checkType = 'IN'
  if (today.signedIn && !today.signedOut) checkType = 'OUT'
  else if (today.signedIn && today.signedOut) throw new Error('今日已完成打卡')
  const res = await post('/attendance/check', {
    checkType,
    imageUrl: payload.imageUrl || '',
    livenessFrames: payload.livenessFrames || []
  })
  return {
    success: true,
    id: res.id,
    type: checkType,
    time: hm(res.checkTime),
    location: res.location || '',
    status: res.status || '',
    message: res.message || '打卡成功',
    faceVerified: res.faceVerified,
    faceDegraded: res.faceDegraded,
    faceScore: res.faceScore,
    faceMessage: res.faceMessage || ''
  }
}

export async function checkOut(payload = {}) {
  const res = await post('/attendance/check', {
    checkType: 'OUT',
    imageUrl: payload.imageUrl || '',
    livenessFrames: payload.livenessFrames || []
  })
  return {
    success: true,
    id: res.id,
    time: hm(res.checkTime),
    status: res.status || '',
    message: res.message || '签退成功',
    faceVerified: res.faceVerified,
    faceDegraded: res.faceDegraded,
    faceScore: res.faceScore,
    faceMessage: res.faceMessage || ''
  }
}

export async function getCheckinActions() {
  const options = await get('/attendance/checkin-options')
  return (options || []).map((o) => {
    const id = OPTION_ID[o.type] || String(o.type || '').toLowerCase().replace(/_in$|_out$/, '')
    const ui = ACTION_UI[id] || { icon: 'location', color: o.color || '#3AAC6E', bg: '#EAF7F0' }
    return { id, name: o.name, icon: ui.icon, color: ui.color, bg: ui.bg }
  })
}

export async function getReminders() {
  const now = new Date()
  const [att, my, notices] = await Promise.all([
    get('/attendance/today'),
    get('/attendance/my', { month: ym(now) }),
    get('/notices/latest', { limit: 2 }, { silent: true }).catch(() => [])
  ])
  const late = (my.summary && my.summary.late) || 0
  const list = [
    {
      id: 'today',
      icon: 'clock',
      color: '#3AAC6E',
      title: '今日考勤提醒',
      desc: att.reminder || (att.signedIn ? '今日已完成签到，记得按时签退' : '今日尚未签到，请及时打卡'),
      time: hm(att.signInTime) || '今天'
    },
    {
      id: 'late',
      icon: 'alert',
      color: late > 0 ? '#F5A93C' : '#3AAC6E',
      title: late > 0 ? `本月有 ${late} 次迟到记录` : '本月暂无迟到记录',
      desc: '点击查看考勤报表明细',
      time: '本月'
    }
  ]
  const notice = (notices || [])[0]
  if (notice) {
    list.push({
      id: 'notice',
      icon: 'bell',
      color: '#3981ED',
      title: notice.title,
      desc: `${String(notice.content || '').slice(0, 22)}…`,
      time: String(notice.publishTime || '').slice(5, 10) || '公告'
    })
  }
  return list
}

/* ------------------------------- 考勤统计 / 明细 ------------------------------- */

/** 学生端考勤统计：口径为「本人本月」，按周聚合趋势（管理端的 /attendance/statistics 是全员汇总，不适用） */
export async function getAttendanceStatistics() {
  const now = new Date()
  const my = await get('/attendance/my', { month: ym(now) })
  const s = my.summary || {}
  const days = my.days || []
  const total = days.length
  const normal = s.normal || 0
  const monthEnd = new Date(now.getFullYear(), now.getMonth() + 1, 0)
  const weekCount = Math.max(1, Math.ceil(dayOf(ymd(monthEnd)) / 7))
  const buckets = Array.from({ length: weekCount }, () => ({ total: 0, attended: 0, abnormal: 0 }))
  days.forEach((d) => {
    const idx = Math.min(weekCount, Math.ceil(dayOf(d.date) / 7)) - 1
    if (idx < 0) return
    const bucket = buckets[idx]
    bucket.total += 1
    // 出勤口径与后端一致：正常 + 迟到 + 早退 视为出勤；异常 = 非正常（与「异常记录」卡片、报表页口径一致）
    if (d.status === 'NORMAL' || d.status === 'LATE' || d.status === 'EARLY') bucket.attended += 1
    if (d.status !== 'NORMAL') bucket.abnormal += 1
  })
  // 去掉首尾没有任何记录的周，避免趋势图出现无意义的 0 值
  let from = 0
  let used = buckets.length
  while (used - from > 1 && buckets[used - 1].total === 0) used -= 1
  while (used - from > 1 && buckets[from].total === 0) from += 1
  const shown = buckets.slice(from, used)
  return {
    month: monthText(now),
    rate: round1(s.rate),
    abnormal: Math.max(0, total - normal),
    late: s.late || 0,
    early: s.early || 0,
    absent: s.absent || 0,
    leave: s.leave || 0,
    trend: {
      categories: shown.map((_, i) => `第${from + i + 1}周`),
      series: [
        {
          name: '出勤率',
          color: '#3AAC6E',
          data: shown.map((b) => (b.total ? Math.round((b.attended / b.total) * 100) : 0))
        },
        { name: '异常次数', color: '#F5A93C', data: shown.map((b) => b.abnormal), dual: true }
      ]
    }
  }
}

/** 指定日期区间内「本人」的考勤明细（借用明细接口后按本人过滤） */
async function myRecords(startDate, endDate, user) {
  const query = { page: 1, size: 500, startDate, endDate }
  if (user.classId) query.classId = user.classId
  const res = await get('/attendance/records', query, { silent: true }).catch(() => null)
  const list = (res && res.records) || []
  return list.filter((r) => String(r.studentId) === String(user.id))
}

/** 最近 3 周（周一 ~ 周日），本周在前 */
function buildWeeks() {
  const monday = mondayOf(new Date())
  return [0, 1, 2].map((i) => {
    const start = addDays(monday, -7 * i)
    const end = addDays(start, 6)
    const label = i === 0 ? '本周' : i === 1 ? '上周' : `第${isoWeekNo(start)}周`
    return { index: i, label, start, end, range: `${ymd(start)} ~ ${ymd(end)}` }
  })
}

export async function getMyAttendance(weekIndex = 0) {
  const weeks = buildWeeks()
  const week = weeks[weekIndex] || weeks[0]
  const user = await currentUser()
  const records = await myRecords(ymd(week.start), ymd(week.end), user)

  const signIn = [0, 0, 0, 0, 0, 0, 0]
  const signOut = [0, 0, 0, 0, 0, 0, 0]
  records.forEach((r) => {
    const idx = Math.round((new Date(`${r.attendDate}T00:00:00`) - week.start) / 86400000)
    if (idx < 0 || idx > 6) return
    if (r.checkType === 'OUT') signOut[idx] = minutesOf(r.checkTime)
    else signIn[idx] = minutesOf(r.checkTime)
  })

  return {
    month: monthText(week.start),
    week: {
      label: week.label,
      range: week.range,
      categories: ['周一', '周二', '周三', '周四', '周五', '周六', '周日'],
      signIn,
      signOut
    },
    weeks: weeks.map((w) => ({ index: w.index, label: w.label, range: w.range }))
  }
}

export async function getMonthlySummary() {
  const now = new Date()
  const res = await get('/attendance/my', { month: ym(now) })
  const s = res.summary || {}
  return {
    month: monthText(now),
    normal: s.normal || 0,
    late: s.late || 0,
    absent: s.absent || 0,
    leave: s.leave || 0,
    rate: round1(s.rate)
  }
}

export async function getDetailStats() {
  const now = new Date()
  const start = `${ym(now)}-01`
  const end = ymd(new Date(now.getFullYear(), now.getMonth() + 1, 0))
  const user = await currentUser()
  const [my, records] = await Promise.all([
    get('/attendance/my', { month: ym(now) }),
    myRecords(start, end, user)
  ])
  const s = my.summary || {}
  const weekCount = Math.ceil(dayOf(end) / 7)
  const normal = new Array(weekCount).fill(0)
  const abnormal = new Array(weekCount).fill(0)
  records
    .filter((r) => r.checkType !== 'OUT')
    .forEach((r) => {
      const idx = Math.min(weekCount, Math.ceil(dayOf(r.attendDate) / 7)) - 1
      if (idx < 0) return
      if (r.status === 'NORMAL') normal[idx] += 1
      else abnormal[idx] += 1
    })
  return {
    month: monthText(now),
    rate: round1(s.rate),
    abnormal: (s.late || 0) + (s.early || 0) + (s.absent || 0),
    normalDays: s.normal || 0,
    abnormalDays: (s.late || 0) + (s.early || 0) + (s.absent || 0),
    analysis: {
      categories: normal.map((_, i) => `第${i + 1}周`),
      series: [
        { name: '正常出勤', color: '#3AAC6E', data: normal },
        { name: '异常次数', color: '#3981ED', data: abnormal, dual: true }
      ]
    }
  }
}

export async function getReportRecords(params = {}) {
  const { type = '全部', start, end } = params
  const today = new Date()
  const res = await get('/attendance/records', {
    page: 1,
    size: 200,
    startDate: start || ymd(addDays(today, -6)),
    endDate: end || ymd(today)
  })
  let list = (res.records || []).filter((r) => r.status && r.status !== 'NORMAL')
  if (type !== '全部') list = list.filter((r) => STATUS_TEXT[r.status] === type)
  return list
    .sort((a, b) => (a.attendDate < b.attendDate ? 1 : a.attendDate > b.attendDate ? -1 : b.id - a.id))
    .map((r) => ({
      id: r.id,
      name: r.studentName,
      className: r.className,
      course: r.courseName,
      type: STATUS_TEXT[r.status] || r.status,
      status: STATUS_TEXT[r.status] || r.status,
      date: r.attendDate,
      time: hm(r.checkTime)
    }))
}

/* ------------------------------- 成绩 / 绩点 / 预警 ------------------------------- */

export async function getGrades() {
  const res = await get('/grades/my')
  const groups = new Map()
  ;(res.list || []).forEach((r) => {
    const key = r.courseId || r.courseName
    const group = groups.get(key) || { id: r.id, name: r.courseName, credit: r.credit, mid: null, final: null }
    if (String(r.examType || '').indexOf('期中') > -1) group.mid = r.score
    else group.final = r.score
    groups.set(key, group)
  })
  return Array.from(groups.values()).map((g) => {
    // 后端每门课可能只有一次考试记录：缺失的分项按已有分数派生，保证成绩构成展示完整
    const primary = g.final !== null ? g.final : g.mid
    const mid = g.mid !== null ? g.mid : primary
    const final = g.final !== null ? g.final : primary
    return {
      id: g.id,
      name: g.name,
      credit: g.credit,
      score: primary,
      level: levelOf(primary),
      type: '必修',
      teacher: '—',
      detail: { usual: Math.round((mid + final) / 2), mid, final }
    }
  })
}

export async function getGpa() {
  const [my, analysis] = await Promise.all([get('/grades/my'), get('/grades/analysis')])
  const summary = my.summary || my
  const scoreTrend = analysis.scoreTrend || []
  const gpaTrend = analysis.gpaTrend || []
  const terms = scoreTrend.map((t) => String(t.term))
  return {
    avgGpa: round1(summary.gpa),
    credits: summary.totalCredit || 0,
    rank: '暂无排名',
    trend: {
      categories: terms.map((t) => t.replace(/^20/, '').replace(/-20/, '-')),
      series: [
        { name: '平均分', color: '#3AAC6E', data: scoreTrend.map((t) => Math.round(t.avgScore)) },
        {
          name: '绩点',
          color: '#3981ED',
          data: terms.map((term) => {
            const hit = gpaTrend.find((g) => String(g.term) === term)
            return hit ? hit.gpa : 0
          }),
          dual: true
        }
      ]
    }
  }
}

export async function getWarnings() {
  const [res, analysis] = await Promise.all([
    get('/warnings/my', { page: 1, size: 20 }),
    get('/grades/analysis', {}, { silent: true }).catch(() => ({ gpaTrend: [] }))
  ])
  const list = (res.list || []).map((w) => ({
    id: w.id,
    title: w.content || w.warningType || '学业预警',
    level: LEVEL_TEXT[w.level] || '轻度',
    time: hms(w.createTime).slice(0, 10)
  }))
  const semester = currentSemester()
  const now = new Date()
  const months = [3, 2, 1, 0].map((i) => new Date(now.getFullYear(), now.getMonth() - i, 1))
  const gpaTrend = (analysis.gpaTrend || []).slice(-months.length)
  return {
    semester: semester.text,
    termCount: list.filter((w) => w.time >= semester.start).length,
    total: res.total || list.length,
    list,
    trend: {
      categories: months.map((d) => `${d.getMonth() + 1}月`),
      series: [
        {
          name: '绩点',
          color: '#3981ED',
          data: months.map((_, i) => {
            const hit = gpaTrend[i]
            return hit ? hit.gpa : 0
          })
        },
        {
          name: '预警次数',
          color: '#7B6CF6',
          data: months.map((d) => {
            const key = `${d.getFullYear()}-${pad2(d.getMonth() + 1)}`
            return list.filter((w) => w.time.slice(0, 7) === key).length
          }),
          dual: true
        }
      ]
    }
  }
}

/* ------------------------------- 教室 ------------------------------- */

export async function getClassrooms() {
  const res = await get('/classrooms', { page: 1, size: 50 })
  return (res.records || []).map((r) => ({
    id: r.id,
    building: r.building,
    room: r.roomNo,
    capacity: r.capacity,
    equipment: String(r.devices || '').replace(/、/g, ' · '),
    status: r.status === 1 ? '可用' : '紧张',
    temp: '—',
    openText: r.status === 1 ? '当前开放' : '维护中',
    floor: floorOf(r.roomNo),
    type: r.roomType || ''
  }))
}

/**
 * 教室预约：后端未提供预约接口（无 /classrooms/book 能力），返回 supported=false
 * 页面据此提示「线下办理」，不伪造预约成功
 */
export function bookClassroom(id) {
  return Promise.resolve({
    success: false,
    supported: false,
    id,
    message: '后端未开放预约接口，请到教务处线下办理'
  })
}

export async function getFreeClassrooms(params = {}) {
  const period = params.period || '08:00-10:00'
  const [startTime, endTime] = period.split('-')
  const res = await get('/classrooms/free', { date: ymd(new Date()), startTime, endTime })
  let list = (res || []).map((r) => ({
    id: r.id,
    building: r.building,
    room: r.roomNo,
    capacity: r.capacity,
    period,
    status: r.statusText === '可用' ? '可选' : '已满'
  }))
  if (params.building && params.building !== '全部') {
    list = list.filter((r) => r.building === params.building)
  }
  if (params.capacity && params.capacity !== '全部') {
    const need = parseInt(params.capacity, 10) || 0
    list = list.filter((r) => r.capacity >= need)
  }
  return { filters: FREE_ROOM_FILTERS, list }
}

/* ------------------------------- 请假 ------------------------------- */

export async function getLeaves() {
  const res = await get('/leaves/my', { page: 1, size: 20 })
  return (res.records || []).map((r) => {
    const st = LEAVE_STATUS[r.status] || { text: r.status || '待审批', color: '#F5A93C' }
    return {
      id: r.id,
      type: r.leaveType,
      start: hms(r.startTime).slice(0, 16),
      end: hms(r.endTime).slice(0, 16),
      reason: r.reason,
      attachment: r.attachment || '',
      attachmentUrl: attachmentUrl(r.attachment),
      status: st.text,
      statusCode: r.status,
      statusColor: st.color
    }
  })
}

/** 附件相对地址 → 可访问地址（H5 走代理，原生端直连后端） */
export function attachmentUrl(path) {
  return path ? `${BASE_URL}${path}` : ''
}

/** 选择并上传佐证材料，返回后端相对地址 */
export async function uploadLeaveAttachment() {
  const chosen = await new Promise((resolve) => {
    uni.chooseImage({
      count: 1,
      sizeType: ['compressed'],
      sourceType: ['album', 'camera'],
      success: (res) => resolve(res.tempFilePaths && res.tempFilePaths[0]),
      fail: () => resolve('')
    })
  })
  if (!chosen) return ''
  const res = await uploadFile(chosen)
  return res && res.url ? res.url : ''
}

export function submitLeave(data = {}) {
  return post('/leaves', {
    leaveType: data.type,
    reason: data.reason,
    startTime: `${data.start} 08:00:00`,
    endTime: `${data.end} 18:00:00`,
    attachment: data.attachment || null
  }).then(() => ({ success: true }))
}

/** 撤销请假申请（后端会回滚已通过的请假考勤） */
export async function cancelLeave(id, reason = '') {
  const res = await put(`/leaves/${id}/cancel`, { reason })
  return { success: true, attendanceRolledBack: res?.attendanceRolledBack || 0 }
}

export async function getLeaveTypes() {
  const res = await get('/leaves/types')
  return (res || []).map((t) => {
    const ui = LEAVE_TYPE_UI[t.name] || {}
    return {
      id: ui.id || t.name,
      name: t.name,
      desc: t.desc || '',
      icon: ui.icon || 'doc',
      color: t.color || '#3AAC6E',
      bg: ui.bg || '#F0EEFE'
    }
  })
}

/* ------------------------------- AI 助手 ------------------------------- */

export async function askAi(question = '') {
  // 大模型推理较慢，单独放宽前端超时（后端读超时 30s）
  const res = await post('/ai/ask', { question }, { timeout: 45000 })
  return {
    question,
    answer: res.answer || '',
    suggestions: res.suggestions || [],
    // 模型接入后追加的字段：小程序保持非流式，仅透传模式与降级标记
    mode: res.mode || 'rule',
    model: res.model || '',
    degraded: res.degraded !== false,
    degradedReason: res.degradedReason || '',
    tools: res.tools || []
  }
}

export async function getAiData() {
  const [overview, today, suggestions] = await Promise.all([
    get('/home/overview'),
    get('/attendance/today'),
    get('/ai/suggestions', {}, { silent: true }).catch(() => [])
  ])
  const att = overview.attendance || {}
  const tip = {
    title: '今日提示',
    content: `本月出勤率 ${round1(att.rate)}%，正常出勤 ${att.monthNormal || 0} 次、迟到 ${att.monthLate || 0} 次。${today.reminder || ''}`,
    time: hm(today.signInTime) ? `${hm(today.signInTime)} 更新` : '实时更新'
  }
  const functions = []
  ;(suggestions || []).forEach((q) => {
    const ui = AI_FUNC_UI.find((f) => f.words.some((w) => String(q).indexOf(w) > -1))
    if (!ui || functions.some((f) => f.key === ui.key)) return
    functions.push({
      key: ui.key,
      name: ui.name,
      desc: String(q).length > 10 ? `${String(q).slice(0, 10)}…` : String(q),
      icon: ui.icon,
      color: ui.color,
      bg: ui.bg,
      url: ui.url
    })
  })
  return { tip, functions: functions.length ? functions : AI_FUNC_FALLBACK }
}

/* ------------------------------- 首页 / 个人中心 / 教师工作台 ------------------------------- */

export async function getHomeMenus() {
  const user = await currentUser()
  return { user, menus: HOME_MENUS }
}

export async function getProfileStats() {
  const now = new Date()
  const months = [4, 3, 2, 1, 0].map((i) => new Date(now.getFullYear(), now.getMonth() - i, 1))
  const user = await currentUser()
  const [overview, grades, leaves, ...monthly] = await Promise.all([
    get('/home/overview'),
    get('/grades/my', {}, { silent: true }).catch(() => ({ list: [] })),
    get('/leaves/my', { page: 1, size: 1 }, { silent: true }).catch(() => ({ total: 0 })),
    ...months.map((d) => get('/attendance/my', { month: ym(d) }, { silent: true }).catch(() => null))
  ])
  const att = overview.attendance || {}
  const avgScore = round1((overview.grade && overview.grade.avgScore) || 0)
  const stats = {
    attendanceRate: round1(att.rate),
    avgScore,
    courseCount: (grades.list || []).length,
    leaveCount: leaves.total || 0,
    trend: {
      categories: months.map((d) => `${d.getMonth() + 1}月`),
      series: [
        {
          name: '出勤率',
          color: '#3AAC6E',
          data: monthly.map((m) => round1(m && m.summary ? m.summary.rate : 0))
        },
        // 后端没有按月的平均分数据，这里用本学期平均分作为参照线
        { name: '平均分', color: '#3981ED', data: months.map(() => avgScore), dual: true }
      ]
    }
  }
  return { user, stats }
}

/**
 * 教师工作台：后端未提供教师工作台接口，使用当前用户信息 + 本人学期数据 + 本地入口降级
 */
export async function getTeacherData() {
  const [user, grades] = await Promise.all([
    currentUser(),
    get('/grades/my', {}, { silent: true }).catch(() => ({ list: [] }))
  ])
  const terms = Array.from(new Set((grades.list || []).map((g) => g.semester).filter(Boolean))).sort().reverse()
  const semesters = terms.length ? terms.map(semesterText) : [currentSemester().text]
  return { semesters, current: semesters[0], menus: TEACHER_MENUS, user }
}