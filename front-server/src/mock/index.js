/**
 * mock 调度器
 * 按 (method, url) 匹配，在内存数据上完成分页 / 过滤 / 增删改，
 * 返回与真实后端完全一致的结构：{ code, msg, data }
 */
import { db, nextId, todayStr, formatDate, formatDateTime } from './data'

const routes = []
const define = (method, path, handler) => {
  routes.push({ method, parts: path.split('/').filter(Boolean), handler })
}

function matchRoute(method, parts) {
  for (const route of routes) {
    if (route.method !== method || route.parts.length !== parts.length) continue
    const params = {}
    let matched = true
    for (let i = 0; i < route.parts.length; i++) {
      const seg = route.parts[i]
      if (seg.startsWith(':')) params[seg.slice(1)] = decodeURIComponent(parts[i])
      else if (seg !== parts[i]) {
        matched = false
        break
      }
    }
    if (matched) return { route, params }
  }
  return null
}

const ok = (data = null) => ({ code: 200, msg: 'success', data })
const fail = (msg, code = 500) => ({ code, msg, data: null })

function paginate(list, params = {}) {
  const current = Number(params.current || params.page || 1)
  const size = Number(params.size || 10)
  const start = (current - 1) * size
  return {
    records: list.slice(start, start + size),
    total: list.length,
    size,
    current,
    pages: Math.ceil(list.length / (size || 1))
  }
}

const has = (value, keyword) => String(value ?? '').toLowerCase().includes(String(keyword).toLowerCase())
const likeAny = (row, fields, keyword) => !keyword || fields.some((f) => has(row[f], keyword))

const sortById = (list) => [...list].sort((a, b) => Number(a.id) - Number(b.id))

function sortByTimeDesc(list, field) {
  return [...list].sort((a, b) => {
    const x = String(a[field] || '')
    const y = String(b[field] || '')
    return x < y ? 1 : x > y ? -1 : Number(b.id) - Number(a.id)
  })
}

const nowDateTime = () => formatDateTime(new Date())
const sessionName = () => (db.session && db.session.realName) || '系统管理员'

/** 后端分页 SQL 只 select 部分列，这里按后端实际返回字段裁剪，保证结构一致 */
const ATTENDANCE_FIELDS = [
  'id', 'studentId', 'studentName', 'studentNo', 'classId', 'className',
  'courseId', 'courseName', 'attendDate', 'checkType', 'status', 'checkTime', 'location', 'device'
]
const LEAVE_FIELDS = [
  'id', 'studentId', 'studentName', 'studentNo', 'classId', 'className',
  'leaveType', 'reason', 'startTime', 'endTime', 'days', 'status', 'createTime'
]
const WARNING_FIELDS = [
  'id', 'studentId', 'studentName', 'studentNo', 'classId', 'className',
  'warningType', 'level', 'content', 'status', 'createTime'
]

const mapFields = (list, fields) =>
  list.map((row) => fields.reduce((acc, field) => {
    acc[field] = row[field] === undefined ? null : row[field]
    return acc
  }, {}))



/* ============================== 认证 ============================== */
define('post', '/auth/login', (p, q, body) => {
  const user = db.accounts.find((a) => a.username === body.username && a.password === body.password)
  if (!user) return fail('用户名或密码错误', 400)
  const { password, ...info } = user
  db.session = info
  return ok({ token: `mock-token-${user.username}-${Date.now()}`, user: info })
})

define('get', '/auth/info', (p, q, body, ctx) => {
  if (db.session) return ok(db.session)
  // 刷新页面后 mock 内存中的 session 丢失，从 token 中还原用户
  const token = String((ctx.headers && (ctx.headers.Authorization || ctx.headers.authorization)) || '')
  const username = /^mock-token-(.+?)-\d+$/.exec(token)?.[1]
  const user = db.accounts.find((a) => a.username === username)
  if (!user) return fail('登录已过期，请重新登录', 401)
  const { password, ...info } = user
  db.session = info
  return ok(info)
})

define('post', '/auth/logout', () => {
  db.session = null
  return ok(null)
})

