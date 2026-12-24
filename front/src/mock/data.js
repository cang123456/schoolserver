/** 本地 mock 假数据（后端未启动时的完整演示数据） */

export const user = {
  name: '张明',
  gender: '男',
  studentNo: '2023010358',
  className: '计算机2301班',
  college: '信息与管理科学学院',
  major: '计算机科学与技术',
  phone: '138****6621',
  avatarText: '张'
}

export const todayAttendance = {
  date: '2026-12-21',
  weekday: '周一',
  deadline: '08:00',
  tip: '智能提醒：今日 08:00 前完成签到',
  signInDone: true,
  signInTime: '07:52',
  signOutDone: false,
  signOutTime: '',
  location: '河南农业大学龙子湖校区·教学楼A',
  wifi: 'iHNAU-Stu',
  course: '高等数学（A）'
}

export const reminders = [
  {
    id: 1,
    icon: 'clock',
    color: '#3AAC6E',
    title: '高等数学（A）08:00 开始上课',
    desc: '教学楼A-302，请提前 10 分钟到教室',
    time: '08:00'
  },
  {
    id: 2,
    icon: 'location',
    color: '#3981ED',
    title: '今日签到地点已更新',
    desc: '当前定位为龙子湖校区教学楼A',
    time: '07:40'
  },
  {
    id: 3,
    icon: 'alert',
    color: '#F5A93C',
    title: '本周有 1 次迟到记录',
    desc: '点击查看考勤报表明细',
    time: '昨天'
  }
]

export const checkinActions = [
  { id: 'location-in', name: '定位签到', icon: 'location', color: '#3AAC6E', bg: '#EAF7F0' },
  { id: 'attendance-in', name: '考勤签到', icon: 'list', color: '#3AAC6E', bg: '#EAF7F0' },
  { id: 'location-out', name: '定位签退', icon: 'location', color: '#3981ED', bg: '#EAF2FF' },
  { id: 'scan', name: '扫码签到', icon: 'scan', color: '#F5A93C', bg: '#FFF4E3' },
  { id: 'face', name: '人脸签到', icon: 'face', color: '#F5A93C', bg: '#FFF4E3' },
  { id: 'one-key', name: '一键签到', icon: 'check-circle', color: '#3981ED', bg: '#EAF2FF' }
]

export const attendanceStatistics = {
  month: '2026年12月',
  rate: 92.6,
  abnormal: 6,
  late: 2,
  early: 1,
  absent: 1,
  leave: 2,
  trend: {
    categories: ['第1周', '第2周', '第3周', '第4周', '第5周', '第6周'],
    series: [
      {
        name: '出勤率',
        color: '#3AAC6E',
        data: [88, 92, 90, 95, 93, 97]
      },
      {
        name: '异常次数',
        color: '#F5A93C',
        data: [3, 2, 4, 1, 2, 0],
        dual: true
      }
    ]
  }
}

export const reportRecords = [
  {
    id: 1,
    name: '张明',
    className: '计算机2301班',
    course: '高等数学（A）',
    type: '迟到',
    status: '迟到',
    date: '2026-12-18',
    time: '08:12'
  },
  {
    id: 2,
    name: '李梦瑶',
    className: '计算机2301班',
    course: '数据结构',
    type: '早退',
    status: '早退',
    date: '2026-12-18',
    time: '15:48'
  },
  {
    id: 3,
    name: '王浩然',
    className: '计算机2302班',
    course: '大学英语',
    type: '缺勤',
    status: '缺勤',
    date: '2026-12-17',
    time: '10:02'
  },
  {
    id: 4,
    name: '陈思远',
    className: '计算机2301班',
    course: '计算机组成原理',
    type: '迟到',
    status: '迟到',
    date: '2026-12-17',
    time: '09:35'
  },
  {
    id: 5,
    name: '赵一诺',
    className: '计算机2303班',
    course: '数据库原理',
    type: '请假',
    status: '请假',
    date: '2026-12-16',
    time: '全天'
  },
  {
    id: 6,
    name: '刘子豪',
    className: '计算机2302班',
    course: '体育（三）',
    type: '缺勤',
    status: '缺勤',
    date: '2026-12-16',
    time: '14:05'
  },
  {
    id: 7,
    name: '张明',
    className: '计算机2301班',
    course: '数据结构',
    type: '早退',
    status: '早退',
    date: '2026-12-15',
    time: '11:42'
  }
]

