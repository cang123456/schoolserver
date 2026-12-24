/**
 * mock 假数据（中文校园场景）
 * 使用固定种子的伪随机数，保证每次刷新数据一致
 * 字段命名与后端实体 / 分页 SQL 返回结构逐字段一致
 */

const pad = (n, len = 2) => String(n).padStart(len, '0')

export const formatDate = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
export const formatDateTime = (d) =>
  `${formatDate(d)} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`

export const todayStr = () => formatDate(new Date())

let seed = 20261221
function rnd() {
  seed = (seed * 9301 + 49297) % 233280
  return seed / 233280
}
const int = (min, max) => Math.floor(rnd() * (max - min + 1)) + min
const pick = (arr) => arr[Math.floor(rnd() * arr.length)]

const SURNAMES = ['王', '李', '张', '刘', '陈', '杨', '赵', '黄', '周', '吴', '徐', '孙', '马', '朱', '胡', '郭', '何', '高', '林', '罗', '梁', '宋', '郑', '谢']
const GIVEN_1 = ['雨', '子', '明', '思', '浩', '嘉', '宇', '欣', '晨', '佳', '梦', '志', '文', '晓', '婉', '书', '泽', '梓', '若', '天']
const GIVEN_2 = ['涵', '轩', '琪', '然', '博', '彤', '航', '悦', '阳', '宁', '杰', '豪', '雪', '婷', '宇', '辰', '菲', '瑶', '磊', '鑫']

const usedNames = new Set()
function uniqueName() {
  for (let i = 0; i < 200; i++) {
    const name = pick(SURNAMES) + pick(GIVEN_1) + pick(GIVEN_2)
    if (!usedNames.has(name)) {
      usedNames.add(name)
      return name
    }
  }
  return pick(SURNAMES) + pick(GIVEN_1) + pick(GIVEN_2) + int(1, 9)
}

const phone = () => `1${pick(['3', '5', '7', '8', '9'])}${int(100000000, 999999999)}`
const dateOffset = (offsetDay) => {
  const d = new Date()
  d.setDate(d.getDate() + offsetDay)
  return d
}

/* ------------------------------ 教师 ------------------------------ */
const TEACHER_DEFS = [
  ['张建国', '信息与管理科学学院', '教授', '男'],
  ['李慧敏', '信息与管理科学学院', '副教授', '女'],
  ['王卫东', '信息与管理科学学院', '教授', '男'],
  ['刘春生', '农学院', '教授', '男'],
  ['陈晓芳', '动物医学院', '副教授', '女'],
  ['马长海', '机电工程学院', '教授', '男'],
  ['赵丽君', '食品科学技术学院', '讲师', '女'],
  ['郭立新', '林学院', '副教授', '男'],
  ['孙志远', '信息与管理科学学院', '讲师', '男'],
  ['周雅琴', '外国语学院', '讲师', '女'],
  ['吴鹏飞', '机电工程学院', '副教授', '男'],
  ['郑文博', '农学院', '讲师', '男'],
  ['胡小雪', '马克思主义学院', '助教', '女'],
  ['高振华', '体育学院', '副教授', '男']
]

export const teachers = TEACHER_DEFS.map((t, i) => ({
  id: i + 1,
  username: `T${1001 + i}`,
  realName: t[0],
  gender: t[3],
  teacherNo: `T${1001 + i}`,
  title: t[2],
  college: t[1],
  phone: phone(),
  email: `teacher${1001 + i}@hnau.edu.cn`,
  status: i === 13 ? 0 : 1,
  createTime: formatDateTime(dateOffset(-int(300, 900)))
}))

