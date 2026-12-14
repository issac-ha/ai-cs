<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { adminApi } from '../api'
import { toast } from '../stores/toast'
import AppIcon from '../components/AppIcon.vue'
import AppModal from '../components/AppModal.vue'
import EmptyState from '../components/EmptyState.vue'

const agents = ref([])
const loading = ref(true)
const saving = ref(false)
const toggling = ref(null)
const modal = ref(false)

const form = reactive({
  username: '',
  password: '',
  status: 'ACTIVE'
})

const activeCount = computed(() => agents.value.filter((item) => item.status === 'ACTIVE').length)
const disabledCount = computed(() => agents.value.filter((item) => item.status !== 'ACTIVE').length)

const roleLabels = {
  ADMIN: '管理员',
  AGENT: '客服坐席'
}

async function load() {
  loading.value = true
  try {
    agents.value = await adminApi.agents()
  } catch (error) {
    toast.error(error.message)
  } finally {
    loading.value = false
  }
}

function openCreate() {
  form.username = ''
  form.password = ''
  form.status = 'ACTIVE'
  modal.value = true
}

async function create() {
  if (!form.username.trim()) return toast.error('请填写账号')
  if (form.password.length < 8) return toast.error('密码长度至少 8 位')
  saving.value = true
  try {
    const agent = await adminApi.createAgent({
      username: form.username.trim(),
      password: form.password,
      status: form.status
    })
    agents.value.push(agent)
    modal.value = false
    toast.success(`坐席 ${agent.username} 已创建`)
  } catch (error) {
    toast.error(error.message)
  } finally {
    saving.value = false
  }
}

async function toggle(agent) {
  const next = agent.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
  toggling.value = agent.id
  try {
    const updated = await adminApi.setAgentStatus(agent.id, next)
    const index = agents.value.findIndex((item) => item.id === agent.id)
    if (index >= 0) agents.value[index] = updated
    toast.success(next === 'ACTIVE' ? '账号已启用' : '账号已禁用')
  } catch (error) {
    toast.error(error.message)
  } finally {
    toggling.value = null
  }
}

onMounted(load)
</script>

<template>
  <div class="agents">
    <section class="agents__head">
      <div class="agents__summary">
        <div class="summary">
          <span class="summary__icon summary__icon--mint"><AppIcon name="users" :size="18" /></span>
          <div>
            <strong>{{ activeCount }}</strong>
            <span>启用账号</span>
          </div>
        </div>
        <div class="summary">
          <span class="summary__icon summary__icon--gray"><AppIcon name="shield" :size="18" /></span>
          <div>
            <strong>{{ disabledCount }}</strong>
            <span>已禁用</span>
          </div>
        </div>
      </div>
      <div class="agents__actions">
        <button class="btn btn-ghost btn-sm" :disabled="loading" @click="load">
          <AppIcon name="refresh" :size="14" />
          刷新
        </button>
        <button class="btn btn-primary btn-sm" @click="openCreate">
          <AppIcon name="plus" :size="14" />
          新增坐席
        </button>
      </div>
    </section>

    <section class="card">
      <div v-if="loading && !agents.length" class="agents__loading">
        <div v-for="n in 4" :key="n" class="agents__skeleton">
          <div class="skeleton" style="width: 34px; height: 34px; border-radius: 10px" />
          <div class="skeleton" style="width: 120px; height: 12px" />
          <div class="skeleton" style="width: 70px; height: 22px; border-radius: 99px" />
        </div>
      </div>

      <div v-else-if="agents.length" class="table-wrap">
        <table class="table">
          <thead>
            <tr>
              <th>账号</th>
              <th>角色</th>
              <th>状态</th>
              <th style="text-align: right">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="agent in agents" :key="agent.id">
              <td>
                <div class="account">
                  <span class="account__avatar">{{ agent.username.slice(0, 1).toUpperCase() }}</span>
                  <div>
                    <strong>{{ agent.username }}</strong>
                    <span>ID {{ agent.id }}</span>
                  </div>
                </div>
              </td>
              <td>
                <span class="chip chip--violet">{{ roleLabels[agent.role] || agent.role }}</span>
              </td>
              <td>
                <span class="chip" :class="agent.status === 'ACTIVE' ? 'chip--mint' : 'chip--rose'">
                  <i class="chip__dot" />
                  {{ agent.status === 'ACTIVE' ? '启用中' : '已禁用' }}
                </span>
              </td>
              <td class="cell-action">
                <button
                  class="btn btn-sm"
                  :class="agent.status === 'ACTIVE' ? 'btn-danger' : 'btn-soft'"
                  :disabled="toggling === agent.id"
                  @click="toggle(agent)"
                >
                  {{ toggling === agent.id ? '处理中…' : agent.status === 'ACTIVE' ? '禁用' : '启用' }}
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <EmptyState
        v-else
        title="还没有坐席账号"
        description="创建客服坐席账号后，对方即可登录坐席工作台接待客户。"
        icon="users"
      >
        <template #action>
          <button class="btn btn-primary btn-sm" @click="openCreate">
            <AppIcon name="plus" :size="14" />
            新增坐席
          </button>
        </template>
      </EmptyState>
    </section>

    <AppModal v-model="modal" title="新增坐席" subtitle="坐席账号用于登录控制台接待客户" width="440px">
      <div class="agent-form">
        <div class="field">
          <label class="label" for="agent-name">账号</label>
          <input id="agent-name" v-model="form.username" class="input" autocomplete="off" placeholder="例如 agent_lee" />
        </div>
        <div class="field">
          <label class="label" for="agent-password">初始密码</label>
          <input
            id="agent-password"
            v-model="form.password"
            class="input"
            type="password"
            autocomplete="new-password"
            placeholder="8-64 位字符"
          />
        </div>
        <div class="field">
          <label class="label">账号状态</label>
          <div class="status-picker">
            <button
              v-for="item in [
                { value: 'ACTIVE', label: '立即启用' },
                { value: 'DISABLED', label: '暂不启用' }
              ]"
              :key="item.value"
              type="button"
              class="status-picker__item"
              :class="{ 'is-active': form.status === item.value }"
              @click="form.status = item.value"
            >
              {{ item.label }}
            </button>
          </div>
        </div>
      </div>
      <template #footer>
        <button class="btn btn-ghost" @click="modal = false">取消</button>
        <button class="btn btn-primary" :disabled="saving" @click="create">
          {{ saving ? '创建中…' : '创建账号' }}
        </button>
      </template>
    </AppModal>
  </div>