export const attendanceWeeks = [
  {
    label: '本周',
    range: '2026-12-21 ~ 2026-12-27',
    categories: ['周一', '周二', '周三', '周四', '周五', '周六', '周日'],
    signIn: [52, 48, 55, 46, 50, 0, 0],
    signOut: [45, 40, 48, 38, 44, 0, 0]
  },
  {
    label: '上周',
    range: '2026-12-14 ~ 2026-12-20',
    categories: ['周一', '周二', '周三', '周四', '周五', '周六', '周日'],
    signIn: [58, 41, 50, 44, 47, 0, 0],
    signOut: [50, 36, 42, 40, 41, 0, 0]
  },
  {
    label: '第15周',
    range: '2026-12-07 ~ 2026-12-13',
    categories: ['周一', '周二', '周三', '周四', '周五', '周六', '周日'],
    signIn: [44, 47, 42, 53, 49, 0, 0],
    signOut: [38, 41, 36, 47, 43, 0, 0]
  }
]

export const monthlySummary = {
  month: '2026年12月',
  normal: 20,
  late: 2,
  absent: 1,
  leave: 1,
  rate: 92.6
}

export const classrooms = [
  {
    id: 1,
    building: '教学楼A',
    room: 'A302',
    capacity: 60,
    equipment: '投影 · 空调',
    status: '可用',
    temp: '24℃',
    openText: '当前开放',
    floor: '3层'
  },
  {
    id: 2,
    building: '教学楼A',
    room: 'A405',
    capacity: 80,
    equipment: '投影 · 空调 · 智慧黑板',
    status: '紧张',
    temp: '25℃',
    openText: '当前开放',
    floor: '4层'
  },
  {
    id: 3,
    building: '教学楼B',
    room: 'B201',
    capacity: 45,
    equipment: '投影 · 风扇',
    status: '可用',
    temp: '23℃',
    openText: '当前开放',
    floor: '2层'
  },
  {
    id: 4,
    building: '教学楼B',
    room: 'B508',
    capacity: 120,
    equipment: '投影 · 空调 · 音响',
    status: '可用',
    temp: '24℃',
    openText: '当前开放',
    floor: '5层'
  },
  {
    id: 5,
    building: '实验楼C',
    room: 'C106',
    capacity: 40,
    equipment: '电脑 · 空调',
    status: '紧张',
    temp: '22℃',
    openText: '当前开放',
    floor: '1层'
  },
  {
    id: 6,
    building: '图书馆',
    room: 'D301 自习室',
    capacity: 200,
    equipment: '空调 · 插座',
    status: '可用',
    temp: '24℃',
    openText: '当前开放',
    floor: '3层'
  }
]

export const freeRoomFilters = [
  { key: 'building', label: '教学楼', value: '教学楼A', options: ['全部', '教学楼A', '教学楼B', '实验楼C'] },
  { key: 'period', label: '时间段', value: '08:00-10:00', options: ['08:00-10:00', '10:00-12:00', '14:00-16:00', '16:00-18:00'] },
  { key: 'capacity', label: '容量', value: '全部', options: ['全部', '40人以上', '60人以上', '100人以上'] }
]

export const freeRooms = [
  { id: 1, building: '教学楼A', room: 'A201', capacity: 60, period: '08:00-10:00', status: '可选' },
  { id: 2, building: '教学楼A', room: 'A306', capacity: 45, period: '10:00-12:00', status: '可选' },
  { id: 3, building: '教学楼B', room: 'B103', capacity: 120, period: '14:00-16:00', status: '可选' },
  { id: 4, building: '教学楼B', room: 'B402', capacity: 80, period: '08:00-10:00', status: '可选' },
  { id: 5, building: '实验楼C', room: 'C205', capacity: 40, period: '16:00-18:00', status: '可选' }
]

