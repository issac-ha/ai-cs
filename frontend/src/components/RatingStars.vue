<script setup>
const props = defineProps({
  modelValue: { type: Number, default: 0 },
  readonly: { type: Boolean, default: false },
  size: { type: Number, default: 22 }
})

const emit = defineEmits(['update:modelValue'])

function pick(value) {
  if (!props.readonly) emit('update:modelValue', value)
}
</script>

<template>
  <div class="stars" :class="{ 'is-readonly': readonly }">
    <button
      v-for="n in 5"
      :key="n"
      type="button"
      class="stars__item"
      :disabled="readonly"
      :aria-label="`${n} 星`"
      @click="pick(n)"
    >
      <svg
        :width="size"
        :height="size"
        viewBox="0 0 24 24"
        :fill="n <= modelValue ? 'currentColor' : 'none'"
        stroke="currentColor"
        stroke-width="1.6"
        stroke-linecap="round"
        stroke-linejoin="round"
      >
        <path
          d="M11.48 3.499a.562.562 0 0 1 1.04 0l2.125 5.111a.563.563 0 0 0 .475.345l5.518.442c.499.04.701.663.321.988l-4.204 3.602a.563.563 0 0 0-.182.557l1.285 5.385a.562.562 0 0 1-.84.61l-4.725-2.885a.562.562 0 0 0-.586 0L6.982 20.54a.562.562 0 0 1-.84-.61l1.285-5.386a.562.562 0 0 0-.182-.557l-4.204-3.602a.562.562 0 0 1 .321-.988l5.518-.442a.563.563 0 0 0 .475-.345L11.48 3.5Z"
        />
      </svg>
    </button>
  </div>
</template>

<style scoped>
.stars {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  color: #f59e0b;
}

.stars__item {
  display: flex;
  padding: 2px;
  border: 0;
  background: none;
  color: inherit;
  transition: transform 0.15s ease;
}

.stars__item:not(:disabled):hover {
  transform: scale(1.14);
}

.stars.is-readonly .stars__item {
  cursor: default;
}

.stars__item:not(:disabled):focus-visible {
  outline: 2px solid #c7d2fe;
  outline-offset: 2px;
  border-radius: 4px;
}
</style>