/* ============================== 工作台 ============================== */
/** 后端统计口径：仅统计签到（IN）记录 */
const inRecords = () => db.attendanceRecords.filter((r) => r.checkType === 'IN')

function recordsByRange(startDate, endDate, classId) {
  return inRecords().filter((r) => {
    if (startDate && r.attendDate < startDate) return false
    if (endDate && r.attendDate > endDate) return false
    if (classId && Number(r.classId) !== Number(classId)) return false
    return true
  })
}

const rate = (normal, total) => (total ? Number(((normal / total) * 100).toFixed(1)) : 0)

define('get', '/dashboard/overview', () => {
  const todayRecords = inRecords().filter((r) => r.attendDate === todayStr())
  const normal = todayRecords.filter((r) => r.status === 'NORMAL').length
  return ok({
    studentCount: db.students.length,
    teacherCount: db.teachers.length,
    classCount: db.classes.length,
    todayCheckCount: todayRecords.length,
    attendanceRate: rate(normal, todayRecords.length),
    leavePending: db.leaves.filter((l) => l.status === 'PENDING').length,
    warningCount: db.warnings.filter((w) => w.status === 'PENDING').length
  })
})

define('get', '/dashboard/trend', (p, params) => {
  const span = Math.min(Number(params.days || 7) > 0 ? Number(params.days || 7) : 7, 30)
  const result = []
  for (let i = span - 1; i >= 0; i--) {
    const d = new Date()
    d.setDate(d.getDate() - i)
    const date = formatDate(d)
    const list = inRecords().filter((r) => r.attendDate === date)
    result.push({
      date,
      normal: list.filter((r) => r.status === 'NORMAL').length,
      late: list.filter((r) => r.status === 'LATE').length,
      absent: list.filter((r) => r.status === 'ABSENT').length
    })
  }
  return ok(result)
})

define('get', '/dashboard/distribution', () => {
  const list = inRecords()
  const count = (status) => list.filter((r) => r.status === status).length
  return ok([
    { name: '正常出勤', value: count('NORMAL') },
    { name: '迟到', value: count('LATE') },
    { name: '早退', value: count('EARLY') },
    { name: '缺勤', value: count('ABSENT') },
    { name: '请假', value: count('LEAVE') }
  ])
})

/* ============================== 学生 ============================== */
const refreshClassCount = () => {
  db.classes.forEach((c) => {
    c.studentCount = db.students.filter((s) => Number(s.classId) === Number(c.id)).length
  })
}

const fillClassInfo = (row) => {
  const cls = db.classes.find((c) => Number(c.id) === Number(row.classId))
  if (!cls) return row
  return { ...row, className: cls.className, college: cls.college, major: cls.major }
}

define('get', '/students', (p, params) => {
  const list = db.students.filter(
    (s) =>
      likeAny(s, ['realName', 'studentNo', 'username'], params.keyword) &&
      (!params.classId || Number(s.classId) === Number(params.classId))
  )
  return ok(paginate(sortById(list), params))
})
define('post', '/students', (p, q, body) => {
  if (!body.username) return fail('请填写登录账号', 400)
  if (db.students.some((s) => s.username === body.username)) return fail('登录账号已存在', 400)
  const row = fillClassInfo({
    ...body,
    id: nextId(db.students),
    status: body.status === undefined || body.status === null ? 1 : body.status,
    createTime: nowDateTime()
  })
  db.students.push(row)
  refreshClassCount()
  return ok(null)
})
define('put', '/students/:id', (p, q, body) => {
  const index = db.students.findIndex((s) => Number(s.id) === Number(p.id))
  if (index < 0) return fail('学生不存在', 404)
  if (body.username && db.students.some((s) => s.username === body.username && Number(s.id) !== Number(p.id))) {
    return fail('登录账号已存在', 400)
  }
  db.students[index] = fillClassInfo({ ...db.students[index], ...body, id: db.students[index].id })
  refreshClassCount()
  return ok(null)
})
define('delete', '/students/:id', (p) => {
  const index = db.students.findIndex((s) => Number(s.id) === Number(p.id))
  if (index < 0) return fail('学生不存在', 404)
  db.students.splice(index, 1)
  refreshClassCount()
  return ok(null)
})

