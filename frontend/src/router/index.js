import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  { path: '/login', name: 'Login', component: () => import('../views/Login.vue'), meta: { title: '登录' } },
  { path: '/register', name: 'Register', component: () => import('../views/Register.vue'), meta: { title: '注册' } },
  {
    path: '/',
    component: () => import('../layout/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'Dashboard', component: () => import('../views/Dashboard.vue'), meta: { title: '首页', icon: 'HomeFilled' } },
      { path: 'cars', name: 'CarList', component: () => import('../views/CarList.vue'), meta: { title: '车辆浏览', icon: 'Van' } },
      { path: 'car/:id', name: 'CarDetail', component: () => import('../views/CarDetail.vue'), meta: { title: '车辆详情' } },
      { path: 'orders', name: 'MyOrders', component: () => import('../views/MyOrders.vue'), meta: { title: '我的订单', icon: 'List', roles: ['USER'] } },
      { path: 'contracts', name: 'Contracts', component: () => import('../views/Contracts.vue'), meta: { title: '合同', icon: 'Document' } },
      { path: 'chat', name: 'AiChat', component: () => import('../views/AiChat.vue'), meta: { title: '智能客服', icon: 'ChatDotRound' } },
      { path: 'admin/users', name: 'UserManage', component: () => import('../views/admin/UserManage.vue'), meta: { title: '用户管理', icon: 'User', roles: ['ADMIN'] } },
      { path: 'admin/cars', name: 'CarManage', component: () => import('../views/admin/CarManage.vue'), meta: { title: '车辆管理', icon: 'Van', roles: ['ADMIN'] } },
      { path: 'admin/orders', name: 'OrderManage', component: () => import('../views/admin/OrderManage.vue'), meta: { title: '订单管理', icon: 'Tickets', roles: ['ADMIN', 'SERVICE'] } },
      { path: 'admin/kb', name: 'KbManage', component: () => import('../views/admin/KbManage.vue'), meta: { title: '知识库管理', icon: 'Collection', roles: ['ADMIN', 'SERVICE'] } },
      { path: 'admin/backup', name: 'BackupManage', component: () => import('../views/admin/BackupManage.vue'), meta: { title: '数据备份', icon: 'FolderOpened', roles: ['ADMIN'] } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  document.title = (to.meta.title ? to.meta.title + ' - ' : '') + '智慧租车系统'
  const token = localStorage.getItem('token')
  if (to.path !== '/login' && to.path !== '/register' && !token) {
    next('/login')
    return
  }
  if ((to.path === '/login' || to.path === '/register') && token) {
    next('/dashboard')
    return
  }
  // 角色路由守卫：无权限的页面直接回到首页
  if (to.meta.roles && to.meta.roles.length) {
    let role = ''
    try {
      role = JSON.parse(localStorage.getItem('user') || 'null')?.role || ''
    } catch (e) {
      role = ''
    }
    if (!to.meta.roles.includes(role)) {
      next('/dashboard')
      return
    }
  }
  next()
})

export default router
