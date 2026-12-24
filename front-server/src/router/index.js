import { createRouter, createWebHistory } from 'vue-router'
import { usePermissionStore } from '@/store/permission'
import { registerMenuRoutes, resetMenuRoutes } from './dynamic'

/** 静态路由作为兜底：后端菜单接口异常时仍可访问既有页面 */
const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: { title: '登录', public: true }
  },
  {
    path: '/',
    name: 'Layout',
    component: () => import('@/layout/index.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: { title: '工作台', breadcrumb: ['首页', '工作台'] }
      },
      {
        path: 'student',
        name: 'Student',
        component: () => import('@/views/student/index.vue'),
        meta: { title: '学生管理', breadcrumb: ['用户管理', '学生管理'] }
      },
      {
        path: 'teacher',
        name: 'Teacher',
        component: () => import('@/views/teacher/index.vue'),
        meta: { title: '教师管理', breadcrumb: ['用户管理', '教师管理'] }
      },
      {
        path: 'class',
        name: 'Class',
        component: () => import('@/views/class/index.vue'),
        meta: { title: '班级管理', breadcrumb: ['教学管理', '班级管理'] }
      },
      {
        path: 'course',
        name: 'Course',
        component: () => import('@/views/course/index.vue'),
        meta: { title: '课程管理', breadcrumb: ['教学管理', '课程管理'] }
      },
      {
        path: 'grade',
        name: 'Grade',
        component: () => import('@/views/grade/index.vue'),
        meta: { title: '成绩管理', breadcrumb: ['教学管理', '成绩管理'] }
      },
      {
        path: 'classroom',
        name: 'Classroom',
        component: () => import('@/views/classroom/index.vue'),
        meta: { title: '教室管理', breadcrumb: ['教学管理', '教室管理'] }
      },
      {
        path: 'attendance/record',
        name: 'AttendanceRecord',
        component: () => import('@/views/attendance/record.vue'),
        meta: { title: '考勤记录', breadcrumb: ['考勤管理', '考勤记录'] }
      },
      {
        path: 'attendance/rule',
        name: 'AttendanceRule',
        component: () => import('@/views/attendance/rule.vue'),
        meta: { title: '考勤规则', breadcrumb: ['考勤管理', '考勤规则'] }
      },
      {
        path: 'attendance/report',
        name: 'AttendanceReport',
        component: () => import('@/views/attendance/report.vue'),
        meta: { title: '考勤报表', breadcrumb: ['考勤管理', '考勤报表'] }
      },
      {
        path: 'leave',
        name: 'Leave',
        component: () => import('@/views/leave/index.vue'),
        meta: { title: '请假审批', breadcrumb: ['考勤管理', '请假审批'] }
      },
      {
        path: 'warning',
        name: 'Warning',
        component: () => import('@/views/warning/index.vue'),
        meta: { title: '学业预警', breadcrumb: ['学生事务', '学业预警'] }
      },
      {
        path: 'notice',
        name: 'Notice',
        component: () => import('@/views/notice/index.vue'),
        meta: { title: '通知公告', breadcrumb: ['学生事务', '通知公告'] }
      },
      {
        path: 'ai',
        name: 'Ai',
        component: () => import('@/views/ai/index.vue'),
        meta: { title: 'AI 助手', breadcrumb: ['智能助手', 'AI 助手'] }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/profile/index.vue'),
        meta: { title: '个人中心', breadcrumb: ['系统设置', '个人中心'] }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/404.vue'),
    meta: { title: '页面不存在', public: true }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

const TITLE = import.meta.env.VITE_APP_TITLE || '河南农大智慧考勤与校园服务系统'

router.beforeEach(async (to, from, next) => {
  document.title = to.meta.title ? `${to.meta.title} · ${TITLE}` : TITLE
  const token = localStorage.getItem('token')

  // 未登录：清理动态路由，仅放行登录页等公开页面
  if (!token) {
    resetMenuRoutes(router)
    if (to.meta.public) {
      next()
      return
    }
    next({ path: '/login', query: { redirect: to.fullPath } })
    return
  }

  // 已登录但尚未加载菜单：先拉取菜单与权限，注册动态路由后重新解析当前地址
  const permission = usePermissionStore()
  if (!permission.loaded) {
    await permission.loadAccess()
    registerMenuRoutes(router, permission.menus)
    next({ ...to, replace: true })
    return
  }

  if (to.path === '/login') {
    next('/dashboard')
    return
  }
  next()
})

export default router