/* ------------------------------ 班级 ------------------------------ */
const CLASS_DEFS = [
  { className: '计科2021-1班', college: '信息与管理科学学院', major: '计算机科学与技术', gradeYear: 2021, headTeacherName: '张建国' },
  { className: '计科2021-2班', college: '信息与管理科学学院', major: '计算机科学与技术', gradeYear: 2021, headTeacherName: '李慧敏' },
  { className: '数据2022-1班', college: '信息与管理科学学院', major: '数据科学与大数据技术', gradeYear: 2022, headTeacherName: '王卫东' },
  { className: '农学2022-1班', college: '农学院', major: '农学', gradeYear: 2022, headTeacherName: '刘春生' },
  { className: '动医2023-1班', college: '动物医学院', major: '动物医学', gradeYear: 2023, headTeacherName: '陈晓芳' },
  { className: '机制2022-1班', college: '机电工程学院', major: '农业机械化及其自动化', gradeYear: 2022, headTeacherName: '马长海' },
  { className: '食安2023-1班', college: '食品科学技术学院', major: '食品质量与安全', gradeYear: 2023, headTeacherName: '赵丽君' },
  { className: '园林2021-1班', college: '林学院', major: '园林', gradeYear: 2021, headTeacherName: '郭立新' }
]

export const classes = CLASS_DEFS.map((c, i) => {
  const teacher = teachers.find((t) => t.realName === c.headTeacherName)
  return {
    id: i + 1,
    className: c.className,
    college: c.college,
    major: c.major,
    gradeYear: c.gradeYear,
    headTeacherId: teacher ? teacher.id : null,
    headTeacherName: c.headTeacherName,
    studentCount: 0,
    createTime: formatDateTime(dateOffset(-(400 - i * 5)))
  }
})

/* ------------------------------ 学生 ------------------------------ */
export const students = []
for (let i = 0; i < 48; i++) {
  const cls = classes[i % classes.length]
  const seq = Math.floor(i / classes.length) + 1
  const studentNo = `${cls.gradeYear}03${pad(classes.indexOf(cls) + 1)}${pad(seq)}`
  students.push({
    id: i + 1,
    username: studentNo,
    realName: uniqueName(),
    gender: rnd() > 0.45 ? '男' : '女',
    studentNo,
    classId: cls.id,
    className: cls.className,
    college: cls.college,
    major: cls.major,
    phone: phone(),
    email: `${studentNo}@stu.hnau.edu.cn`,
    status: rnd() > 0.94 ? 0 : 1,
    createTime: formatDateTime(dateOffset(-(300 + i)))
  })
}
classes.forEach((c) => {
  c.studentCount = students.filter((s) => s.classId === c.id).length
})

/* ------------------------------ 教室 ------------------------------ */
const BUILDINGS = ['龙子湖校区第一教学楼', '龙子湖校区第二教学楼', '文化路校区3号教学楼']
const ROOM_TYPES = ['普通教室', '多媒体教室', '机房', '实验室']
const DEVICES = [
  '智慧黑板、投影仪、空调',
  '投影仪、音响、空调',
  '86 寸一体机、空调',
  '计算机 60 台、投影仪、空调',
  '实验台、通风柜、投影仪'
]
export const classrooms = []
let roomId = 1
BUILDINGS.forEach((building) => {
  for (let floor = 1; floor <= 3; floor++) {
    for (let n = 1; n <= 3; n++) {
      classrooms.push({
        id: roomId++,
        building,
        roomNo: `${floor}${pad(n)}`,
        capacity: int(4, 12) * 10,
        roomType: pick(ROOM_TYPES),
        status: rnd() > 0.9 ? 0 : 1,
        devices: pick(DEVICES),
        createTime: formatDateTime(dateOffset(-int(120, 600)))
      })
    }
  }
})

