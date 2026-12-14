import { reactive } from 'vue'

let seed = 0

export const toastState = reactive({ items: [] })

function push(type, message) {
  const id = ++seed
  toastState.items.push({ id, type, message })
  window.setTimeout(() => dismiss(id), 3600)
}

export function dismiss(id) {
  const index = toastState.items.findIndex((item) => item.id === id)
  if (index >= 0) toastState.items.splice(index, 1)
}

export const toast = {
  success: (message) => push('success', message),
  error: (message) => push('error', message),
  info: (message) => push('info', message)
}
