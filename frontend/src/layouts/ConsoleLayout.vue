<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { auth, roleLabels } from '../stores/auth'
import { toast } from '../stores/toast'

const route = useRoute()
const router = useRouter()
const mobileOpen = ref(false)

const navItems = computed(() => {
  const items = [
    { name: 'dashboard', label: '运营概览', icon: 'grid', roles: ['ADMIN'] },
    { name: 'workbench', label: '坐席工作台', icon: 'chat' },
    { name: 'tickets', label: '工单中心', icon: 'ticket' },
    { name: 'knowledge', label: '知识库', icon: 'book' },
    { name: 'agents', label: '坐席管理', icon: 'users', roles: ['ADMIN'] }
  ]
  return items.filter((item) => !item.roles || item.roles.includes(auth.state.profile?.role))
})

const pageTitle = computed(() => route.meta.title || '控制台')
const pageSub = computed(() => route.meta.sub || '')
const username = computed(() => auth.state.profile?.username || '未登录')
const roleLabel = computed(() => roleLabels[auth.state.profile?.role] || '访客')
const initial = computed(() => username.value.slice(0, 1).toUpperCase())

function logout() {
  auth.logout()
  toast.info('已退出登录')
  router.push({ name: 'login' })
}
</script>

<template>
  <div class="console">
    <aside class="sidebar" :class="{ 'is-open': mobileOpen }">
      <div class="sidebar__glow" />
      <router-link class="brand" to="/">
        <span class="brand__mark">
          <AppIcon name="sparkles" :size="18" />
        </span>
        <span class="brand__text">
          <strong>AICS</strong>
          <small>智能客服云</small>
        </span>
      </router-link>

      <nav class="nav">
        <p class="nav__label">工作区</p>
        <router-link
          v-for="item in navItems"
          :key="item.name"
          :to="{ name: item.name }"
          class="nav__item"
          active-class="is-active"
          @click="mobileOpen = false"
        >
          <AppIcon :name="item.icon" :size="18" />
          <span>{{ item.label }}</span>
        </router-link>
      </nav>

      <div class="sidebar__foot">
        <a class="nav__item nav__item--ghost" href="/doc.html" target="_blank" rel="noreferrer">
          <AppIcon name="shield" :size="18" />
          <span>接口文档</span>
          <AppIcon class="nav__external" name="external" :size="14" />
        </a>
        <div class="user">
          <span class="user__avatar">{{ initial }}</span>
          <span class="user__meta">
            <strong>{{ username }}</strong>
            <small>{{ roleLabel }}</small>
          </span>
          <button class="user__logout" title="退出登录" @click="logout">
            <AppIcon name="logout" :size="16" />
          </button>
        </div>
      </div>
    </aside>

    <div class="main">
      <header class="topbar">
        <button class="icon-btn topbar__menu" aria-label="打开菜单" @click="mobileOpen = true">
          <AppIcon name="menu" :size="18" />
        </button>
        <div class="topbar__title">
          <h1>{{ pageTitle }}</h1>
          <p v-if="pageSub">{{ pageSub }}</p>
        </div>
        <div class="topbar__actions">
          <span class="env-pill"><i class="dot dot--mint" />服务运行中</span>
          <router-link to="/" class="btn btn-ghost btn-sm">
            <AppIcon name="external" :size="14" />
            访客端
          </router-link>
        </div>
      </header>

      <main class="content scroll">
        <router-view v-slot="{ Component }">
          <Transition name="page" mode="out-in">
            <component :is="Component" />
          </Transition>
        </router-view>
      </main>
    </div>

    <Transition name="fade">
      <div v-if="mobileOpen" class="scrim" @click="mobileOpen = false" />
    </Transition>
  </div>
</template>

<style scoped>
.console {
  display: flex;
  height: 100vh;
  overflow: hidden;
  background: var(--canvas);
}

/* ---------- sidebar ---------- */
.sidebar {
  position: relative;
  z-index: 20;
  display: flex;
  flex-direction: column;
  width: 250px;
  flex: none;
  padding: 24px 18px 18px;
  background: #0b1224;
  color: #cbd2e6;
  overflow: hidden;
}

.sidebar__glow {
  position: absolute;
  top: -120px;
  left: -80px;
  width: 320px;
  height: 320px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(99, 102, 241, 0.35), transparent 68%);
  pointer-events: none;
}

.brand {
  position: relative;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 8px;
  color: #fff;
}

