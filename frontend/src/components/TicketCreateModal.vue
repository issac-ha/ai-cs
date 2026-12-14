<script setup>
import { reactive, ref, watch } from 'vue'
import { ticketApi } from '../api'
import { toast } from '../stores/toast'
import AppModal from './AppModal.vue'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  sessionId: { type: [Number, String], default: '' }
})

const emit = defineEmits(['update:modelValue', 'created'])
const submitting = ref(false)

const form = reactive({
  sessionId: '',
  title: '',
  description: '',
  priority: 'MEDIUM'
})

watch(
  () => props.modelValue,
  (open) => {
    if (!open) return
    form.sessionId = props.sessionId ?? ''
    form.title = props.sessionId ? `会话 #${props.sessionId} 问题跟进` : ''
    form.description = ''
    form.priority = 'MEDIUM'
  }
)

async function submit() {
  if (!form.sessionId) return toast.error('请填写会话 ID')
  if (!form.title.trim()) return toast.error('请填写工单标题')
  submitting.value = true
  try {
    const ticket = await ticketApi.create({
      sessionId: Number(form.sessionId),
      title: form.title.trim(),
      description: form.description.trim(),
      priority: form.priority
    })
    toast.success(`工单 ${ticket.ticketNo} 已创建`)
    emit('created', ticket)
    emit('update:modelValue', false)
  } catch (error) {
    toast.error(error.message)
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <AppModal
    :model-value="modelValue"
    title="创建工单"
    subtitle="工单会关联到人工会话，用于后续跟进与用户评价"
    width="520px"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <div class="ticket-form">
      <div class="field">
        <label class="label" for="ticket-session">会话 ID</label>
        <input id="ticket-session" v-model="form.sessionId" class="input" placeholder="请输入人工会话 ID" />
      </div>
      <div class="field">
        <label class="label" for="ticket-title">工单标题</label>
        <input id="ticket-title" v-model="form.title" class="input" maxlength="100" placeholder="一句话描述问题" />
      </div>
      <div class="field">
        <label class="label">优先级</label>
        <div class="priority">
          <button
            v-for="item in [
              { value: 'LOW', label: '低' },
              { value: 'MEDIUM', label: '中' },
              { value: 'HIGH', label: '高' }
            ]"
            :key="item.value"
            type="button"
            class="priority__item"
            :class="{ 'is-active': form.priority === item.value }"
            @click="form.priority = item.value"
          >
            {{ item.label }}
          </button>
        </div>
      </div>
      <div class="field">
        <label class="label" for="ticket-desc">问题描述</label>
        <textarea
          id="ticket-desc"
          v-model="form.description"
          class="textarea"
          maxlength="2000"
          placeholder="补充客户诉求、已尝试的处理方式等"
        />
      </div>
    </div>
    <template #footer>
      <button class="btn btn-ghost" @click="emit('update:modelValue', false)">取消</button>
      <button class="btn btn-primary" :disabled="submitting" @click="submit">
        {{ submitting ? '创建中…' : '创建工单' }}
      </button>
    </template>
  </AppModal>
</template>

<style scoped>
.ticket-form {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 6px 0 4px;
}

.priority {
  display: flex;
  gap: 8px;
}

.priority__item {
  flex: 1;
  height: 38px;
  border: 1px solid var(--line-strong);
  border-radius: 10px;
  background: #fbfcff;
  color: var(--ink-3);
  font-size: 13px;
  font-weight: 600;
  transition: 0.18s ease;
}

.priority__item:hover {
  border-color: #c3c9dd;
}

.priority__item.is-active {
  border-color: transparent;
  background: linear-gradient(135deg, var(--brand), var(--violet));
  color: #fff;
  box-shadow: 0 10px 20px -14px rgba(79, 70, 229, 0.9);
}
</style>
