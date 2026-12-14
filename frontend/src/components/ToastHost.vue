<script setup>
import { toastState, dismiss } from '../stores/toast'

const icons = {
  success: 'M4.5 12.75l6 6 9-13.5',
  error: 'M12 9v4m0 4h.01M10.34 3.94 1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.66 3.94a2 2 0 0 0-3.32 0Z',
  info: 'M11.25 11.25l.041-.02a.75.75 0 0 1 1.063.852l-.708 2.836a.75.75 0 0 0 1.063.853l.041-.021M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0Zm-9-3.75h.008v.008H12V8.25Z'
}
</script>

<template>
  <Teleport to="body">
    <div class="toast-host">
      <TransitionGroup name="toast">
        <div
          v-for="item in toastState.items"
          :key="item.id"
          class="toast"
          :class="`toast--${item.type}`"
          @click="dismiss(item.id)"
        >
          <span class="toast__icon">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path :d="icons[item.type]" />
            </svg>
          </span>
          <span class="toast__text">{{ item.message }}</span>
        </div>
      </TransitionGroup>
    </div>
  </Teleport>
</template>

<style scoped>
.toast-host {
  position: fixed;
  top: 20px;
  right: 20px;
  z-index: 3000;
  display: flex;
  flex-direction: column;
  gap: 10px;
  pointer-events: none;
}

.toast {
  display: flex;
  align-items: center;
  gap: 10px;
  max-width: 360px;
  padding: 12px 16px 12px 12px;
  border: 1px solid var(--line);
  border-left: 3px solid var(--ink-4);
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.94);
  box-shadow: var(--shadow-md);
  backdrop-filter: blur(12px);
  font-size: 13px;
  color: var(--ink-2);
  pointer-events: auto;
  cursor: pointer;
}

.toast--success {
  border-left-color: var(--mint);
}

.toast--success .toast__icon {
  background: var(--mint-soft);
  color: var(--mint);
}

.toast--error {
  border-left-color: var(--rose);
}

.toast--error .toast__icon {
  background: var(--rose-soft);
  color: var(--rose);
}

.toast--info {
  border-left-color: var(--brand);
}

.toast--info .toast__icon {
  background: var(--brand-soft);
  color: var(--brand);
}

.toast__icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 26px;
  height: 26px;
  border-radius: 8px;
  flex: none;
}

.toast__icon svg {
  width: 15px;
  height: 15px;
}

.toast__text {
  line-height: 1.45;
  word-break: break-word;
}

.toast-enter-active,
.toast-leave-active {
  transition: all 0.28s cubic-bezier(0.22, 1, 0.36, 1);
}

.toast-enter-from {
  opacity: 0;
  transform: translateX(24px) scale(0.96);
}

.toast-leave-to {
  opacity: 0;
  transform: translateX(24px);
}
</style>