/* ------------------------------ 课程 ------------------------------ */
const COURSE_DEFS = [
  ['C0101', '高等数学（上）', 4, 1, 1, 2],
  ['C0102', '大学英语（二）', 3, 2, 3, 4],
  ['C0201', '数据结构', 4, 1, 3, 4],
  ['C0202', '操作系统', 3.5, 3, 1, 2],
  ['C0203', '计算机网络', 3, 4, 5, 6],
  ['C0204', '数据库原理', 3, 2, 5, 6],
  ['C0301', '大数据分析技术', 3, 5, 3, 4],
  ['C0401', '作物栽培学', 3, 3, 3, 4],
  ['C0402', '植物生理学', 2.5, 4, 1, 2],
  ['C0501', '动物解剖学', 3, 1, 5, 6],
  ['C0601', '机械设计基础', 3.5, 2, 1, 2],
  ['C0701', '食品营养与卫生', 2.5, 5, 1, 2],
  ['C0801', '园林规划设计', 3, 4, 3, 4],
  ['C0901', '思想道德与法治', 2, 3, 5, 6],
  ['C1001', '体育与健康', 2, 5, 5, 6],
  ['C0205', '软件工程', 3, 3, 7, 8]
]
export const courses = COURSE_DEFS.map((c, i) => {
  const cls = classes[i % classes.length]
  const teacher = teachers[i % teachers.length]
  const room = classrooms[(i * 5) % classrooms.length]
  return {
    id: i + 1,
    courseCode: c[0],
    courseName: c[1],
    teacherId: teacher.id,
    teacherName: teacher.realName,
    classId: cls.id,
    className: cls.className,
    credit: c[2],
    semester: i % 3 === 0 ? '2024-2025-1' : '2024-2025-2',
    weekday: c[3],
    startSection: c[4],
    endSection: c[5],
    classroom: room.roomNo,
    createTime: formatDateTime(dateOffset(-int(60, 260)))
  }
})

/* ------------------------------ 考勤记录 ------------------------------ */
export const ATTENDANCE_STATUS = ['NORMAL', 'LATE', 'EARLY', 'ABSENT', 'LEAVE']
export const CHECK_TYPES = ['IN', 'OUT']

export const attendanceRecords = []
let recordId = 1

function pushRecord(stu, course, dateStr, checkType, status, checkTime) {
  attendanceRecords.push({
    id: recordId++,
    studentId: stu.id,
    studentName: stu.realName,
    studentNo: stu.studentNo,
    classId: stu.classId,
    className: stu.className,
    courseId: course.id,
    courseName: course.courseName,
    attendDate: dateStr,
    checkType,
    status,
    checkTime,
    location: pick(BUILDINGS),
    device: checkType === 'IN' ? '移动端定位签到' : '移动端定位签退'
  })
}

for (let d = 13; d >= 0; d--) {
  const day = dateOffset(-d)
  const dateStr = formatDate(day)
  students.forEach((stu) => {
    const course = pick(courses)
    const r = rnd()
    let status = 'NORMAL'
    if (r > 0.97) status = 'LEAVE'
    else if (r > 0.93) status = 'ABSENT'
    else if (r > 0.86) status = 'LATE'
    else if (r > 0.83) status = 'EARLY'

    if (status === 'ABSENT' || status === 'LEAVE') {
      pushRecord(stu, course, dateStr, 'IN', status, '')
      return
    }

    const hour = status === 'LATE' ? 8 : 7
    const minute = status === 'LATE' ? int(11, 35) : int(0, 59)
    pushRecord(stu, course, dateStr, 'IN', status, `${dateStr} ${pad(hour)}:${pad(minute)}:${pad(int(0, 59))}`)

    if (rnd() > 0.55) {
      const outStatus = rnd() > 0.9 ? 'EARLY' : 'NORMAL'
      const outHour = outStatus === 'EARLY' ? int(15, 16) : int(17, 18)
      pushRecord(
        stu,
        course,
        dateStr,
        'OUT',
        outStatus,
        `${dateStr} ${pad(outHour)}:${pad(int(0, 59))}:${pad(int(0, 59))}`
      )
    }
  })
}
attendanceRecords.sort((a, b) =>
  a.attendDate < b.attendDate ? 1 : a.attendDate > b.attendDate ? -1 : b.id - a.id
)

