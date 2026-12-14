<script setup>
import { computed, onMounted, ref } from 'vue'
import { ticketApi } from '../api'
import { toast } from '../stores/toast'
import AppIcon from '../components/AppIcon.vue'
import AppModal from '../components/AppModal.vue'
import EmptyState from '../components/EmptyState.vue'
import RatingStars from '../components/RatingStars.vue'
import TicketCreateModal from '../components/TicketCreateModal.vue'

const tabs = [
  { value: 'ALL', label: '全部' },
  { value: 'PENDING', label: '待受理' },
  { value: 'PROCESSING', label: '处理中' },
  { value: 'RESOLVED', label: '已解决' }
]

const tab = ref('ALL')
const tickets = ref([])
const loading = ref(true)
const acting = ref(null)
const createOpen = ref(false)
const detail = ref(null)

const statusMap = {
  PENDING: { label: '待受理', tone: 'amber' },
  PROCESSING: { label: '处理中', tone: 'sky' },
  RESOLVED: { label: '已解决', tone: 'mint' }
}

const priorityMap = {
  LOW: { label: '低', tone: 'gray' },
  MEDIUM: { label: '中', tone: 'amber' },
  HIGH: { label: '高', tone: 'rose' }
}

const counts = computed(() => ({
  ALL: tickets.value.length
}))

async function load() {
  loading.value = true
  try {
    tickets.value = await ticketApi.list(tab.value === 'ALL' ? '' : tab.value)
  } catch (error) {
    toast.error(error.message)
  } finally {
    loading.value = false
  }
}

function changeTab(value) {
  if (tab.value === value) return
  tab.value = value
  load()
}

async function advance(ticket) {
  const next = ticket.status === 'PENDING' ? 'PROCESSING' : 'RESOLVED'
  acting.value = ticket.id
  try {
    const updated = await ticketApi.changeStatus(ticket.id, next)
    const index = tickets.value.findIndex((item) => item.id === ticket.id)
    if (index >= 0) tickets.value[index] = updated
    if (tab.value !== 'ALL' && tab.value !== next) {
      tickets.value = tickets.value.filter((item) => item.id !== ticket.id)
    }
    toast.success(next === 'PROCESSING' ? '工单已进入处理中' : '工单已标记为已解决')
  } catch (error) {
    toast.error(error.message)
  } finally {
    acting.value = null
  }
}

function formatTime(value) {
  if (!value) return '—'
  return value.replace('T', ' ').slice(0, 16)
}

onMounted(load)
</script>

<template>
  <div class="tickets">
    <section class="tickets__head">
      <div class="tickets__tabs">
        <button
          v-for="item in tabs"
          :key="item.value"
          class="tickets__tab"
          :class="{ 'is-active': tab === item.value }"
          @click="changeTab(item.value)"
        >
          {{ item.label }}
          <span v-if="item.value === 'ALL' && !loading" class="tickets__count">{{ counts.ALL }}</span>
        </button>
      </div>
      <div class="tickets__actions">
        <button class="btn btn-ghost btn-sm" :disabled="loading" @click="load">
          <AppIcon name="refresh" :size="14" />
          刷新
        </button>
        <button class="btn btn-primary btn-sm" @click="createOpen = true">
          <AppIcon name="plus" :size="14" />
          新建工单
        </button>
      </div>
    </section>

    <section class="card">
      <div v-if="loading && !tickets.length" class="tickets__loading">
        <div v-for="n in 5" :key="n" class="tickets__skeleton">
          <div class="skeleton" style="width: 120px; height: 13px" />
          <div class="skeleton" style="width: 60px; height: 22px; border-radius: 99px" />
          <div class="skeleton" style="width: 90px; height: 12px" />
        </div>
      </div>

      <div v-else-if="tickets.length" class="table-wrap">
        <table class="table">
          <thead>
            <tr>
              <th>工单</th>
              <th>优先级</th>
              <th>状态</th>
              <th>评价</th>
              <th>创建时间</th>
              <th style="text-align: right">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="ticket in tickets" :key="ticket.id">
              <td>
                <button class="ticket-link" @click="detail = ticket">
                  <strong>{{ ticket.title }}</strong>
                  <span>{{ ticket.ticketNo }} · 会话 #{{ ticket.sessionId }}</span>
                </button>
              </td>
              <td>
                <span class="chip" :class="`chip--${priorityMap[ticket.priority]?.tone || 'gray'}`">
                  {{ priorityMap[ticket.priority]?.label || ticket.priority }}
                </span>
              </td>
              <td>
                <span class="chip" :class="`chip--${statusMap[ticket.status]?.tone || 'gray'}`">
                  <i class="chip__dot" />
                  {{ statusMap[ticket.status]?.label || ticket.status }}
                </span>
              </td>
              <td>
                <div v-if="ticket.rating" class="rating">
                  <RatingStars :model-value="ticket.rating" readonly :size="12" />
                  <span>{{ ticket.rating }}.0</span>
                </div>
                <span v-else class="muted">未评价</span>
              </td>
              <td class="muted">{{ formatTime(ticket.createdAt) }}</td>
              <td class="cell-action">
                <button
                  v-if="ticket.status === 'PENDING'"
                  class="btn btn-soft btn-sm"
                  :disabled="acting === ticket.id"
                  @click="advance(ticket)"
                >
                  {{ acting === ticket.id ? '处理中…' : '开始处理' }}
                </button>
                <button
                  v-else-if="ticket.status === 'PROCESSING'"
                  class="btn btn-primary btn-sm"
                  :disabled="acting === ticket.id"
                  @click="advance(ticket)"
                >
                  {{ acting === ticket.id ? '提交中…' : '标记解决' }}
                </button>
                <span v-else class="muted inline">
                  <AppIcon name="check" :size="13" />
                  已完成
                </span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <EmptyState
        v-else
        title="暂无工单"
        :description="
          tab === 'ALL'
            ? '在坐席工作台接入会话后，可以一键生成工单并跟踪处理进度。'
            : '当前状态下没有工单，切换到其他标签看看。'
        "
        icon="ticket"
      >
        <template v-if="tab === 'ALL'" #action>
          <button class="btn btn-primary btn-sm" @click="createOpen = true">
            <AppIcon name="plus" :size="14" />
            新建工单
          </button>
        </template>
      </EmptyState>
    </section>

    <AppModal
      :model-value="Boolean(detail)"
      title="工单详情"
      :subtitle="detail?.ticketNo"
      width="520px"
      @update:model-value="detail = null"
    >
      <div v-if="detail" class="detail">
        <div class="detail__row">
          <span class="chip" :class="`chip--${statusMap[detail.status]?.tone || 'gray'}`">
            <i class="chip__dot" />
            {{ statusMap[detail.status]?.label || detail.status }}
          </span>
          <span class="chip" :class="`chip--${priorityMap[detail.priority]?.tone || 'gray'}`">
            {{ priorityMap[detail.priority]?.label || detail.priority }}优先级
          </span>
        </div>
        <h4 class="detail__title">{{ detail.title }}</h4>
        <p v-if="detail.description" class="detail__desc">{{ detail.description }}</p>
        <dl class="detail__meta">
          <div><dt>关联会话</dt><dd>#{{ detail.sessionId }}</dd></div>
          <div><dt>创建时间</dt><dd>{{ formatTime(detail.createdAt) }}</dd></div>
          <div><dt>解决时间</dt><dd>{{ formatTime(detail.closedAt) }}</dd></div>
        </dl>
        <div class="detail__rating">
          <span>客户评价</span>
          <RatingStars v-if="detail.rating" :model-value="detail.rating" readonly :size="15" />
          <span v-else class="muted">尚未评价</span>
          <p v-if="detail.feedback">“{{ detail.feedback }}”</p>
        </div>
      </div>
    </AppModal>

    <TicketCreateModal v-model="createOpen" @created="load" />
  </div>