export const grades = [
  {
    id: 1,
    name: '高等数学（A）',
    credit: 5,
    score: 92,
    level: 'A',
    type: '必修',
    teacher: '王建国',
    detail: { usual: 90, mid: 88, final: 94 }
  },
  {
    id: 2,
    name: '数据结构',
    credit: 4,
    score: 88,
    level: 'B+',
    type: '必修',
    teacher: '李红梅',
    detail: { usual: 92, mid: 84, final: 88 }
  },
  {
    id: 3,
    name: '大学英语（三）',
    credit: 3,
    score: 85,
    level: 'B+',
    type: '必修',
    teacher: 'Sarah',
    detail: { usual: 88, mid: 82, final: 85 }
  },
  {
    id: 4,
    name: '计算机组成原理',
    credit: 3.5,
    score: 79,
    level: 'B',
    type: '必修',
    teacher: '赵志刚',
    detail: { usual: 82, mid: 76, final: 79 }
  },
  {
    id: 5,
    name: '数据库原理',
    credit: 3,
    score: 94,
    level: 'A',
    type: '选修',
    teacher: '孙倩',
    detail: { usual: 95, mid: 92, final: 94 }
  },
  {
    id: 6,
    name: '创新创业实践',
    credit: 2,
    score: 96,
    level: 'A',
    type: '选修',
    teacher: '周晓东',
    detail: { usual: 96, mid: 95, final: 96 }
  }
]

export const warningInfo = {
  semester: '2026-2027学年第一学期',
  termCount: 2,
  total: 3,
  list: [
    { id: 1, title: '《计算机组成原理》成绩偏低', level: '中度', time: '2026-12-10' },
    { id: 2, title: '本月缺勤已达 1 次', level: '轻度', time: '2026-12-08' },
    { id: 3, title: '学分进度落后计划 2 学分', level: '轻度', time: '2026-11-26' }
  ],
  trend: {
    categories: ['9月', '10月', '11月', '12月'],
    series: [
      { name: '绩点', color: '#3981ED', data: [3.2, 3.35, 3.5, 3.62] },
      { name: '预警次数', color: '#7B6CF6', data: [1, 2, 1, 0], dual: true }
    ]
  }
}

export const detailStats = {
  month: '2026年12月',
  rate: 92.6,
  abnormal: 6,
  normalDays: 20,
  abnormalDays: 6,
  analysis: {
    categories: ['第1周', '第2周', '第3周', '第4周', '第5周', '第6周'],
    series: [
      { name: '正常出勤', color: '#3AAC6E', data: [22, 24, 21, 26, 23, 25] },
      { name: '异常次数', color: '#3981ED', data: [3, 2, 4, 1, 2, 0], dual: true }
    ]
  }
}

export const gpaData = {
  avgGpa: 3.62,
  credits: 86,
  rank: '专业前 18%',
  trend: {
    categories: ['大一上', '大一下', '大二上', '本学期'],
    series: [
      { name: '平均分', color: '#3AAC6E', data: [82, 85, 87, 89] },
      { name: '绩点', color: '#3981ED', data: [3.2, 3.35, 3.5, 3.62], dual: true }
    ]
  }
}

export const leaves = [
  {
    id: 1,
    type: '事假',
    start: '2026-12-05 08:00',
    end: '2026-12-05 18:00',
    reason: '家中有事需回家处理',
    status: '已通过',
    statusColor: '#3AAC6E'
  },
  {
    id: 2,
    type: '病假',
    start: '2026-11-18 08:00',
    end: '2026-11-19 18:00',
    reason: '感冒发烧，医生建议休息',
    status: '已通过',
    statusColor: '#3AAC6E'
  },
  {
    id: 3,
    type: '公假',
    start: '2026-11-06 14:00',
    end: '2026-11-06 18:00',
    reason: '参加校级程序设计竞赛',
    status: '待审批',
    statusColor: '#F5A93C'
  }
]