/* ============================== 教师 ============================== */
define('get', '/teachers', (p, params) => {
  const list = db.teachers.filter((t) => likeAny(t, ['realName', 'teacherNo', 'college'], params.keyword))
  return ok(paginate(sortById(list), params))
})
define('post', '/teachers', (p, q, body) => {
  if (!body.username) return fail('请填写登录账号', 400)
  if (db.teachers.some((t) => t.username === body.username)) return fail('登录账号已存在', 400)
  const row = {
    id: nextId(db.teachers),
    username: body.username,
    realName: body.realName || '',
    gender: body.gender || '男',
    teacherNo: body.studentNo || body.teacherNo || '',
    title: body.title || '',
    college: body.college || '',
    phone: body.phone || '',
    email: body.email || '',
    status: body.status === undefined || body.status === null ? 1 : body.status,
    createTime: nowDateTime()
  }
  db.teachers.push(row)
  return ok(null)
})
define('put', '/teachers/:id', (p, q, body) => {
  const index = db.teachers.findIndex((t) => Number(t.id) === Number(p.id))
  if (index < 0) return fail('教师不存在', 404)
  const old = db.teachers[index]
  if (body.username && db.teachers.some((t) => t.username === body.username && Number(t.id) !== Number(p.id))) {
    return fail('登录账号已存在', 400)
  }
  db.teachers[index] = {
    ...old,
    ...body,
    teacherNo: body.studentNo || body.teacherNo || old.teacherNo,
    id: old.id,
    createTime: old.createTime
  }
  delete db.teachers[index].studentNo
  return ok(null)
})
define('delete', '/teachers/:id', (p) => {
  const index = db.teachers.findIndex((t) => Number(t.id) === Number(p.id))
  if (index < 0) return fail('教师不存在', 404)
  db.teachers.splice(index, 1)
  return ok(null)
})

/* ============================== 班级 ============================== */
define('get', '/classes/all', () =>
  ok(sortById(db.classes).map((c) => ({ id: c.id, className: c.className })))
)
define('get', '/classes', (p, params) => {
  const list = db.classes.filter((c) =>
    likeAny(c, ['className', 'college', 'major', 'headTeacherName'], params.keyword)
  )
  return ok(paginate(sortById(list), params))
})
define('post', '/classes', (p, q, body) => {
  const teacher = db.teachers.find((t) => Number(t.id) === Number(body.headTeacherId))
  const row = {
    ...body,
    id: nextId(db.classes),
    headTeacherName: teacher ? teacher.realName : '',
    studentCount: 0,
    createTime: nowDateTime()
  }
  db.classes.push(row)
  return ok(null)
})
define('put', '/classes/:id', (p, q, body) => {
  const index = db.classes.findIndex((c) => Number(c.id) === Number(p.id))
  if (index < 0) return fail('班级不存在', 404)
  const teacher = db.teachers.find((t) => Number(t.id) === Number(body.headTeacherId))
  db.classes[index] = {
    ...db.classes[index],
    ...body,
    headTeacherName: teacher ? teacher.realName : '',
    id: db.classes[index].id
  }
  return ok(null)
})
define('delete', '/classes/:id', (p) => {
  const index = db.classes.findIndex((c) => Number(c.id) === Number(p.id))
  if (index < 0) return fail('班级不存在', 404)
  if (db.students.some((s) => Number(s.classId) === Number(p.id))) return fail('该班级下仍有学生，无法删除', 400)
  db.classes.splice(index, 1)
  return ok(null)
})