</template>

<style scoped>
.agents {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.agents__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.agents__summary {
  display: flex;
  gap: 12px;
}

.summary {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 11px 18px 11px 12px;
  border: 1px solid var(--line);
  border-radius: 15px;
  background: #fff;
  box-shadow: var(--shadow-sm);
}

.summary__icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border-radius: 11px;
}

.summary__icon--mint {
  background: var(--mint-soft);
  color: var(--mint);
}

.summary__icon--gray {
  background: #f2f4fa;
  color: var(--ink-4);
}

.summary div {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
}

.summary strong {
  font-size: 18px;
  font-weight: 750;
  letter-spacing: -0.02em;
}

.summary span {
  margin-top: 2px;
  font-size: 10.5px;
  color: var(--ink-4);
}

.agents__actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.agents__loading {
  padding: 6px 20px;
}

.agents__skeleton {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 15px 0;
  border-bottom: 1px solid #f2f4fa;
}

.agents__skeleton :last-child {
  margin-left: auto;
}

.account {
  display: flex;
  align-items: center;
  gap: 11px;
}

.account__avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: linear-gradient(140deg, #eef0ff, #f6ecff);
  color: #5b54ea;
  font-size: 13px;
  font-weight: 700;
}

.account div {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.account strong {
  font-size: 13px;
  font-weight: 600;
  color: var(--ink);
}

.account span {
  color: var(--ink-4);
  font-size: 10.5px;
}

.cell-action {
  text-align: right;
}

.cell-action .btn {
  margin-left: auto;
}

.agent-form {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 6px 0 4px;
}

.status-picker {
  display: flex;
  gap: 8px;
}

.status-picker__item {
  flex: 1;
  height: 38px;
  border: 1px solid var(--line-strong);
  border-radius: 10px;
  background: #fbfcff;
  color: var(--ink-3);
  font-size: 12.5px;
  font-weight: 600;
  transition: 0.18s ease;
}

.status-picker__item.is-active {
  border-color: transparent;
  background: linear-gradient(135deg, var(--brand), var(--violet));
  color: #fff;
  box-shadow: 0 10px 20px -14px rgba(79, 70, 229, 0.9);
}

@media (max-width: 560px) {
  .agents__summary {
    flex: 1;
  }

  .summary {
    flex: 1;
  }
}
</style>
