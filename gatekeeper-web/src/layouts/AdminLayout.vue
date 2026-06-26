<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowDown,
  Connection,
  Document,
  Fold,
  Expand,
  HomeFilled,
  Monitor,
  Notebook,
  Setting,
  SwitchButton,
  User,
  UserFilled,
} from '@element-plus/icons-vue'
import ChangePasswordDialog from '@/components/ChangePasswordDialog.vue'
import { logout, getCurrentUser } from '@/api/auth'
import type { AdminUser } from '@/types'
import type { Component } from 'vue'

interface MenuItem {
  index: string
  title: string
  icon: Component
}

interface MenuGroup {
  index: string
  title: string
  icon: Component
  children: { index: string; title: string }[]
}

const route = useRoute()
const router = useRouter()
const collapsed = ref(false)
const currentUser = ref<AdminUser | null>(null)
const changePasswordVisible = ref(false)

const menuItems: MenuItem[] = [
  { index: '/', title: '运行概览', icon: HomeFilled },
  { index: '/routes', title: '路由管理', icon: Connection },
  { index: '/error-config', title: '全局错误页', icon: Document },
  { index: '/users', title: '用户管理', icon: UserFilled },
]

const logMenuGroup: MenuGroup = {
  index: '/logs',
  title: '系统日志',
  icon: Notebook,
  children: [
    { index: '/logs/live', title: '实时日志' },
    { index: '/logs/login', title: '登录日志' },
    { index: '/logs/download', title: '日志下载' },
  ],
}

const settingsMenu: MenuItem = {
  index: '/settings',
  title: '系统设置',
  icon: Setting,
}

const activeMenu = computed(() => {
  if (route.path.startsWith('/logs')) {
    return route.path
  }
  return route.path
})

const logsMenuOpen = computed(() => route.path.startsWith('/logs'))
const asideWidth = computed(() => (collapsed.value ? '64px' : '200px'))
const fillHeight = computed(() => Boolean(route.meta.fillHeight || route.path.startsWith('/logs/live')))

async function loadUser() {
  currentUser.value = await getCurrentUser()
}

async function handleLogout() {
  await logout()
  router.push({ name: 'login' })
}

loadUser()
</script>

<template>
  <el-container class="admin-layout">
    <el-aside :width="asideWidth" class="aside">
      <div class="brand" :class="{ collapsed }">
        <el-icon :size="22" color="var(--el-color-primary)"><Monitor /></el-icon>
        <span v-show="!collapsed" class="brand-text">Gatekeeper</span>
      </div>

      <el-scrollbar class="menu-scroll">
        <el-menu
          :default-active="activeMenu"
          :default-openeds="logsMenuOpen ? [logMenuGroup.index] : []"
          :collapse="collapsed"
          :collapse-transition="false"
          router
          class="side-menu"
        >
          <el-menu-item v-for="item in menuItems" :key="item.index" :index="item.index">
            <el-icon><component :is="item.icon" /></el-icon>
            <template #title>{{ item.title }}</template>
          </el-menu-item>

          <el-sub-menu :index="logMenuGroup.index">
            <template #title>
              <el-icon><component :is="logMenuGroup.icon" /></el-icon>
              <span>{{ logMenuGroup.title }}</span>
            </template>
            <el-menu-item
              v-for="child in logMenuGroup.children"
              :key="child.index"
              :index="child.index"
            >
              {{ child.title }}
            </el-menu-item>
          </el-sub-menu>

          <el-menu-item :index="settingsMenu.index">
            <el-icon><component :is="settingsMenu.icon" /></el-icon>
            <template #title>{{ settingsMenu.title }}</template>
          </el-menu-item>
        </el-menu>
      </el-scrollbar>
    </el-aside>

    <el-container class="main-container">
      <el-header class="header" height="56px">
        <div class="header-left">
          <el-button text circle @click="collapsed = !collapsed">
            <el-icon :size="18">
              <Fold v-if="!collapsed" />
              <Expand v-else />
            </el-icon>
          </el-button>
        </div>
        <div class="header-right">
          <el-dropdown trigger="click">
            <el-button text>
              <el-icon><User /></el-icon>
              <span class="username">{{ currentUser?.username || '管理员' }}</span>
              <el-icon class="el-icon--right"><ArrowDown /></el-icon>
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="changePasswordVisible = true">
                  修改密码
                </el-dropdown-item>
                <el-dropdown-item divided @click="handleLogout">
                  <el-icon><SwitchButton /></el-icon>
                  退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="main" :class="{ 'main--fill': fillHeight }">
        <router-view />
      </el-main>
    </el-container>

    <ChangePasswordDialog v-model="changePasswordVisible" />
  </el-container>
</template>

<style scoped>
.admin-layout {
  height: 100vh;
  overflow: hidden;
  background: #ffffff;
}

.aside {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: var(--el-bg-color);
  border-right: 1px solid var(--el-border-color-light);
  transition: width 0.2s;
  overflow: hidden;
  flex-shrink: 0;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 56px;
  padding: 0 16px;
  border-bottom: 1px solid var(--el-border-color-lighter);
  flex-shrink: 0;
}

.brand.collapsed {
  justify-content: center;
  padding: 0;
}

.brand-text {
  font-size: 15px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  white-space: nowrap;
}

.menu-scroll {
  flex: 1;
  min-height: 0;
}

.side-menu {
  border-right: none;
}

.main-container {
  flex: 1;
  min-width: 0;
  min-height: 0;
  flex-direction: column;
  overflow: hidden;
}

.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-shrink: 0;
  background: var(--el-bg-color);
  border-bottom: 1px solid var(--el-border-color-light);
  padding: 0 16px;
  z-index: 10;
}

.header-left {
  display: flex;
  align-items: center;
}

.header-right {
  display: flex;
  align-items: center;
}

.username {
  margin-left: 4px;
}

.main {
  flex: 1;
  min-height: 0;
  padding: 16px 20px 24px;
  background: #ffffff;
  overflow-x: hidden;
  overflow-y: auto;
}

.main--fill {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  padding-bottom: 16px;
}

.main--fill > :deep(*) {
  flex: 1;
  min-height: 0;
}
</style>