</template>

<style scoped>
.tickets {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.tickets__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.tickets__tabs {
  display: flex;
  gap: 4px;
  padding: 4px;
  border-radius: 12px;
  background: #eef0f7;
}

.tickets__tab {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 32px;
  padding: 0 15px;
  border: 0;
  border-radius: 9px;
  background: transparent;
  color: var(--ink-4);
  font-size: 12.5px;
  font-weight: 600;
  transition: 0.18s ease;
}

.tickets__tab.is-active {
  background: #fff;
  color: var(--ink);
  box-shadow: 0 4px 12px -6px rgba(17, 24, 39, 0.3);
}

.tickets__count {
  padding: 0 6px;
  border-radius: 99px;
  background: var(--brand-soft);
  color: var(--brand-deep);
  font-size: 10px;
  line-height: 16px;
}

.tickets__actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.tickets__loading {
  padding: 8px 20px;
}

.tickets__skeleton {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 14px 0;
  border-bottom: 1px solid #f2f4fa;
}

.ticket-link {
  display: flex;
  flex-direction: column;
  gap: 3px;
  padding: 0;
  border: 0;
  background: none;
  text-align: left;
}

.ticket-link strong {
  font-size: 13px;
  font-weight: 600;
  color: var(--ink);
  transition: color 0.15s ease;
}

.ticket-link:hover strong {
  color: var(--brand);
}

.ticket-link span {
  color: var(--ink-4);
  font-size: 10.5px;
  letter-spacing: 0.02em;
}

.rating {
  display: flex;
  align-items: center;
  gap: 6px;
}

.rating span {
  color: var(--ink-3);
  font-size: 11.5px;
  font-weight: 600;
}

.muted {
  color: var(--ink-4);
  font-size: 11.5px;
}

.muted.inline {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  color: var(--mint);
  font-weight: 600;
}

.cell-action {
  text-align: right;
}

.cell-action .btn {
  margin-left: auto;
}

.detail {
  padding: 6px 0 10px;
}

.detail__row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.detail__title {
  margin-top: 14px;
  font-size: 17px;
  font-weight: 700;
  line-height: 1.5;
}

.detail__desc {
  margin-top: 8px;
  font-size: 13px;
  line-height: 1.75;
  color: var(--ink-3);
  white-space: pre-wrap;
}

.detail__meta {
  display: flex;
  gap: 34px;
  margin: 18px 0 0;
  padding: 13px 15px;
  border-radius: 12px;
  background: #f8f9fd;
}

.detail__meta dt {
  font-size: 10.5px;
  color: var(--ink-4);
}

.detail__meta dd {
  margin: 3px 0 0;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--ink-2);
}

.detail__rating {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid var(--line);
  font-size: 12.5px;
  color: var(--ink-3);
}

.detail__rating > span:first-child {
  font-weight: 600;
}

.detail__rating p {
  width: 100%;
  padding: 10px 12px;
  border-radius: 10px;
  background: #f8f9fd;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--ink-3);
}

@media (max-width: 620px) {
  .tickets__head {
    align-items: stretch;
  }

  .tickets__tabs {
    overflow-x: auto;
  }

  .tickets__tab {
    padding: 0 12px;
  }
}
</style>