/* ============================== 课程 ============================== */
define('get', '/courses', (p, params) => {
  const list = db.courses.filter(
    (c) =>
      likeAny(c, ['courseName', 'courseCode', 'teacherName'], params.keyword) &&
      (!params.semester || c.semester === params.semester) &&
      (!params.classId || Number(c.classId) === Number(params.classId))
  )
  return ok(paginate(sortById(list), params))
})
define('post', '/courses', (p, q, body) => {
  const teacher = db.teachers.find((t) => Number(t.id) === Number(body.teacherId))
  const cls = db.classes.find((c) => Number(c.id) === Number(body.classId))
  const row = {
    ...body,
    id: nextId(db.courses),
    teacherName: teacher ? teacher.realName : '',
    className: cls ? cls.className : '',
    createTime: nowDateTime()
  }
  db.courses.push(row)
  return ok(null)
})
define('put', '/courses/:id', (p, q, body) => {
  const index = db.courses.findIndex((c) => Number(c.id) === Number(p.id))
  if (index < 0) return fail('课程不存在', 404)
  const old = db.courses[index]
  const teacher = db.teachers.find((t) => Number(t.id) === Number(body.teacherId))
  const cls = db.classes.find((c) => Number(c.id) === Number(body.classId))
  db.courses[index] = {
    ...old,
    ...body,
    teacherName: teacher ? teacher.realName : old.teacherName,
    className: cls ? cls.className : old.className,
    id: old.id,
    createTime: old.createTime
  }
  return ok(null)
})
define('delete', '/courses/:id', (p) => {
  const index = db.courses.findIndex((c) => Number(c.id) === Number(p.id))
  if (index < 0) return fail('课程不存在', 404)
  db.courses.splice(index, 1)
  return ok(null)
})

/* ============================== 考勤记录 ============================== */
define('get', '/attendance/records', (p, params) => {
  const list = db.attendanceRecords.filter(
    (r) =>
      likeAny(r, ['studentName', 'studentNo', 'courseName'], params.keyword) &&
      (!params.status || r.status === params.status) &&
      (!params.startDate || r.attendDate >= params.startDate) &&
      (!params.endDate || r.attendDate <= params.endDate) &&
      (!params.courseId || Number(r.courseId) === Number(params.courseId)) &&
      (!params.classId || Number(r.classId) === Number(params.classId))
  )
  return ok(paginate(mapFields(sortByTimeDesc(list, 'attendDate'), ATTENDANCE_FIELDS), params))
})
define('post', '/attendance/records', (p, q, body) => {
  if (!body.studentId) return fail('请选择学生', 400)
  const stu = db.students.find((s) => Number(s.id) === Number(body.studentId))
  const course = db.courses.find((c) => Number(c.id) === Number(body.courseId))
  const attendDate = body.attendDate || todayStr()
  const row = {
    id: nextId(db.attendanceRecords),
    studentId: stu ? stu.id : body.studentId,
    studentName: stu ? stu.realName : '',
    studentNo: stu ? stu.studentNo : '',
    classId: stu ? stu.classId : body.classId || null,
    className: stu ? stu.className : body.className || '',
    courseId: course ? course.id : body.courseId || null,
    courseName: course ? course.courseName : '',
    attendDate,
    checkType: body.checkType || 'IN',
    status: body.status || 'NORMAL',
    checkTime: body.checkTime || `${attendDate} ${nowDateTime().slice(11)}`,
    location: body.location || '',
    device: body.device || '',
    remark: body.remark || ''
  }
  db.attendanceRecords.unshift(row)
  return ok(null)
})
define('put', '/attendance/records/:id', (p, q, body) => {
  const index = db.attendanceRecords.findIndex((r) => Number(r.id) === Number(p.id))
  if (index < 0) return fail('考勤记录不存在', 404)
  const old = db.attendanceRecords[index]
  const stu = db.students.find((s) => Number(s.id) === Number(body.studentId))
  const course = db.courses.find((c) => Number(c.id) === Number(body.courseId))
  db.attendanceRecords[index] = {
    ...old,
    ...body,
    studentId: stu ? stu.id : old.studentId,
    studentName: stu ? stu.realName : old.studentName,
    studentNo: stu ? stu.studentNo : old.studentNo,
    classId: stu ? stu.classId : old.classId,
    className: stu ? stu.className : old.className,
    courseId: course ? course.id : old.courseId,
    courseName: course ? course.courseName : old.courseName,
    attendDate: body.attendDate || old.attendDate,
    id: old.id
  }
  return ok(null)
})
define('delete', '/attendance/records/:id', (p) => {
  const index = db.attendanceRecords.findIndex((r) => Number(r.id) === Number(p.id))
  if (index < 0) return fail('考勤记录不存在', 404)
  db.attendanceRecords.splice(index, 1)
  return ok(null)
})