export const leaveTypes = [
  { id: 'personal', name: '事假', desc: '因个人事务需离校处理', icon: 'user', color: '#F5A93C', bg: '#FFF4E3' },
  { id: 'sick', name: '病假', desc: '因身体原因需就医或休息', icon: 'temp', color: '#3981ED', bg: '#EAF2FF' },
  { id: 'public', name: '公假', desc: '因学校公派任务请假', icon: 'award', color: '#3AAC6E', bg: '#EAF7F0' },
  { id: 'other', name: '其他', desc: '其他特殊情况说明', icon: 'doc', color: '#7B6CF6', bg: '#F0EEFE' }
]

export const aiTip = {
  title: '今日提示',
  content:
    '你本月出勤率 92.6%，比上月提升 2.1%。建议提前 10 分钟到教学楼A-302，今日 08:00 高等数学（A）需签到。',
  time: '07:40 更新'
}

export const aiFunctions = [
  { key: 'grade', name: '成绩查询', desc: '查本学期成绩', icon: 'award', color: '#3981ED', bg: '#EAF2FF', url: '/pages/grade/index' },
  { key: 'room', name: '空教室', desc: '找自习教室', icon: 'school', color: '#3AAC6E', bg: '#EAF7F0', url: '/pages/classroom/index' },
  { key: 'leave', name: '请假申请', desc: '在线提交请假', icon: 'doc', color: '#F5A93C', bg: '#FFF4E3', url: '/pages/leave/index' },
  { key: 'course', name: '课程表', desc: '本周课程安排', icon: 'grid', color: '#7B6CF6', bg: '#F0EEFE', url: '/pages/free-room/index' }
]

export const aiAnswer =
  '根据你的学习数据：本月出勤率 92.6%，平均绩点 3.62，其中《计算机组成原理》79 分偏低。建议优先复习组成原理第 6、7 章，并预约周三 14:00 的空教室 A306 自习。'

export const homeMenus = [
  { key: 'attendance', name: '我的考勤', icon: 'clock', url: '/pages/my-attendance/index' },
  { key: 'leave', name: '我的请假', icon: 'doc', url: '/pages/leave/index' },
  { key: 'grade', name: '成绩查询', icon: 'award', url: '/pages/grade/index' },
  { key: 'classroom', name: '空教室查询', icon: 'school', url: '/pages/classroom/index' },
  { key: 'message', name: '消息通知', icon: 'bell', url: '/pages/warning/index' },
  { key: 'warning', name: '学业预警', icon: 'alert', url: '/pages/detail/index' },
  { key: 'setting', name: '设置', icon: 'settings', url: '/pages/ai/index' }
]

export const teacherMenus = [
  { key: 'students', name: '学生名单', icon: 'users', tag: '', url: '/pages/detail/index' },
  { key: 'input', name: '成绩录入', icon: 'edit', tag: '待录入 12', tagType: 'blue', url: '/pages/grade/index' },
  { key: 'approve', name: '请假审批', icon: 'check-circle', tag: '3', tagType: 'red', url: '/pages/leave/index' },
  { key: 'center', name: '学生中心', icon: 'user', tag: '', url: '/pages/profile/index' }
]

export const semesters = ['2026-2027学年第一学期', '2025-2026学年第二学期', '2025-2026学年第一学期']

export const profileStats = {
  attendanceRate: 92.6,
  avgScore: 87,
  courseCount: 8,
  leaveCount: 3,
  trend: {
    categories: ['9月', '10月', '11月', '12月', '本月'],
    series: [
      { name: '出勤率', color: '#3AAC6E', data: [86, 89, 91, 93, 92.6] },
      { name: '平均分', color: '#3981ED', data: [84, 87, 83, 89, 86], dual: true }
    ]
  }
}