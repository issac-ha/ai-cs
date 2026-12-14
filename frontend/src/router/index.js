import { createRouter, createWebHistory } from 'vue-router'
import { getToken } from '../api/client'
import { auth } from '../stores/auth'

const routes = [
  {
    path: '/',
    name: 'visitor',
    component: () => import('../views/VisitorChat.vue'),
    meta: { title: '访客咨询' }
  },
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/LoginView.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/console',
    component: () => import('../layouts/ConsoleLayout.vue'),
    meta: { auth: true },
    children: [
      {
        path: '',
        name: 'dashboard',
        component: () => import('../views/DashboardView.vue'),
        meta: { title: '运营概览', sub: '今日服务运行情况一览', roles: ['ADMIN'] }
      },
      {
        path: 'workbench',
        name: 'workbench',
        component: () => import('../views/WorkbenchView.vue'),
        meta: { title: '坐席工作台', sub: '接待客户、回复消息与工单协同' }
      },
      {
        path: 'tickets',
        name: 'tickets',
        component: () => import('../views/TicketsView.vue'),
        meta: { title: '工单中心', sub: '跟踪问题从受理到解决的全过程' }
      },
      {
        path: 'knowledge',
        name: 'knowledge',
        component: () => import('../views/KnowledgeBaseView.vue'),
        meta: { title: '知识库', sub: '文档入库与检索效果验证' }
      },
      {
        path: 'agents',
        name: 'agents',
        component: () => import('../views/AgentsView.vue'),
        meta: { title: '坐席管理', sub: '账号与账号状态维护', roles: ['ADMIN'] }
      }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

function homeOf(role) {
  return role === 'ADMIN' ? 'dashboard' : 'workbench'
}

router.beforeEach((to) => {
  if (to.meta.auth && !getToken()) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }

  if (to.name === 'login' && getToken()) {
    return { name: homeOf(auth.state.profile?.role) }
  }

  const roles = to.meta.roles
  if (roles && auth.state.profile && !roles.includes(auth.state.profile.role)) {
    return { name: 'workbench' }
  }

  return true
})

router.afterEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} · AICS` : 'AICS · 智能客服工作台'
})

export default router