/* ---------- 考勤统计 ---------- */
define('get', '/attendance/statistics', (p, params) => {
  const list = recordsByRange(params.startDate, params.endDate, params.classId)
  const count = (status) => list.filter((r) => r.status === status).length
  const summary = {
    total: list.length,
    normal: count('NORMAL'),
    late: count('LATE'),
    early: count('EARLY'),
    absent: count('ABSENT'),
    leave: count('LEAVE'),
    rate: rate(count('NORMAL') + count('LATE') + count('EARLY'), list.length)
  }

  const dateMap = new Map()
  list.forEach((r) => {
    if (!dateMap.has(r.attendDate)) {
      dateMap.set(r.attendDate, {
        date: r.attendDate,
        normal: 0,
        late: 0,
        early: 0,
        absent: 0,
        leaveCount: 0,
        total: 0
      })
    }
    const item = dateMap.get(r.attendDate)
    item.total += 1
    if (r.status === 'NORMAL') item.normal += 1
    else if (r.status === 'LATE') item.late += 1
    else if (r.status === 'EARLY') item.early += 1
    else if (r.status === 'ABSENT') item.absent += 1
    else if (r.status === 'LEAVE') item.leaveCount += 1
  })
  const trend = [...dateMap.values()].sort((a, b) => a.date.localeCompare(b.date))

  const classMap = new Map()
  list.forEach((r) => {
    if (!classMap.has(r.className)) {
      classMap.set(r.className, { className: r.className, total: 0, normal: 0, late: 0, early: 0, absent: 0, rate: 0 })
    }
    const item = classMap.get(r.className)
    item.total += 1
    if (r.status === 'NORMAL') item.normal += 1
    else if (r.status === 'LATE') item.late += 1
    else if (r.status === 'EARLY') item.early += 1
    else if (r.status === 'ABSENT') item.absent += 1
  })
  const byClass = [...classMap.values()]
    .map((c) => ({ ...c, rate: rate(c.normal + c.late + c.early, c.total) }))
    .sort((a, b) => b.total - a.total)

  const details = paginate(mapFields(sortByTimeDesc(list, 'attendDate'), ATTENDANCE_FIELDS), params)

  return ok({ summary, trend, byClass, details })
})

/* ---------- 考勤规则 ---------- */
define('get', '/attendance/rules', () => ok(sortById(db.attendanceRules)))
define('put', '/attendance/rules/:id', (p, q, body) => {
  const index = db.attendanceRules.findIndex((r) => Number(r.id) === Number(p.id))
  if (index < 0) return fail('规则不存在', 404)
  db.attendanceRules[index] = { ...db.attendanceRules[index], ...body, id: db.attendanceRules[index].id }
  return ok(null)
})

/* ============================== 请假 ============================== */
define('get', '/leaves', (p, params) => {
  const list = db.leaves.filter(
    (l) =>
      (!params.status || l.status === params.status) &&
      (!params.classId || Number(l.classId) === Number(params.classId)) &&
      likeAny(l, ['studentName', 'studentNo', 'reason'], params.keyword)
  )
  return ok(paginate(mapFields(sortByTimeDesc(list, 'createTime'), LEAVE_FIELDS), params))
})
define('put', '/leaves/:id/approve', (p, q, body) => {
  const row = db.leaves.find((l) => Number(l.id) === Number(p.id))
  if (!row) return fail('请假记录不存在', 404)
  row.status = body.status
  row.approveRemark = body.approveRemark || ''
  row.approverName = sessionName()
  row.approveTime = nowDateTime()
  return ok(null)
})

