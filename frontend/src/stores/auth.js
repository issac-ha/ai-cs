import { computed, reactive } from 'vue'
import { authApi } from '../api'
import { setToken } from '../api/client'

const PROFILE_KEY = 'aics.profile'

function readProfile() {
  try {
    return JSON.parse(localStorage.getItem(PROFILE_KEY) || 'null')
  } catch {
    return null
  }
}

const state = reactive({
  profile: readProfile()
})

function applyAuth(data) {
  // 登录态由服务端 Session 承载，本地只保留展示用的用户信息
  setToken('')
  state.profile = {
    userId: data.userId,
    enterpriseId: data.enterpriseId,
    enterpriseCode: data.enterpriseCode,
    username: data.username,
    role: data.role
  }
  localStorage.setItem(PROFILE_KEY, JSON.stringify(state.profile))
}

export const auth = {
  state,
  isLoggedIn: computed(() => Boolean(state.profile)),
  isAdmin: computed(() => state.profile?.role === 'ADMIN'),
  async login(payload) {
    applyAuth(await authApi.login(payload))
  },
  async register(payload) {
    applyAuth(await authApi.register(payload))
  },
  clear() {
    state.profile = null
    setToken('')
    localStorage.removeItem(PROFILE_KEY)
  },
  async logout() {
    try {
      await authApi.logout()
    } finally {
      auth.clear()
    }
  }
}

export const roleLabels = {
  ADMIN: '企业管理员',
  AGENT: '客服坐席'
}
