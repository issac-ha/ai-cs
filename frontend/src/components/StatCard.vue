<script setup>
import AppIcon from './AppIcon.vue'

defineProps({
  label: { type: String, required: true },
  value: { type: [Number, String], required: true },
  hint: { type: String, default: '' },
  icon: { type: String, default: 'chart' },
  tone: { type: String, default: 'brand' },
  suffix: { type: String, default: '' }
})
</script>

<template>
  <div class="stat" :class="`stat--${tone}`">
    <div class="stat__top">
      <span class="stat__icon"><AppIcon :name="icon" :size="19" /></span>
      <span v-if="hint" class="stat__hint">{{ hint }}</span>
    </div>
    <p class="stat__value">
      {{ value }}<small v-if="suffix">{{ suffix }}</small>
    </p>
    <p class="stat__label">{{ label }}</p>
  </div>
</template>

<style scoped>
.stat {
  position: relative;
  padding: 18px 20px 20px;
  border: 1px solid var(--line);
  border-radius: 20px;
  background: #fff;
  box-shadow: var(--shadow-sm);
  overflow: hidden;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.stat::after {
  content: "";
  position: absolute;
  right: -40px;
  top: -50px;
  width: 120px;
  height: 120px;
  border-radius: 50%;
  background: radial-gradient(circle, var(--tone-soft), transparent 70%);
  opacity: 0.9;
}

.stat:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-md);
}

.stat__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 14px;
}

.stat__icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  border-radius: 12px;
  background: var(--tone-soft);
  color: var(--tone);
}

.stat__hint {
  padding: 3px 9px;
  border-radius: 999px;
  background: #f6f7fb;
  color: var(--ink-4);
  font-size: 11px;
  font-weight: 600;
}

.stat__value {
  position: relative;
  font-size: 30px;
  font-weight: 750;
  letter-spacing: -0.03em;
  line-height: 1.1;
  color: var(--ink);
}

.stat__value small {
  margin-left: 3px;
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-4);
}

.stat__label {
  position: relative;
  margin-top: 6px;
  font-size: 12.5px;
  color: var(--ink-4);
}

.stat--brand {
  --tone: #4f46e5;
  --tone-soft: #eef0ff;
}

.stat--violet {
  --tone: #7c3aed;
  --tone-soft: #f2ebff;
}

.stat--amber {
  --tone: #d97706;
  --tone-soft: #fdf3e2;
}

.stat--mint {
  --tone: #0f9f8f;
  --tone-soft: #e6f7f4;
}

.stat--rose {
  --tone: #e11d48;
  --tone-soft: #feecef;
}

.stat--sky {
  --tone: #0284c7;
  --tone-soft: #e5f4fd;
}
</style>
