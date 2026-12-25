<template>
  <el-container class="layout">
    <el-aside width="220px" class="aside">
      <div class="logo">
        <el-icon><Van /></el-icon>
        <span>智慧租车系统</span>
      </div>
      <el-menu
        :default-active="route.path"
        router
        background-color="#001529"
        text-color="#a6adb4"
        active-text-color="#fff"
        class="menu"
      >
        <el-menu-item v-for="item in menus" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.title }}</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header-title">{{ headerTitle }}</div>
        <el-dropdown @command="handleCommand">
          <span class="user-info">
            <el-avatar :size="30">{{ userStore.nickname.charAt(0) }}</el-avatar>
            <span class="username">{{ userStore.nickname }}</span>
            <el-tag size="small" :type="roleTagType" style="margin-left: 6px">{{ roleText }}</el-tag>
            <el-icon style="margin-left: 4px"><ArrowDown /></el-icon>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>

      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '../store/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const allMenus = [
  { path: '/dashboard', title: '首页', icon: 'HomeFilled', roles: null },
  { path: '/cars', title: '车辆浏览', icon: 'Van', roles: null },
  { path: '/orders', title: '我的订单', icon: 'List', roles: ['USER'] },
  { path: '/contracts', title: '合同', icon: 'Document', roles: null },
  { path: '/chat', title: '智能客服', icon: 'ChatDotRound', roles: null },
  { path: '/admin/users', title: '用户管理', icon: 'User', roles: ['ADMIN'] },
  { path: '/admin/cars', title: '车辆管理', icon: 'Van', roles: ['ADMIN'] },
  { path: '/admin/orders', title: '订单管理', icon: 'Tickets', roles: ['ADMIN', 'SERVICE'] },
  { path: '/admin/kb', title: '知识库管理', icon: 'Collection', roles: ['ADMIN', 'SERVICE'] },
  { path: '/admin/backup', title: '数据备份', icon: 'FolderOpened', roles: ['ADMIN'] }
]

const isUser = computed(() => userStore.role === 'USER')

const menus = computed(() =>
  allMenus
    .filter(m => !m.roles || m.roles.includes(userStore.role))
    .map(m => (m.path === '/contracts' ? { ...m, title: isUser.value ? '我的合同' : '合同管理' } : m))
)

const headerTitle = computed(() => {
  if (route.path === '/contracts') return isUser.value ? '我的合同' : '合同管理'
  if (route.path === '/admin/orders') return '订单管理'
  if (route.path === '/admin/cars') return '车辆管理'
  if (route.path === '/admin/kb') return '知识库管理'
  return route.meta.title || ''
})

const roleText = computed(() => {
  switch (userStore.role) {
    case 'ADMIN': return '管理员'
    case 'SERVICE': return '客服'
    case 'USER': return '用户'
    default: return ''
  }
})

const roleTagType = computed(() => {
  switch (userStore.role) {
    case 'ADMIN': return 'danger'
    case 'SERVICE': return 'warning'
    default: return 'info'
  }
})

function handleCommand(cmd) {
  if (cmd === 'logout') {
    userStore.logout()
    router.push('/login')
  }
}
</script>

<style scoped>
.layout { height: 100%; }
.aside {
  background: #001529;
  overflow: hidden;
}
.logo {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #fff;
  font-size: 17px;
  font-weight: 600;
}
.menu { border-right: none; }
.header {
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
}
.header-title { font-size: 16px; font-weight: 600; color: #303133; }
.user-info {
  display: flex;
  align-items: center;
  cursor: pointer;
  outline: none;
}
.username { margin-left: 8px; color: #303133; }
.main { background: #f5f7fa; }
</style>