/* ============================== 成绩 ============================== */
const calcGpa = (score) => Number(Math.min(5, Math.max(1, (score - 50) / 10)).toFixed(2))

define('get', '/grades/distribution', () => {
  const buckets = [
    { name: '90-100', min: 90, max: 100 },
    { name: '80-89', min: 80, max: 89 },
    { name: '70-79', min: 70, max: 79 },
    { name: '60-69', min: 60, max: 69 },
    { name: '<60', min: 0, max: 59 }
  ]
  return ok(
    buckets.map((b) => ({
      name: b.name,
      value: db.grades.filter((g) => Number(g.score) >= b.min && Number(g.score) <= b.max).length
    }))
  )
})
define('get', '/grades', (p, params) => {
  const list = db.grades.filter(
    (g) =>
      likeAny(g, ['studentName', 'studentNo', 'courseName'], params.keyword) &&
      (!params.semester || g.semester === params.semester) &&
      (!params.courseId || Number(g.courseId) === Number(params.courseId)) &&
      (!params.classId || Number(g.classId) === Number(params.classId))
  )
  return ok(paginate(sortById(list), params))
})
define('post', '/grades', (p, q, body) => {
  if (!body.studentId || !body.courseId) return fail('请选择学生与课程', 400)
  if (body.score === undefined || body.score === null) return fail('请填写分数', 400)
  const stu = db.students.find((s) => Number(s.id) === Number(body.studentId))
  const course = db.courses.find((c) => Number(c.id) === Number(body.courseId))
  const row = {
    id: nextId(db.grades),
    studentId: body.studentId,
    studentName: stu ? stu.realName : '',
    studentNo: stu ? stu.studentNo : '',
    classId: stu ? stu.classId : null,
    className: stu ? stu.className : '',
    courseId: body.courseId,
    courseName: course ? course.courseName : '',
    credit: course ? course.credit : null,
    score: body.score,
    gpa: body.gpa === undefined || body.gpa === null || body.gpa === '' ? calcGpa(body.score) : body.gpa,
    examType: body.examType || '期末',
    semester: body.semester || ''
  }
  db.grades.push(row)
  return ok(null)
})
define('put', '/grades/:id', (p, q, body) => {
  const index = db.grades.findIndex((g) => Number(g.id) === Number(p.id))
  if (index < 0) return fail('成绩记录不存在', 404)
  const old = db.grades[index]
  const stu = db.students.find((s) => Number(s.id) === Number(body.studentId))
  const course = db.courses.find((c) => Number(c.id) === Number(body.courseId))
  const scoreChanged = body.score !== undefined && body.score !== null
  const gpaFilled = body.gpa !== undefined && body.gpa !== null && body.gpa !== ''
  db.grades[index] = {
    ...old,
    ...body,
    studentName: stu ? stu.realName : old.studentName,
    studentNo: stu ? stu.studentNo : old.studentNo,
    classId: stu ? stu.classId : old.classId,
    className: stu ? stu.className : old.className,
    courseName: course ? course.courseName : old.courseName,
    credit: course ? course.credit : old.credit,
    gpa: gpaFilled ? body.gpa : scoreChanged ? calcGpa(body.score) : old.gpa,
    id: old.id
  }
  return ok(null)
})
define('delete', '/grades/:id', (p) => {
  const index = db.grades.findIndex((g) => Number(g.id) === Number(p.id))
  if (index < 0) return fail('成绩记录不存在', 404)
  db.grades.splice(index, 1)
  return ok(null)
})

