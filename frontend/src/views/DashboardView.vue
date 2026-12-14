<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { adminApi, agentApi } from '../api'
import { auth } from '../stores/auth'
import { toast } from '../stores/toast'
import AppIcon from '../components/AppIcon.vue'
import EmptyState from '../components/EmptyState.vue'
import StatCard from '../components/StatCard.vue'

const router = useRouter()
const loading = ref(true)
const stats = ref(null)
const waiting = ref([])
const updatedAt = ref('')
const claiming = ref(null)

const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) return '夜深了'
  if (hour < 12) return '早上好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

const today = new Date().toLocaleDateString('zh-CN', {
  month: 'long',
  day: 'numeric',
  weekday: 'long'
})

const ticketBars = computed(() => {
  if (!stats.value) return []
  const total = stats.value.totalTickets || 0
  return [
    { label: '待受理', value: stats.value.pendingTickets, tone: 'amber' },
    { label: '处理中', value: stats.value.processingTickets, tone: 'sky' },
    { label: '已解决', value: stats.value.resolvedTickets, tone: 'mint' }
  ].map((item) => ({
    ...item,
    percent: total ? Math.round((item.value / total) * 100) : 0
  }))
})

const averageRating = computed(() => Number(stats.value?.averageRating || 0))
const ratingPercent = computed(() => Math.min(100, Math.round((averageRating.value / 5) * 100)))

async function load() {
  loading.value = true
  try {
    const [overview, sessions] = await Promise.all([
      adminApi.overview(),
      agentApi.sessions('WAITING_HUMAN')
    ])
    stats.value = overview
    waiting.value = sessions
    updatedAt.value = new Date().toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
  } catch (error) {
    toast.error(error.message)
  } finally {
    loading.value = false
  }
}

async function claim(session) {
  claiming.value = session.id
  try {
    await agentApi.claim(session.id)
    waiting.value = waiting.value.filter((item) => item.id !== session.id)
    if (stats.value) {
      stats.value.waitingHumanSessions = Math.max(0, stats.value.waitingHumanSessions - 1)
      stats.value.humanSessions += 1
    }
    toast.success(`已接入 ${session.customerName || '访客'} 的会话`)
    router.push({ name: 'workbench' })
  } catch (error) {
    toast.error(error.message)
  } finally {
    claiming.value = null
  }
}

function formatTime(value) {
  if (!value) return '—'
  return value.replace('T', ' ').slice(5, 16)
}

onMounted(load)
</script>

