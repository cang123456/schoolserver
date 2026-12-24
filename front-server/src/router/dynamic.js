/**
 * 动态路由：把后端菜单树转换为 vue-router 路由
 * 组件路径来自 sys_menu.component，如 system/role/index -> views/system/role/index.vue
 */
const viewModules = import.meta.glob('../views/**/*.vue')

const notFoundView = () => import('../views/404.vue')

/** 已动态注册的路由名，退出登录时统一移除 */
const addedRouteNames = new Set()

const resolveView = (component) => {
  if (!component) return notFoundView
  return viewModules[`../views/${component}.vue`] || notFoundView
}

/** /system/role -> SystemRole */
const routeName = (path) =>
  (path || '')
    .replace(/^\//, '')
    .split('/')
    .filter(Boolean)
    .map((seg) => seg.charAt(0).toUpperCase() + seg.slice(1))
    .join('') || 'Unknown'

/** 递归展开菜单树，只保留有组件的菜单（M 目录仅用于分组，F 按钮不生成路由） */
export function buildMenuRoutes(menus, parentTitles = []) {
  const routes = []
  for (const node of menus || []) {
    const title = node.menuName || ''
    if (node.menuType === 'C' && node.component) {
      routes.push({
        path: node.path,
        name: routeName(node.path),
        component: resolveView(node.component),
        meta: {
          title,
          breadcrumb: [...parentTitles, title],
          icon: node.icon || '',
          perms: node.perms || ''
        }
      })
    }
    if (Array.isArray(node.children) && node.children.length) {
      const nextParents = node.menuType === 'M' ? [...parentTitles, title] : parentTitles
      routes.push(...buildMenuRoutes(node.children, nextParents))
    }
  }
  return routes
}

/** 把菜单路由挂到布局路由下；已存在的静态路由跳过，避免重名覆盖 */
export function registerMenuRoutes(router, menus) {
  for (const route of buildMenuRoutes(menus)) {
    if (router.hasRoute(route.name)) continue
    router.addRoute('Layout', route)
    addedRouteNames.add(route.name)
  }
}

/** 退出登录或切换账号时清理动态路由 */
export function resetMenuRoutes(router) {
  for (const name of addedRouteNames) {
    if (router.hasRoute(name)) router.removeRoute(name)
  }
  addedRouteNames.clear()
}