/* ============================== 教室 ============================== */
define('get', '/classrooms/free', (p, params) => {
  const weekday = params.weekday === undefined || params.weekday === '' ? null : Number(params.weekday)
  const start = params.startSection === undefined || params.startSection === '' ? 1 : Number(params.startSection)
  const end = params.endSection === undefined || params.endSection === '' ? start : Number(params.endSection)
  if (end < start) return fail('结束节次不能早于开始节次', 400)

  const occupied = new Set(
    db.courses
      .filter((c) => weekday === null || Number(c.weekday) === weekday)
      .filter((c) => c.classroom && c.startSection !== null && c.endSection !== null)
      .filter((c) => Math.max(Number(c.startSection), start) <= Math.min(Number(c.endSection), end))
      .map((c) => c.classroom)
  )

  const rooms = db.classrooms
    .filter((c) => Number(c.status) === 1 && (!params.building || c.building === params.building))
    .sort((a, b) => {
      const x = `${a.building}${a.roomNo}`
      const y = `${b.building}${b.roomNo}`
      return x.localeCompare(y)
    })

  return ok(
    rooms
      .filter((room) => !occupied.has(room.roomNo))
      .map((room) => ({
        id: room.id,
        building: room.building,
        roomNo: room.roomNo,
        capacity: room.capacity,
        roomType: room.roomType,
        devices: room.devices,
        statusText: '可用'
      }))
  )
})
define('get', '/classrooms', (p, params) => {
  const list = db.classrooms.filter(
    (c) =>
      likeAny(c, ['building', 'roomNo', 'roomType'], params.keyword) &&
      (!params.building || c.building === params.building)
  )
  return ok(paginate(sortById(list), params))
})
define('post', '/classrooms', (p, q, body) => {
  const row = {
    ...body,
    id: nextId(db.classrooms),
    status: body.status === undefined || body.status === null ? 1 : body.status,
    createTime: nowDateTime()
  }
  db.classrooms.push(row)
  return ok(null)
})
define('put', '/classrooms/:id', (p, q, body) => {
  const index = db.classrooms.findIndex((c) => Number(c.id) === Number(p.id))
  if (index < 0) return fail('教室不存在', 404)
  db.classrooms[index] = { ...db.classrooms[index], ...body, id: db.classrooms[index].id }
  return ok(null)
})
define('delete', '/classrooms/:id', (p) => {
  const index = db.classrooms.findIndex((c) => Number(c.id) === Number(p.id))
  if (index < 0) return fail('教室不存在', 404)
  db.classrooms.splice(index, 1)
  return ok(null)
})

/* ============================== 学业预警 ============================== */
define('get', '/warnings', (p, params) => {
  const list = db.warnings.filter(
    (w) =>
      (!params.level || w.level === params.level) &&
      (!params.status || w.status === params.status) &&
      likeAny(w, ['studentName', 'studentNo'], params.keyword)
  )
  return ok(paginate(mapFields(sortByTimeDesc(list, 'createTime'), WARNING_FIELDS), params))
})
define('put', '/warnings/:id/handle', (p, q, body) => {
  const row = db.warnings.find((w) => Number(w.id) === Number(p.id))
  if (!row) return fail('预警记录不存在', 404)
  row.status = 'HANDLED'
  row.handleRemark = body.handleRemark || ''
  row.handleTime = nowDateTime()
  return ok(null)
})

/* ============================== 通知公告 ============================== */
define('get', '/notices', (p, params) => {
  const list = db.notices.filter(
    (n) => (!params.type || n.type === params.type) && likeAny(n, ['title', 'type', 'publisher'], params.keyword)
  )
  return ok(paginate(sortByTimeDesc(list, 'publishTime'), params))
})
define('post', '/notices', (p, q, body) => {
  const row = {
    ...body,
    id: nextId(db.notices),
    publisher: body.publisher || sessionName(),
    publishTime: body.publishTime || nowDateTime(),
    status: body.status === undefined || body.status === null ? 1 : body.status
  }
  db.notices.push(row)
  return ok(null)
})
define('put', '/notices/:id', (p, q, body) => {
  const index = db.notices.findIndex((n) => Number(n.id) === Number(p.id))
  if (index < 0) return fail('公告不存在', 404)
  db.notices[index] = { ...db.notices[index], ...body, id: db.notices[index].id }
  return ok(null)
})
define('delete', '/notices/:id', (p) => {
  const index = db.notices.findIndex((n) => Number(n.id) === Number(p.id))
  if (index < 0) return fail('公告不存在', 404)
  db.notices.splice(index, 1)
  return ok(null)
})