<template>
  <div class="dash">
    <section class="dash__hero">
      <div>
        <p class="dash__eyebrow">{{ today }} · 企业 {{ auth.state.profile?.enterpriseCode || '—' }}</p>
        <h2 class="dash__title">{{ greeting }}，{{ auth.state.profile?.username || '管理员' }}</h2>
        <p class="dash__sub">
          当前有
          <strong>{{ stats?.waitingHumanSessions ?? '—' }}</strong>
          位客户等待人工接入，工单
          <strong>{{ stats?.pendingTickets ?? '—' }}</strong>
          条待受理。
        </p>
      </div>
      <div class="dash__hero-actions">
        <span v-if="updatedAt" class="dash__updated">更新于 {{ updatedAt }}</span>
        <button class="btn btn-ghost" :disabled="loading" @click="load">
          <AppIcon name="refresh" :size="15" />
          刷新数据
        </button>
      </div>
    </section>

    <section class="stat-grid">
      <template v-if="loading && !stats">
        <div v-for="n in 4" :key="n" class="stat-skeleton">
          <div class="skeleton" style="width: 38px; height: 38px; border-radius: 12px" />
          <div class="skeleton" style="width: 60%; height: 26px" />
          <div class="skeleton" style="width: 40%; height: 12px" />
        </div>
      </template>
      <template v-else>
        <StatCard label="累计会话" :value="stats?.totalSessions ?? 0" hint="实时" icon="chat" tone="brand" />
        <StatCard
          label="等待人工接入"
          :value="stats?.waitingHumanSessions ?? 0"
          hint="需关注"
          icon="clock"
          tone="amber"
        />
        <StatCard
          label="人工服务中"
          :value="stats?.humanSessions ?? 0"
          hint="进行中"
          icon="users"
          tone="violet"
        />
        <StatCard
          label="平均满意度"
          :value="averageRating.toFixed(1)"
          suffix="/ 5"
          hint="评价均值"
          icon="chart"
          tone="mint"
        />
      </template>
    </section>

    <section class="dash__grid">
      <article class="card">
        <div class="card-head">
          <div>
            <h3 class="card-title">工单流转</h3>
            <p class="card-sub">共 {{ stats?.totalTickets ?? 0 }} 条工单，按当前状态分布</p>
          </div>
          <router-link :to="{ name: 'tickets' }" class="btn btn-ghost btn-sm">
            工单中心
            <AppIcon name="arrowRight" :size="13" />
          </router-link>
        </div>
        <div class="card-body">
          <div v-for="bar in ticketBars" :key="bar.label" class="bar">
            <div class="bar__head">
              <span>{{ bar.label }}</span>
              <strong>{{ bar.value }} <small>· {{ bar.percent }}%</small></strong>
            </div>
            <div class="bar__track">
              <span class="bar__fill" :class="`bar__fill--${bar.tone}`" :style="{ width: `${bar.percent}%` }" />
            </div>
          </div>
          <p v-if="!stats?.totalTickets" class="bar__empty">还没有工单，人工会话中可以直接创建。</p>
        </div>
      </article>

      <article class="card rating-card">
        <div class="card-head">
          <div>
            <h3 class="card-title">服务满意度</h3>
            <p class="card-sub">基于已完成评价的工单</p>
          </div>
        </div>
        <div class="card-body rating-card__body">
          <div class="rating-ring" :style="{ background: `conic-gradient(#4f46e5 ${ratingPercent}%, #eef0f7 0)` }">
            <div class="rating-ring__inner">
              <strong>{{ averageRating.toFixed(1) }}</strong>
              <span>满分 5.0</span>
            </div>
          </div>
          <div class="rating-card__meta">
            <div>
              <span>工单总量</span>
              <strong>{{ stats?.totalTickets ?? 0 }}</strong>
            </div>
            <div>
              <span>已解决</span>
              <strong>{{ stats?.resolvedTickets ?? 0 }}</strong>
            </div>
            <div>
              <span>待受理</span>
              <strong>{{ stats?.pendingTickets ?? 0 }}</strong>
            </div>
          </div>
        </div>
      </article>
    </section>

    <section class="card waiting">
      <div class="card-head">
        <div>
          <h3 class="card-title">等待接入</h3>
          <p class="card-sub">按进入队列的时间排序，接入后即可开始回复</p>
        </div>
        <router-link :to="{ name: 'workbench' }" class="btn btn-soft btn-sm">
          <AppIcon name="chat" :size="13" />
          进入工作台
        </router-link>
      </div>
      <div class="card-body waiting__body">
        <div v-if="waiting.length" class="waiting__list">
          <div v-for="session in waiting" :key="session.id" class="waiting__item">
            <span class="waiting__avatar">{{ (session.customerName || '访').slice(0, 1) }}</span>
            <div class="waiting__meta">
              <strong>{{ session.customerName || '网页访客' }}</strong>
              <span>会话 #{{ session.id }} · {{ formatTime(session.createdAt) }} 进入队列</span>
            </div>
            <span class="chip chip--amber"><i class="chip__dot" />等待接入</span>
            <button class="btn btn-primary btn-sm" :disabled="claiming === session.id" @click="claim(session)">
              {{ claiming === session.id ? '接入中…' : '立即接入' }}
            </button>
          </div>
        </div>
        <EmptyState
          v-else
          title="队列已清空"
          description="当前没有等待人工的会话，新会话转人工后会出现在这里。"
          icon="inbox"
        />
      </div>
    </section>
  </div>
</template>

<style scoped>
.dash {
  display: flex;
  flex-direction: column;
  gap: 20px;
  padding-bottom: 6px;
}

.dash__hero {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  padding: 6px 2px 0;
}