/* ------------------------------ 请假 ------------------------------ */
const LEAVE_TYPES = ['事假', '病假', '公假', '其他']
const LEAVE_REASONS = [
  '家中有事需回家处理，课程已与任课教师请假',
  '感冒发烧，校医院建议休息三天',
  '参加省级大学生程序设计竞赛，需请假外出',
  '陪同家人就医，无法按时到校',
  '参加学校组织的三下乡社会实践活动',
  '牙科手术，术后需静养',
  '参加教师资格证考试',
  '家中有老人病重，需回家探望',
  '脚踝扭伤，行动不便',
  '参加学院组织的学术会议'
]
export const leaves = []
for (let i = 0; i < 18; i++) {
  const stu = pick(students)
  const startOffset = -int(0, 20)
  const days = int(1, 5)
  const applyDay = dateOffset(startOffset - int(1, 3))
  const status = i < 7 ? 'PENDING' : i < 13 ? 'APPROVED' : 'REJECTED'
  const start = dateOffset(startOffset)
  const end = dateOffset(startOffset + days - 1)
  leaves.push({
    id: i + 1,
    studentId: stu.id,
    studentName: stu.realName,
    studentNo: stu.studentNo,
    classId: stu.classId,
    className: stu.className,
    leaveType: pick(LEAVE_TYPES),
    reason: LEAVE_REASONS[i % LEAVE_REASONS.length],
    startTime: `${formatDate(start)} 08:00:00`,
    endTime: `${formatDate(end)} 18:00:00`,
    days,
    attachment: i % 3 === 0 ? `请假证明_${stu.realName}.jpg` : '',
    status,
    approverName: status === 'PENDING' ? '' : '张建国',
    approveTime: status === 'PENDING' ? '' : formatDateTime(dateOffset(startOffset - 1)),
    approveRemark: status === 'APPROVED' ? '情况属实，同意请假' : status === 'REJECTED' ? '理由不充分，请补充证明材料' : '',
    createTime: formatDateTime(applyDay)
  })
}
leaves.sort((a, b) => (a.createTime < b.createTime ? 1 : a.createTime > b.createTime ? -1 : b.id - a.id))

/* ------------------------------ 成绩 ------------------------------ */
const SEMESTERS = ['2024-2025-1', '2024-2025-2']
const calcGpa = (score) => {
  const gpa = Math.min(5, Math.max(1, (score - 50) / 10))
  return Number(gpa.toFixed(2))
}
export const grades = []
for (let i = 0; i < 72; i++) {
  const stu = pick(students)
  const course = pick(courses)
  const score = int(42, 99)
  grades.push({
    id: i + 1,
    studentId: stu.id,
    studentName: stu.realName,
    studentNo: stu.studentNo,
    classId: stu.classId,
    className: stu.className,
    courseId: course.id,
    courseName: course.courseName,
    credit: course.credit,
    score,
    gpa: calcGpa(score),
    examType: score < 60 ? '补考' : rnd() > 0.75 ? '期中' : '期末',
    semester: pick(SEMESTERS)
  })
}

/* ------------------------------ 学业预警 ------------------------------ */
const WARNING_DEFS = [
  ['考勤预警', '本学期累计缺勤 12 次，出勤率低于 65%'],
  ['考勤预警', '连续 3 周早退，课堂参与度不足'],
  ['成绩预警', '本学期已挂科 3 门，学分绩点低于 1.5'],
  ['考勤预警', '长期未参加课堂考勤打卡，疑似代签'],
  ['成绩预警', '作业提交率低于 50%，平时成绩不合格'],
  ['学分预警', '学分绩点连续两学期低于 2.0']
]
export const warnings = []
for (let i = 0; i < 14; i++) {
  const stu = pick(students)
  const def = WARNING_DEFS[i % WARNING_DEFS.length]
  const pending = i < 9
  warnings.push({
    id: i + 1,
    studentId: stu.id,
    studentName: stu.realName,
    studentNo: stu.studentNo,
    classId: stu.classId,
    className: stu.className,
    warningType: def[0],
    level: i % 3 === 0 ? 'HIGH' : i % 3 === 1 ? 'MEDIUM' : 'LOW',
    content: def[1],
    status: pending ? 'PENDING' : 'HANDLED',
    handleRemark: pending ? '' : '已约谈学生并通知家长，制定学习帮扶计划',
    handleTime: pending ? '' : formatDateTime(dateOffset(-int(0, 5))),
    createTime: formatDateTime(dateOffset(-int(1, 20)))
  })
}
warnings.sort((a, b) => (a.createTime < b.createTime ? 1 : a.createTime > b.createTime ? -1 : b.id - a.id))

