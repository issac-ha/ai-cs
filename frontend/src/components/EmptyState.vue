<script setup>
import AppIcon from './AppIcon.vue'

defineProps({
  title: { type: String, default: '暂无数据' },
  description: { type: String, default: '' },
  icon: { type: String, default: 'inbox' }
})
</script>

<template>
  <div class="empty">
    <div class="empty__icon">
      <AppIcon :name="icon" :size="22" />
    </div>
    <p class="empty__title">{{ title }}</p>
    <p v-if="description" class="empty__desc">{{ description }}</p>
    <div v-if="$slots.action" class="empty__action">
      <slot name="action" />
    </div>
  </div>
</template>

<style scoped>
.empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 44px 24px;
  text-align: center;
}

.empty__icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 52px;
  height: 52px;
  margin-bottom: 14px;
  border-radius: 16px;
  background: linear-gradient(145deg, #f1f3fb, #e9ecf8);
  color: var(--ink-4);
}

.empty__title {
  font-size: 14px;
  font-weight: 700;
  color: var(--ink-2);
}

.empty__desc {
  max-width: 320px;
  margin-top: 6px;
  font-size: 12.5px;
  line-height: 1.6;
  color: var(--ink-4);
}

.empty__action {
  margin-top: 16px;
}
</style>