/* ============================== AI 助手 ============================== */
const AI_ANSWERS = [
  {
    keys: ['出勤', '考勤率', '统计'],
    answer:
      '根据近 7 天的考勤数据，全校平均出勤率为 92.6%，其中计科2021-1班以 96.8% 位居第一，园林2021-1班出勤率偏低（87.4%）。建议对出勤率低于 90% 的班级由班主任进行原因排查，重点关注迟到集中在第一节课的现象。'
  },
  {
    keys: ['请假', '审批'],
    answer:
      '当前共有 7 条待审批请假申请，其中 3 条为病假、2 条为事假。建议优先处理请假天数 ≥3 天的申请，并核对附件材料是否齐全。审批通过后系统会自动将该学生的考勤状态标记为「请假」，不计入缺勤。'
  },
  {
    keys: ['预警', '学业'],
    answer:
      '系统当前存在 9 条未处理学业预警，其中高级预警 3 条（累计缺勤 ≥10 次）。建议处理流程：① 班主任约谈并记录；② 通知家长；③ 制定帮扶计划并跟踪 2 周；④ 在「学业预警」页面填写处理意见后系统会标记为已处理。'
  },
  {
    keys: ['迟到', '早退'],
    answer:
      '近 7 天迟到共 138 人次，主要集中在 08:00-08:15 的早课时段；早退共 96 人次，多发生于周五下午。可考虑将签到窗口由 07:30-08:10 调整为 07:30-08:05，并把迟到阈值收紧至 5 分钟。'
  },
  {
    keys: ['教室', '空闲'],
    answer:
      '如需查询空闲教室，请进入「教室管理 → 空教室查询」，选择星期、起止节次与教学楼后查询。系统会结合课程表自动标记占用情况，空闲教室可直接用于补课或自习安排。'
  }
]

define('post', '/ai/ask', (p, q, body) => {
  const question = String(body.question || '')
  const hit = AI_ANSWERS.find((item) => item.keys.some((k) => question.includes(k)))
  if (hit) {
    return ok({
      answer: hit.answer,
      suggestions: ['查看考勤统计', '查看待审批请假', '查看学业预警']
    })
  }
  return ok({
    answer:
      '已收到你的问题：「' +
      question +
      '」。当前智慧考勤系统共管理 ' +
      db.students.length +
      ' 名学生、' +
      db.teachers.length +
      ' 名教师、' +
      db.classes.length +
      ' 个班级，考勤数据覆盖近 14 天。你可以继续问我出勤率统计、请假审批情况、学业预警处理建议，或查询空闲教室安排。',
    suggestions: ['出勤率统计', '请假审批情况', '空闲教室查询']
  })
})

/* ============================== 调度入口 ============================== */
const PUBLIC_PATHS = ['/auth/login']

/**
 * @param {{method:string,url:string,params?:object,data?:any,headers?:object}} config
 * @returns {Promise<{code:number,msg:string,data:any}>}
 */
export async function mockRequest(config) {
  const method = (config.method || 'get').toLowerCase()
  const rawUrl = String(config.url || '')
  const path = rawUrl.replace(/^\/api/, '').split('?')[0]
  const params = config.params || {}
  let body = config.data
  if (typeof body === 'string') {
    try {
      body = JSON.parse(body)
    } catch (e) {
      body = {}
    }
  }
  body = body || {}

  await new Promise((resolve) => setTimeout(resolve, 150 + Math.random() * 200))

  if (!PUBLIC_PATHS.includes(path)) {
    const auth = (config.headers && (config.headers.Authorization || config.headers.authorization)) || ''
    if (!auth) return fail('未登录或登录已过期', 401)
  }

  const parts = path.split('/').filter(Boolean)
  const found = matchRoute(method, parts)
  if (!found) return fail(`接口不存在：${method.toUpperCase()} ${path}`, 404)

  try {
    return found.route.handler(found.params, params, body, config)
  } catch (e) {
    return fail(e.message || '服务异常', 500)
  }
}