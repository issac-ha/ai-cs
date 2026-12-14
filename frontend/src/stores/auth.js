import { computed, reactive } from 'vue'
import { authApi } from '../api'
import { getToken, setToken } from '../api/client'

const PROFILE_KEY = 'aics.profile'

function readProfile() {
  try {
    return JSON.parse(localStorage.getItem(PROFILE_KEY) || 'null')
  } catch {
    return null
  }
}

const state = reactive({
  token: getToken(),
  profile: readProfile()
})

function applyAuth(data) {
  state.token = data.token
  setToken(data.token)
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
  isLoggedIn: computed(() => Boolean(state.token)),
  isAdmin: computed(() => state.profile?.role === 'ADMIN'),
  async login(payload) {
    applyAuth(await authApi.login(payload))
  },
  async register(payload) {
    applyAuth(await authApi.register(payload))
  },
  logout() {
    state.token = ''
    state.profile = null
    setToken('')
    localStorage.removeItem(PROFILE_KEY)
  }
}

export const roleLabels = {
  ADMIN: '企业管理员',
  AGENT: '客服坐席'
}