/* ------------------------------ 通知公告 ------------------------------ */
const NOTICE_DEFS = [
  ['关于开展 2025 年春季学期期中教学检查的通知', '通知', 1],
  ['智慧考勤系统人脸识别功能升级公告', '公告', 1],
  ['关于做好寒假前后学生安全教育工作的通知', '通知', 1],
  ['2025 届毕业生就业双选会报名开启', '通知', 1],
  ['关于开展"诚信考试"主题教育活动的通知', '通知', 1],
  ['国家奖学金评选结果公示', '公告', 1],
  ['清明节假期课程调整安排', '通知', 1],
  ['校园一卡通系统维护公告', '公告', 0],
  ['第十五届大学生科技文化艺术节招募通知', '通知', 0]
]
export const notices = NOTICE_DEFS.map((n, i) => ({
  id: i + 1,
  title: n[0],
  content: `${n[0]}。请各学院、各班级及时传达，认真组织落实。相关材料请于规定时间前报送教务处，联系电话：0371-63558000。`,
  type: n[1],
  publisher: i % 2 === 0 ? '教务处' : '学生工作处',
  publishTime: formatDateTime(dateOffset(-(i + 1) * 2)),
  status: n[2]
}))
notices.sort((a, b) => (a.publishTime < b.publishTime ? 1 : a.publishTime > b.publishTime ? -1 : b.id - a.id))

/* ------------------------------ 考勤规则 ------------------------------ */
export const attendanceRules = [
  {
    id: 1,
    ruleName: '理论课默认考勤规则',
    workStart: '07:30',
    workEnd: '08:10',
    lateMinutes: 10,
    earlyMinutes: 15,
    wifiName: 'HNAU-Campus',
    address: '龙子湖校区第一教学楼',
    radius: 200,
    enable: 1
  },
  {
    id: 2,
    ruleName: '实验课考勤规则',
    workStart: '13:30',
    workEnd: '14:10',
    lateMinutes: 5,
    earlyMinutes: 20,
    wifiName: 'HNAU-Lab',
    address: '龙子湖校区第二教学楼',
    radius: 150,
    enable: 1
  }
]

/* ------------------------------ 账号 ------------------------------ */
/** 登录返回的 user 与后端 selectUserDetail 一致：仅以下字段 */
export const accounts = [
  {
    username: 'admin',
    password: '123456',
    id: 1,
    realName: '系统管理员',
    role: 'admin',
    gender: '男',
    phone: '13503718866',
    email: 'admin@hnau.edu.cn',
    college: '教务处·信息中心',
    title: '系统管理员',
    status: 1
  },
  {
    username: 'teacher',
    password: '123456',
    id: 2,
    realName: '张建国',
    role: 'teacher',
    gender: '男',
    phone: '13603719922',
    email: 'teacher1001@hnau.edu.cn',
    college: '信息与管理科学学院',
    title: '教授',
    status: 1
  },
  {
    username: 'student',
    password: '123456',
    id: 3,
    realName: '王晓涵',
    role: 'student',
    gender: '女',
    phone: '13803713366',
    email: '2021030101@stu.hnau.edu.cn',
    college: '信息与管理科学学院',
    title: '',
    status: 1
  }
]

export const db = {
  students,
  teachers,
  classes,
  courses,
  attendanceRecords,
  leaves,
  grades,
  classrooms,
  warnings,
  notices,
  attendanceRules,
  accounts,
  session: null
}

export const nextId = (list) => list.reduce((max, item) => Math.max(max, Number(item.id) || 0), 0) + 1