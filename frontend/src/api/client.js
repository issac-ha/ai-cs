const TOKEN_KEY = 'aics.token'

export class ApiError extends Error {
  constructor(message, code) {
    super(message)
    this.name = 'ApiError'
    this.code = code
  }
}

let unauthorizedHandler = null

export function onUnauthorized(handler) {
  unauthorizedHandler = handler
}

export function getToken() {
  return localStorage.getItem(TOKEN_KEY) || ''
}

export function setToken(token) {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token)
  } else {
    localStorage.removeItem(TOKEN_KEY)
  }
}

async function readBody(response) {
  const text = await response.text()
  if (!text) return null
  try {
    return JSON.parse(text)
  } catch {
    return text
  }
}

/**
 * 统一请求入口：解包 { code, message, data }，非 200 抛出可展示的错误。
 * 登录态由 HttpOnly Cookie 承载，浏览器会自动携带。
 */
export async function request(path, { method = 'GET', body, form, auth = false } = {}) {
  const headers = {}
  const options = { method, headers, credentials: 'same-origin' }

  if (form) {
    options.body = form
  } else if (body !== undefined) {
    headers['Content-Type'] = 'application/json'
    options.body = JSON.stringify(body)
  }

  // 开放接口仍支持 Bearer JWT，控制台走 Cookie 会话
  if (auth) {
    const token = getToken()
    if (token) headers.Authorization = `Bearer ${token}`
  }

  let response
  try {
    response = await fetch(path, options)
  } catch {
    throw new ApiError('网络连接失败，请确认服务已启动', 0)
  }

  const payload = await readBody(response)
  const code = payload && typeof payload === 'object' ? payload.code : response.status

  if (!response.ok || code !== 200) {
    if (response.status === 401 || code === 401) {
      setToken('')
      unauthorizedHandler?.()
    }
    const message = (payload && payload.message) || `请求失败（HTTP ${response.status}）`
    throw new ApiError(message, code)
  }

  return payload ? payload.data : null
}