.dash__eyebrow {
  font-size: 11.5px;
  font-weight: 600;
  letter-spacing: 0.04em;
  color: var(--ink-4);
}

.dash__title {
  margin-top: 8px;
  font-size: 26px;
  font-weight: 780;
  letter-spacing: -0.03em;
}

.dash__sub {
  margin-top: 6px;
  font-size: 13px;
  color: var(--ink-3);
}

.dash__sub strong {
  color: var(--brand);
  font-weight: 700;
}

.dash__hero-actions {
  display: flex;
  align-items: center;
  gap: 14px;
}

.dash__updated {
  font-size: 11.5px;
  color: var(--ink-4);
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.stat-skeleton {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 20px;
  border: 1px solid var(--line);
  border-radius: 20px;
  background: #fff;
}

.dash__grid {
  display: grid;
  grid-template-columns: minmax(0, 1.55fr) minmax(0, 1fr);
  gap: 20px;
}

.bar {
  margin-bottom: 18px;
}

.bar:last-child {
  margin-bottom: 0;
}

.bar__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
  font-size: 12.5px;
  color: var(--ink-3);
}

.bar__head strong {
  font-size: 13px;
  color: var(--ink);
}

.bar__head small {
  font-weight: 500;
  color: var(--ink-4);
}

.bar__track {
  height: 9px;
  border-radius: 99px;
  background: #f1f3f9;
  overflow: hidden;
}

.bar__fill {
  display: block;
  height: 100%;
  border-radius: 99px;
  transition: width 0.6s cubic-bezier(0.22, 1, 0.36, 1);
}

.bar__fill--amber {
  background: linear-gradient(90deg, #fbbf24, #f59e0b);
}

.bar__fill--sky {
  background: linear-gradient(90deg, #38bdf8, #0284c7);
}

.bar__fill--mint {
  background: linear-gradient(90deg, #34d399, #0f9f8f);
}

.bar__empty {
  margin-top: 8px;
  font-size: 12px;
  color: var(--ink-4);
}

.rating-card__body {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 22px;
}

.rating-ring {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 150px;
  height: 150px;
  border-radius: 50%;
  transition: background 0.4s ease;
}

.rating-ring__inner {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 118px;
  height: 118px;
  border-radius: 50%;
  background: #fff;
  box-shadow: inset 0 0 0 1px #f1f3f9;
}

.rating-ring__inner strong {
  font-size: 30px;
  font-weight: 780;
  letter-spacing: -0.03em;
}

.rating-ring__inner span {
  margin-top: 2px;
  font-size: 10.5px;
  color: var(--ink-4);
}

.rating-card__meta {
  display: flex;
  width: 100%;
  justify-content: space-between;
  gap: 10px;
  padding-top: 16px;
  border-top: 1px solid var(--line);
}

.rating-card__meta div {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.rating-card__meta span {
  font-size: 10.5px;
  color: var(--ink-4);
}

.rating-card__meta strong {
  font-size: 16px;
  font-weight: 700;
}

.waiting__body {
  padding-top: 10px;
}

.waiting__list {
  display: flex;
  flex-direction: column;
}

.waiting__item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 13px 4px;
  border-bottom: 1px solid #f2f4fa;
}

.waiting__item:last-child {
  border-bottom: 0;
}

.waiting__avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  flex: none;
  border-radius: 12px;
  background: linear-gradient(145deg, #eef0ff, #f6ecff);
  color: #5b54ea;
  font-size: 14px;
  font-weight: 700;
}

.waiting__meta {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
  margin-right: auto;
}

.waiting__meta strong {
  font-size: 13.5px;
  font-weight: 600;
}

.waiting__meta span {
  font-size: 11.5px;
  color: var(--ink-4);
}

@media (max-width: 1180px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 900px) {
  .dash__grid {
    grid-template-columns: 1fr;
  }

  .dash__hero {
    flex-direction: column;
    align-items: flex-start;
  }
}

@media (max-width: 620px) {
  .stat-grid {
    grid-template-columns: 1fr;
  }

  .waiting__item {
    flex-wrap: wrap;
  }
}
</style>