.brand__mark {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  border-radius: 12px;
  background: linear-gradient(140deg, #6366f1, #a855f7 60%, #ec4899);
  box-shadow: 0 10px 22px -10px rgba(124, 58, 237, 0.9);
}

.brand__text {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
}

.brand__text strong {
  font-size: 16px;
  font-weight: 750;
  letter-spacing: 0.06em;
}

.brand__text small {
  margin-top: 2px;
  font-size: 10.5px;
  color: #7f8aa8;
  letter-spacing: 0.16em;
}

.nav {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 4px;
  margin-top: 34px;
}

.nav__label {
  padding: 0 12px;
  margin-bottom: 8px;
  font-size: 10.5px;
  font-weight: 700;
  letter-spacing: 0.18em;
  color: #58627d;
  text-transform: uppercase;
}

.nav__item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 11px;
  height: 42px;
  padding: 0 12px;
  border-radius: 11px;
  color: #98a2bd;
  font-size: 13.5px;
  font-weight: 550;
  transition: color 0.18s ease, background 0.18s ease;
}

.nav__item:hover {
  color: #fff;
  background: rgba(255, 255, 255, 0.06);
}

.nav__item.is-active {
  color: #fff;
  background: linear-gradient(100deg, rgba(99, 102, 241, 0.28), rgba(124, 58, 237, 0.12));
  box-shadow: inset 0 0 0 1px rgba(129, 140, 248, 0.24);
}

.nav__item.is-active::before {
  content: "";
  position: absolute;
  left: -18px;
  top: 12px;
  bottom: 12px;
  width: 3px;
  border-radius: 0 3px 3px 0;
  background: linear-gradient(180deg, #818cf8, #e879f9);
}

.nav__external {
  margin-left: auto;
  opacity: 0.6;
}

.sidebar__foot {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: auto;
}

.nav__item--ghost {
  height: 38px;
  font-size: 12.5px;
}

.user {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 11px 12px;
  border-radius: 13px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.07);
}

.user__avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  flex: none;
  border-radius: 10px;
  background: linear-gradient(140deg, #6366f1, #a855f7);
  color: #fff;
  font-size: 14px;
  font-weight: 700;
}

.user__meta {
  display: flex;
  flex-direction: column;
  min-width: 0;
  line-height: 1.25;
}

.user__meta strong {
  overflow: hidden;
  color: #eef1fa;
  font-size: 12.5px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.user__meta small {
  margin-top: 1px;
  color: #7f8aa8;
  font-size: 10.5px;
}

.user__logout {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  margin-left: auto;
  border: 0;
  border-radius: 8px;
  background: transparent;
  color: #8590ad;
  transition: 0.18s ease;
}

.user__logout:hover {
  background: rgba(255, 255, 255, 0.08);
  color: #fff;
}

/* ---------- main ---------- */
.main {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-width: 0;
}

.topbar {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 20px 30px 16px;
  background: rgba(244, 246, 251, 0.82);
  backdrop-filter: blur(10px);
}

.topbar__menu {
  display: none;
}

.topbar__title h1 {
  font-size: 21px;
  font-weight: 750;
  letter-spacing: -0.02em;
}

.topbar__title p {
  margin-top: 3px;
  font-size: 12.5px;
  color: var(--ink-4);
}

.topbar__actions {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-left: auto;
}

.env-pill {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  height: 32px;
  padding: 0 13px;
  border: 1px solid var(--line);
  border-radius: 999px;
  background: #fff;
  color: var(--ink-3);
  font-size: 12px;
  font-weight: 600;
}

.content {
  flex: 1;
  padding: 6px 30px 34px;
  overflow-y: auto;
}

.scrim {
  display: none;
}

@media (max-width: 1080px) {
  .sidebar {
    position: fixed;
    inset: 0 auto 0 0;
    transform: translateX(-100%);
    transition: transform 0.26s cubic-bezier(0.22, 1, 0.36, 1);
    box-shadow: 30px 0 80px -30px rgba(11, 18, 36, 0.6);
  }

  .sidebar.is-open {
    transform: translateX(0);
  }

  .scrim {
    display: block;
    position: fixed;
    inset: 0;
    z-index: 15;
    background: rgba(11, 18, 36, 0.4);
    backdrop-filter: blur(3px);
  }

  .topbar__menu {
    display: inline-flex;
  }
}

@media (max-width: 720px) {
  .topbar {
    padding: 16px 18px 12px;
  }

  .topbar__actions .env-pill {
    display: none;
  }

  .content {
    padding: 4px 18px 26px;
  }
}
</style>
