<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { chatApi, ticketApi } from '../api'
import { toast } from '../stores/toast'
import AppIcon from '../components/AppIcon.vue'
import AppModal from '../components/AppModal.vue'
import EmptyState from '../components/EmptyState.vue'
import LoadingDots from '../components/LoadingDots.vue'
import RatingStars from '../components/RatingStars.vue'

const STORE_KEY = 'aics.visitor'
const stored = readStored()

const form = reactive({
  enterpriseCode: stored.enterpriseCode || '',
  knowledgeBaseId: stored.knowledgeBaseId || '',
  customerName: stored.customerName || ''
})

const sessionKey = ref(stored.sessionKey || '')
const sessionStatus = ref('AI')
const messages = ref([])
const draft = ref('')
const connecting = ref(false)
const sending = ref(false)
const thinking = ref(false)
const scroller = ref(null)

const ticketOpen = ref(false)
const ticketLoading = ref(false)
const ticket = ref(null)
const ticketError = ref('')
const rating = ref(0)
const feedback = ref('')
const ratingSubmitting = ref(false)

let socket = null
let seed = 0

const connected = computed(() => Boolean(sessionKey.value))
const humanMode = computed(() => ['WAITING_HUMAN', 'HUMAN', 'CLOSED'].includes(sessionStatus.value))
const statusText = computed(() => (humanMode.value ? '人工客服' : 'AI 智能助手'))
const statusHint = computed(() => {
  if (sessionStatus.value === 'WAITING_HUMAN') return '正在为你转接人工客服'
  if (sessionStatus.value === 'HUMAN') return '人工客服服务中'
  if (sessionStatus.value === 'CLOSED') return '本次服务已结束'
  return '知识库在线，随时为你解答'
})
const statusTone = computed(() => {
  if (sessionStatus.value === 'WAITING_HUMAN') return 'amber'
  if (sessionStatus.value === 'HUMAN') return 'mint'
  return 'mint'
})
const showQuick = computed(
  () => connected.value && !humanMode.value && messages.value.length <= 2
)
const quickQuestions = ['如何申请退款？', '订单多久能发货？', '可以开具发票吗？']
const handoffText = computed(() => {
  if (sessionStatus.value === 'HUMAN') {
    return '人工客服已接入，正在查看你的问题，请稍候。'
  }
  if (sessionStatus.value === 'CLOSED') {
    return '本次服务已结束，如仍有疑问可以重新发起对话。'
  }
  return '已为你转接人工客服，接入后会有消息提醒，也可以继续补充问题。'
})

const ticketStatusMap = {
  PENDING: { label: '待受理', tone: 'amber' },
  PROCESSING: { label: '处理中', tone: 'sky' },
  RESOLVED: { label: '已解决', tone: 'mint' }
}

const priorityMap = {
  LOW: '低',
  MEDIUM: '中',
  HIGH: '高'
}

function readStored() {
  try {
    return JSON.parse(localStorage.getItem(STORE_KEY) || '{}')
  } catch {
    return {}
  }
}

function persist() {
  localStorage.setItem(
    STORE_KEY,
    JSON.stringify({
      enterpriseCode: form.enterpriseCode,
      knowledgeBaseId: form.knowledgeBaseId,
      customerName: form.customerName,
      sessionKey: sessionKey.value
    })
  )
}

function nowTime() {
  return new Date().toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

function formatTime(value) {
  if (!value) return nowTime()
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return nowTime()
  return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

function mapSender(type) {
  if (type === 'USER') return 'user'
  if (type === 'AGENT') return 'agent'
  if (type === 'SYSTEM') return 'system'
  return 'ai'
}

function greeting() {
  return {
    id: 'greeting',
    role: 'ai',
    content: '你好，我是 AICS 智能助手。我已经接入了当前企业的知识库，产品、订单、售后等问题都可以直接问我。',
    time: nowTime()
  }
}

async function scrollToBottom() {
  await nextTick()
  const el = scroller.value
  if (el) el.scrollTop = el.scrollHeight
}

async function start() {
  if (!form.enterpriseCode.trim()) return toast.error('请填写企业编码')
  if (!form.knowledgeBaseId) return toast.error('请填写知识库 ID')
  connecting.value = true
  try {
    const data = await chatApi.createSession({
      enterpriseCode: form.enterpriseCode.trim(),
      knowledgeBaseId: Number(form.knowledgeBaseId),
      customerName: form.customerName.trim() || '网页访客'
    })
    sessionKey.value = data.sessionKey
    sessionStatus.value = data.status || 'AI'
    messages.value = [greeting()]
    persist()
    connectSocket()
    await scrollToBottom()
    toast.success('会话已创建，可以开始提问了')
  } catch (error) {
    toast.error(error.message)
  } finally {
    connecting.value = false
  }
}

function connectSocket() {
  closeSocket()
  if (!sessionKey.value) return
  const protocol = location.protocol === 'https:' ? 'wss' : 'ws'
  const ws = new WebSocket(`${protocol}://${location.host}/ws/chat/${sessionKey.value}`)
  socket = ws
  ws.onmessage = (event) => {
    let data
    try {
      data = JSON.parse(event.data)
    } catch {
      return
    }
    const message = data.message || data
    if (!message || !message.content) return
    if (message.senderType === 'AI') return
    sessionStatus.value = 'HUMAN'
    messages.value.push({
      id: `ws-${message.id || ++seed}`,
      role: 'agent',
      content: message.content,
      time: formatTime(message.createdAt)
    })
    scrollToBottom()
  }
}

function closeSocket() {
  if (socket) {
    socket.onmessage = null
    socket.close()
    socket = null
  }
}

async function send() {
  const content = draft.value.trim()
  if (!content || sending.value) return
  draft.value = ''
  messages.value.push({ id: ++seed, role: 'user', content, time: nowTime() })
  sending.value = true
  thinking.value = true
  await scrollToBottom()
  try {
    const data = await chatApi.send(sessionKey.value, content)
    messages.value.push({
      id: ++seed,
      role: 'ai',
      content: data.answer,
      citations: data.citations || [],
      time: nowTime()
    })
    if (data.requiresHuman) sessionStatus.value = 'WAITING_HUMAN'
  } catch (error) {
    toast.error(error.message)
    messages.value.push({
      id: ++seed,
      role: 'system',
      content: `消息发送失败：${error.message}`,
      time: nowTime()
    })
  } finally {
    sending.value = false
    thinking.value = false
    scrollToBottom()
  }
}

async function loadHistory() {
  try {
    const history = await chatApi.history(sessionKey.value)
    messages.value = history.map((item) => ({
      id: `h-${item.id}`,
      role: mapSender(item.senderType),
      content: item.content,
      time: formatTime(item.createdAt)
    }))
    if (!messages.value.length) messages.value = [greeting()]
    if (history.some((item) => item.senderType === 'AGENT')) sessionStatus.value = 'HUMAN'
    await scrollToBottom()
  } catch {
    sessionKey.value = ''
    sessionStatus.value = 'AI'
    messages.value = []
    persist()
    toast.info('历史会话已失效，请重新开始对话')
  }
}

function resetSession() {
  closeSocket()
  sessionKey.value = ''
  sessionStatus.value = 'AI'
  messages.value = []
  draft.value = ''
  persist()
}

async function openTicket() {
  if (!connected.value) return
  ticketOpen.value = true
  ticketLoading.value = true
  ticketError.value = ''
  ticket.value = null
  try {
    ticket.value = await ticketApi.bySession(sessionKey.value)
    rating.value = ticket.value?.rating || 0
    feedback.value = ticket.value?.feedback || ''
  } catch (error) {
    ticketError.value = error.message
  } finally {
    ticketLoading.value = false
  }
}

async function submitRating() {
  if (!rating.value) return toast.error('请先选择评分')
  ratingSubmitting.value = true
  try {
    ticket.value = await ticketApi.evaluate(ticket.value.ticketNo, {
      rating: rating.value,
      feedback: feedback.value.trim()
    })
    toast.success('评价已提交，感谢你的反馈')
  } catch (error) {
    toast.error(error.message)
  } finally {
    ratingSubmitting.value = false
  }
}

onMounted(async () => {
  if (!sessionKey.value) return
  connectSocket()
  await loadHistory()
})

onBeforeUnmount(closeSocket)
</script>

<template>
  <div class="visitor">
    <div class="visitor__aurora visitor__aurora--one" />
    <div class="visitor__aurora visitor__aurora--two" />
    <div class="visitor__grid-lines" />

    <div class="visitor__grid">
      <section class="intro">
        <div class="intro__brand">
          <span class="intro__mark"><AppIcon name="sparkles" :size="19" /></span>
          <span class="intro__brand-text">
            <strong>AICS</strong>
            <small>AI CUSTOMER SERVICE</small>
          </span>
        </div>

        <p class="intro__eyebrow">
          <span class="dot dot--mint" />
          知识库驱动 · 人机无缝协同
        </p>

        <h1 class="intro__title">
          让每一次提问<br />
          都被<span class="grad-text">认真接住</span>
        </h1>

        <p class="intro__desc">
          基于企业私有知识库的智能应答，答不上来时自动转接人工坐席。从咨询、工单到评价，
          一条完整的服务链路，都在这一个页面里。
        </p>

        <ul class="intro__points">
          <li>
            <span class="point__icon point__icon--indigo"><AppIcon name="bolt" :size="17" /></span>
            <div>
              <strong>秒级响应</strong>
              <p>向量检索命中知识片段，大模型组织自然语言回答</p>
            </div>
          </li>
          <li>
            <span class="point__icon point__icon--violet"><AppIcon name="users" :size="17" /></span>
            <div>
              <strong>人机协同</strong>
              <p>识别到情绪或复杂问题时，自动进入人工接待队列</p>
            </div>
          </li>
          <li>
            <span class="point__icon point__icon--mint"><AppIcon name="shield" :size="17" /></span>
            <div>
              <strong>服务闭环</strong>
              <p>工单跟踪处理进度，结束后可对本次服务做出评价</p>
            </div>
          </li>
        </ul>

        <div class="intro__stats">
          <div>
            <strong>7 × 24</strong>
            <span>持续在线</span>
          </div>
          <div>
            <strong>&lt; 3s</strong>
            <span>首响时长</span>
          </div>
          <div>
            <strong>全链路</strong>
            <span>会话可追溯</span>
          </div>
        </div>

        <div class="intro__foot">
          <router-link to="/console" class="btn btn-primary">
            进入坐席控制台
            <AppIcon name="arrowRight" :size="16" />
          </router-link>
          <a class="intro__link" href="/doc.html" target="_blank" rel="noreferrer">
            接口文档
            <AppIcon name="external" :size="14" />
          </a>
        </div>
      </section>

      <section class="chat-card">
        <header class="chat-head">
          <div class="chat-avatar">
            <AppIcon :name="humanMode ? 'user' : 'sparkles'" :size="20" />
            <span class="chat-avatar__badge" :class="`chat-avatar__badge--${statusTone}`" />
          </div>
          <div class="chat-head__meta">
            <strong>{{ statusText }}</strong>
            <span>
              <i class="dot" :class="`dot--${statusTone}`" />
              {{ statusHint }}
            </span>
          </div>
          <button v-if="connected" class="icon-btn" title="重新开始" @click="resetSession">
            <AppIcon name="refresh" :size="16" />
          </button>
        </header>

        <div v-if="connected" class="handoff" :class="{ 'handoff--active': sessionStatus === 'HUMAN' }">
          <span class="handoff__icon"><AppIcon name="users" :size="15" /></span>
          <p>{{ handoffText }}</p>
        </div>

        <div ref="scroller" class="chat-body scroll">
          <div v-if="!connected" class="connect">
            <div class="connect__icon"><AppIcon name="chat" :size="24" /></div>
            <h2>开始之前，先接入一个知识库</h2>
            <p class="connect__desc">填写企业编码和知识库 ID，即可创建专属会话。</p>

            <div class="connect__form">
              <div class="field">
                <label class="label" for="enterprise-code">企业编码</label>
                <input
                  id="enterprise-code"
                  v-model="form.enterpriseCode"
                  class="input"
                  placeholder="例如 ENT-82FAB733"
                  autocomplete="off"
                />
              </div>
              <div class="field">
                <label class="label" for="kb-id">知识库 ID</label>
                <input
                  id="kb-id"
                  v-model="form.knowledgeBaseId"
                  class="input"
                  inputmode="numeric"
                  placeholder="例如 1"
                  autocomplete="off"
                />
              </div>
              <div class="field">
                <label class="label" for="customer-name">你的称呼 <span class="label__opt">选填</span></label>
                <input
                  id="customer-name"
                  v-model="form.customerName"
                  class="input"
                  placeholder="怎么称呼你？"
                  maxlength="50"
                />
              </div>
              <button class="btn btn-primary btn-block" :disabled="connecting" @click="start">
                {{ connecting ? '正在接入…' : '开始对话' }}
                <AppIcon v-if="!connecting" name="arrowRight" :size="16" />
              </button>
            </div>

            <p class="connect__hint">
              会话创建后，AI 会基于知识库内容回答；如果问题超出范围，会自动为你转接人工客服。
            </p>
          </div>

          <template v-else>
            <div v-for="message in messages" :key="message.id" class="msg" :class="`msg--${message.role}`">
              <span v-if="message.role !== 'system'" class="msg__avatar">
                <AppIcon :name="message.role === 'user' ? 'user' : message.role === 'agent' ? 'users' : 'sparkles'" :size="13" />
              </span>
              <div v-if="message.role === 'system'" class="msg__system">{{ message.content }}</div>
              <div v-else class="msg__stack">
                <div class="msg__bubble">
                  <p>{{ message.content }}</p>
                  <details v-if="message.citations && message.citations.length" class="cites">
                    <summary>
                      <AppIcon name="book" :size="13" />
                      参考了 {{ message.citations.length }} 条知识
                    </summary>
                    <div
                      v-for="(cite, index) in message.citations"
                      :key="cite.chunkId || index"
                      class="cites__item"
                    >
                      <span class="cites__score">{{ cite.score ? cite.score.toFixed(2) : '—' }}</span>
                      <p>{{ cite.content }}</p>
                    </div>
                  </details>
                </div>
                <span class="msg__time">{{ message.time }}</span>
              </div>
            </div>

            <div v-if="thinking" class="msg msg--ai">
              <span class="msg__avatar"><AppIcon name="sparkles" :size="13" /></span>
              <div class="msg__bubble msg__bubble--typing">
                <LoadingDots />
              </div>
            </div>
          </template>
        </div>

        <footer v-if="connected" class="chat-foot">
          <div v-if="showQuick" class="quick">
            <button
              v-for="question in quickQuestions"
              :key="question"
              type="button"
              class="quick__item"
              @click="draft = question; send()"
            >
              {{ question }}
            </button>
          </div>

          <form class="composer" @submit.prevent="send">
            <textarea
              v-model="draft"
              class="composer__input scroll"
              rows="1"
              maxlength="1000"
              placeholder="说说你遇到的问题…"
              @keydown.enter.exact.prevent="send"
            />
            <button class="composer__send" :disabled="!draft.trim() || sending" aria-label="发送">
              <AppIcon name="send" :size="17" />
            </button>
          </form>

          <div class="chat-foot__meta">
            <span>AI 生成内容仅供参考</span>
            <button class="chat-foot__link" @click="openTicket">工单 / 服务评价</button>
          </div>
        </footer>
      </section>
    </div>

    <AppModal v-model="ticketOpen" title="服务工单" subtitle="查看本次会话的工单状态并做出评价" width="460px">
      <div v-if="ticketLoading" class="ticket-loading">
        <div class="skeleton" style="height: 22px; width: 60%" />
        <div class="skeleton" style="height: 14px; width: 90%" />
        <div class="skeleton" style="height: 14px; width: 75%" />
      </div>

      <EmptyState
        v-else-if="!ticket"
        title="本次会话暂无工单"
        :description="ticketError || '当问题需要人工跟进时，坐席会为你创建工单，处理完成后可以在这里评价。'"
        icon="ticket"
      />

      <div v-else class="ticket">
        <div class="ticket__top">
          <span class="ticket__no">{{ ticket.ticketNo }}</span>
          <span class="chip" :class="`chip--${ticketStatusMap[ticket.status]?.tone || 'gray'}`">
            <i class="chip__dot" />
            {{ ticketStatusMap[ticket.status]?.label || ticket.status }}
          </span>
        </div>
        <h4 class="ticket__title">{{ ticket.title }}</h4>
        <p v-if="ticket.description" class="ticket__desc">{{ ticket.description }}</p>

        <dl class="ticket__meta">
          <div>
            <dt>优先级</dt>
            <dd>{{ priorityMap[ticket.priority] || ticket.priority }}</dd>
          </div>
          <div>
            <dt>创建时间</dt>
            <dd>{{ ticket.createdAt ? ticket.createdAt.replace('T', ' ').slice(0, 16) : '—' }}</dd>
          </div>
        </dl>

        <div class="rate">
          <p class="rate__title">{{ ticket.rating ? '你的评价' : '这次服务体验如何？' }}</p>
          <RatingStars v-model="rating" :readonly="Boolean(ticket.rating)" />
          <textarea
            v-model="feedback"
            class="textarea rate__feedback"
            :disabled="Boolean(ticket.rating)"
            maxlength="500"
            placeholder="留下你的建议（选填）"
          />
          <button
            v-if="!ticket.rating"
            class="btn btn-primary btn-block"
            :disabled="ratingSubmitting"
            @click="submitRating"
          >
            {{ ratingSubmitting ? '提交中…' : '提交评价' }}
          </button>
          <p v-else class="rate__done">
            <AppIcon name="check" :size="14" />
            感谢你的评价
          </p>
        </div>
      </div>
    </AppModal>
  </div>
</template>

<style scoped>
.visitor {
  position: relative;
  min-height: 100vh;
  padding: 48px 56px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  background: radial-gradient(1200px 600px at 8% 0%, #eef1ff 0%, transparent 60%),
    radial-gradient(900px 500px at 92% 100%, #f6ecff 0%, transparent 55%), #f7f8fd;
}

.visitor__aurora {
  position: absolute;
  border-radius: 50%;
  filter: blur(90px);
  opacity: 0.55;
  pointer-events: none;
}

.visitor__aurora--one {
  top: -140px;
  right: 8%;
  width: 420px;
  height: 420px;
  background: linear-gradient(140deg, #a5b4fc, #c4b5fd);
}

.visitor__aurora--two {
  bottom: -180px;
  left: 4%;
  width: 460px;
  height: 460px;
  background: linear-gradient(140deg, #bae6fd, #fbcfe8);
}

.visitor__grid-lines {
  position: absolute;
  inset: 0;
  background-image: linear-gradient(rgba(99, 102, 241, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(99, 102, 241, 0.045) 1px, transparent 1px);
  background-size: 64px 64px;
  mask-image: radial-gradient(circle at 50% 40%, black, transparent 72%);
  pointer-events: none;
}

.visitor__grid {
  position: relative;
  display: grid;
  grid-template-columns: minmax(0, 1.05fr) 452px;
  gap: 72px;
  width: min(1180px, 100%);
  align-items: center;
}

/* ---------- intro ---------- */
.intro__brand {
  display: flex;
  align-items: center;
  gap: 11px;
  margin-bottom: 36px;
}

.intro__mark {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border-radius: 13px;
  background: linear-gradient(140deg, #4f46e5, #7c3aed 55%, #ec4899);
  color: #fff;
  box-shadow: 0 14px 26px -14px rgba(88, 63, 214, 0.85);
}

.intro__brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.15;
}

.intro__brand-text strong {
  font-size: 17px;
  font-weight: 750;
  letter-spacing: 0.08em;
}

.intro__brand-text small {
  margin-top: 2px;
  font-size: 9.5px;
  font-weight: 600;
  letter-spacing: 0.2em;
  color: var(--ink-4);
}

.intro__eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  padding: 6px 13px 6px 11px;
  border: 1px solid rgba(148, 163, 184, 0.28);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.7);
  color: var(--ink-3);
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.01em;
  backdrop-filter: blur(8px);
}

.intro__title {
  margin-top: 24px;
  font-size: clamp(38px, 4.4vw, 56px);
  font-weight: 780;
  line-height: 1.14;
  letter-spacing: -0.035em;
  color: var(--ink);
}

.intro__desc {
  max-width: 470px;
  margin-top: 22px;
  font-size: 15px;
  line-height: 1.85;
  color: var(--ink-3);
}

.intro__points {
  display: flex;
  flex-direction: column;
  gap: 18px;
  margin: 34px 0 0;
  padding: 0;
  list-style: none;
}

.intro__points li {
  display: flex;
  gap: 14px;
  align-items: flex-start;
}

.intro__points strong {
  font-size: 14px;
  font-weight: 700;
  color: var(--ink);
}

.intro__points p {
  margin-top: 3px;
  font-size: 12.5px;
  line-height: 1.65;
  color: var(--ink-4);
}

.point__icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  flex: none;
  border-radius: 12px;
}

.point__icon--indigo {
  background: #eef0ff;
  color: #4f46e5;
}

.point__icon--violet {
  background: #f4edff;
  color: #7c3aed;
}

.point__icon--mint {
  background: #e6f7f4;
  color: #0f9f8f;
}

.intro__stats {
  display: flex;
  gap: 40px;
  margin-top: 38px;
  padding-top: 26px;
  border-top: 1px solid rgba(148, 163, 184, 0.24);
}

.intro__stats div {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.intro__stats strong {
  font-size: 21px;
  font-weight: 750;
  letter-spacing: -0.02em;
  color: var(--ink);
}

.intro__stats span {
  font-size: 11.5px;
  color: var(--ink-4);
}

.intro__foot {
  display: flex;
  align-items: center;
  gap: 22px;
  margin-top: 34px;
}

.intro__foot .btn-primary {
  height: 46px;
  padding: 0 22px;
  border-radius: 14px;
}

.intro__link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: var(--ink-3);
  font-size: 13px;
  font-weight: 600;
  transition: color 0.18s ease;
}

.intro__link:hover {
  color: var(--brand);
}

/* ---------- chat card ---------- */
.chat-card {
  display: flex;
  flex-direction: column;
  height: min(760px, calc(100vh - 96px));
  min-height: 560px;
  border: 1px solid rgba(255, 255, 255, 0.9);
  border-radius: 28px;
  background: rgba(255, 255, 255, 0.82);
  box-shadow: 0 50px 100px -50px rgba(49, 46, 129, 0.55), 0 2px 0 rgba(255, 255, 255, 0.8) inset;
  backdrop-filter: blur(22px);
  overflow: hidden;
}

.chat-head {
  position: relative;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 18px 20px;
  background: linear-gradient(120deg, #f3f4ff 0%, #faf5ff 55%, #fff1f7 100%);
  border-bottom: 1px solid rgba(226, 232, 240, 0.8);
}

.chat-head::after {
  content: "";
  position: absolute;
  left: 20px;
  right: 20px;
  bottom: -1px;
  height: 1px;
  background: linear-gradient(90deg, transparent, rgba(129, 140, 248, 0.5), transparent);
}

.chat-avatar {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 46px;
  height: 46px;
  flex: none;
  border-radius: 15px;
  background: linear-gradient(140deg, #4f46e5, #7c3aed 60%, #ec4899);
  color: #fff;
  box-shadow: 0 12px 24px -14px rgba(79, 70, 229, 0.9);
}

.chat-avatar__badge {
  position: absolute;
  right: -2px;
  bottom: -2px;
  width: 12px;
  height: 12px;
  border-radius: 50%;
  border: 2px solid #fff;
}

.chat-avatar__badge--mint {
  background: #10b981;
}

.chat-avatar__badge--amber {
  background: var(--amber);
}

.chat-head__meta {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}

.chat-head__meta strong {
  font-size: 15px;
  font-weight: 700;
  letter-spacing: -0.01em;
}

.chat-head__meta span {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 11.5px;
  color: var(--ink-4);
}

.chat-head .icon-btn {
  margin-left: auto;
  background: rgba(255, 255, 255, 0.7);
  border-color: rgba(203, 213, 225, 0.7);
}

.handoff {
  display: flex;
  align-items: flex-start;
  gap: 9px;
  margin: 14px 18px 0;
  padding: 10px 12px;
  border: 1px solid #fbe2b7;
  border-radius: 12px;
  background: #fffaf0;
  color: #92621b;
  font-size: 12px;
  line-height: 1.55;
}

.handoff--active {
  border-color: #bfe8e1;
  background: #f1fbf8;
  color: #0b7c6f;
}

.handoff__icon {
  display: flex;
  margin-top: 1px;
  flex: none;
}

.chat-body {
  flex: 1;
  padding: 18px 18px 8px;
  overflow-y: auto;
  background: linear-gradient(180deg, rgba(251, 252, 255, 0.6), rgba(246, 248, 255, 0.9));
}

/* connect */
.connect {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 14px 8px 24px;
  text-align: center;
}

.connect__icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 56px;
  height: 56px;
  margin-bottom: 16px;
  border-radius: 18px;
  background: linear-gradient(145deg, #eef0ff, #f6ecff);
  color: var(--brand);
}

.connect h2 {
  font-size: 16.5px;
  font-weight: 700;
  letter-spacing: -0.01em;
}

.connect__desc {
  margin-top: 7px;
  font-size: 12.5px;
  color: var(--ink-4);
}

.connect__form {
  display: flex;
  flex-direction: column;
  gap: 14px;
  width: 100%;
  margin-top: 22px;
  text-align: left;
}

.label__opt {
  margin-left: 4px;
  font-weight: 500;
  color: var(--ink-4);
}

.connect__form .btn {
  margin-top: 4px;
}

.connect__hint {
  margin-top: 18px;
  font-size: 11.5px;
  line-height: 1.7;
  color: var(--ink-4);
}

/* messages */
.msg {
  display: flex;
  align-items: flex-end;
  gap: 9px;
  margin-bottom: 15px;
}

.msg--user {
  flex-direction: row-reverse;
}

.msg__avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 27px;
  height: 27px;
  flex: none;
  border-radius: 9px;
  background: #fff;
  border: 1px solid var(--line);
  color: var(--brand);
  box-shadow: var(--shadow-sm);
}

.msg--user .msg__avatar {
  background: #eef0ff;
  border-color: #dfe3ff;
}

.msg--agent .msg__avatar {
  background: #e6f7f4;
  border-color: #cdeee8;
  color: #0b7c6f;
}

.msg__stack {
  display: flex;
  flex-direction: column;
  gap: 4px;
  max-width: 80%;
}

.msg--user .msg__stack {
  align-items: flex-end;
}

.msg__bubble {
  padding: 11px 14px;
  border-radius: 16px 16px 16px 5px;
  background: #fff;
  border: 1px solid #eef0f7;
  box-shadow: 0 8px 20px -18px rgba(23, 32, 64, 0.6);
  font-size: 13.5px;
  line-height: 1.7;
  color: var(--ink-2);
  word-break: break-word;
}

.msg__bubble p {
  white-space: pre-wrap;
}

.msg--user .msg__bubble {
  border: 0;
  border-radius: 16px 16px 5px 16px;
  background: linear-gradient(135deg, #5b54ea, #7c3aed);
  color: #fff;
  box-shadow: 0 14px 26px -18px rgba(79, 70, 229, 0.9);
}

.msg__bubble--typing {
  padding: 12px 16px;
  color: var(--brand);
}

.msg__time {
  padding: 0 2px;
  font-size: 10.5px;
  color: #aab1c5;
}

.msg__system {
  width: 100%;
  padding: 7px 12px;
  border-radius: 10px;
  background: #f4f5fa;
  color: var(--ink-4);
  font-size: 11.5px;
  line-height: 1.6;
  text-align: center;
}

/* citations */
.cites {
  margin-top: 9px;
  padding-top: 8px;
  border-top: 1px dashed #e8ebf4;
}

.cites summary {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  color: var(--ink-4);
  font-size: 11px;
  font-weight: 600;
  cursor: pointer;
  list-style: none;
  user-select: none;
}

.cites summary::-webkit-details-marker {
  display: none;
}

.cites summary:hover {
  color: var(--brand);
}

.cites__item {
  display: flex;
  gap: 8px;
  margin-top: 8px;
  padding: 8px 10px;
  border-radius: 9px;
  background: #f8f9fe;
}

.cites__score {
  flex: none;
  height: 18px;
  padding: 0 6px;
  border-radius: 5px;
  background: #eef0ff;
  color: #4f46e5;
  font-size: 10px;
  font-weight: 700;
  line-height: 18px;
}

.cites__item p {
  font-size: 11.5px;
  line-height: 1.6;
  color: var(--ink-3);
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

/* composer */
.chat-foot {
  padding: 10px 16px 14px;
  border-top: 1px solid rgba(232, 235, 244, 0.9);
  background: rgba(255, 255, 255, 0.92);
}

.quick {
  display: flex;
  gap: 7px;
  padding: 2px 2px 10px;
  overflow-x: auto;
  scrollbar-width: none;
}

.quick::-webkit-scrollbar {
  display: none;
}

.quick__item {
  flex: none;
  height: 28px;
  padding: 0 11px;
  border: 1px solid #e3e7f3;
  border-radius: 999px;
  background: #fbfcff;
  color: var(--ink-3);
  font-size: 11.5px;
  font-weight: 550;
  transition: 0.18s ease;
}

.quick__item:hover {
  border-color: #c7cdf5;
  background: #f3f4ff;
  color: var(--brand-deep);
}

.composer {
  display: flex;
  align-items: flex-end;
  gap: 8px;
  padding: 6px 6px 6px 14px;
  border: 1px solid #e1e5f0;
  border-radius: 16px;
  background: #fff;
  transition: border-color 0.18s ease, box-shadow 0.18s ease;
}

.composer:focus-within {
  border-color: #b9c0f2;
  box-shadow: 0 0 0 4px rgba(99, 102, 241, 0.1);
}

.composer__input {
  flex: 1;
  max-height: 96px;
  padding: 9px 0;
  border: 0;
  background: transparent;
  font-size: 13.5px;
  line-height: 1.6;
  resize: none;
  outline: none;
}

.composer__input::placeholder {
  color: #a8b0c4;
}

.composer__send {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  flex: none;
  border: 0;
  border-radius: 12px;
  background: linear-gradient(135deg, #4f46e5, #7c3aed);
  color: #fff;
  box-shadow: 0 10px 20px -12px rgba(79, 70, 229, 0.9);
  transition: 0.18s ease;
}

.composer__send:hover:not(:disabled) {
  transform: translateY(-1px);
}

.composer__send:disabled {
  opacity: 0.45;
  box-shadow: none;
  cursor: not-allowed;
}

.chat-foot__meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 9px 4px 0;
  font-size: 10.5px;
  color: #aab1c5;
}

.chat-foot__link {
  padding: 0;
  border: 0;
  background: none;
  color: var(--brand);
  font-size: 10.5px;
  font-weight: 600;
}

.chat-foot__link:hover {
  text-decoration: underline;
}

/* ticket modal */
.ticket-loading {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 10px 0 18px;
}

.ticket__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.ticket__no {
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.04em;
  color: var(--ink-4);
}

.ticket__title {
  margin-top: 12px;
  font-size: 16px;
  font-weight: 700;
  line-height: 1.5;
}

.ticket__desc {
  margin-top: 8px;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--ink-3);
  white-space: pre-wrap;
}

.ticket__meta {
  display: flex;
  gap: 40px;
  margin: 16px 0 0;
  padding: 12px 14px;
  border-radius: 12px;
  background: #f8f9fd;
}

.ticket__meta dt {
  font-size: 10.5px;
  color: var(--ink-4);
}

.ticket__meta dd {
  margin: 3px 0 0;
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-2);
}

.rate {
  margin-top: 20px;
  padding-top: 18px;
  border-top: 1px solid var(--line);
}

.rate__title {
  margin-bottom: 10px;
  font-size: 13.5px;
  font-weight: 700;
}

.rate__feedback {
  min-height: 72px;
  margin: 12px 0;
  font-size: 13px;
}

.rate__done {
  display: flex;
  align-items: center;
  gap: 7px;
  margin-top: 12px;
  color: var(--mint);
  font-size: 12.5px;
  font-weight: 600;
}

/* ---------- responsive ---------- */
@media (max-width: 1180px) {
  .visitor {
    padding: 36px 32px;
  }

  .visitor__grid {
    grid-template-columns: minmax(0, 1fr) 420px;
    gap: 40px;
  }

  .intro__title {
    font-size: 42px;
  }
}

@media (max-width: 960px) {
  .visitor {
    padding: 32px 20px;
    align-items: flex-start;
  }

  .visitor__grid {
    grid-template-columns: 1fr;
    gap: 34px;
    max-width: 520px;
  }

  .intro__brand {
    margin-bottom: 22px;
  }

  .intro__title {
    font-size: 36px;
  }

  .intro__points,
  .intro__stats {
    display: none;
  }

  .intro__desc {
    margin-top: 16px;
    font-size: 14px;
  }

  .intro__foot {
    margin-top: 24px;
  }

  .chat-card {
    height: 620px;
    min-height: 520px;
  }
}

@media (max-width: 560px) {
  .visitor {
    padding: 22px 14px;
  }

  .intro__title {
    font-size: 31px;
  }

  .chat-card {
    height: 68vh;
    min-height: 480px;
    border-radius: 22px;
  }

  .intro__foot {
    flex-wrap: wrap;
    gap: 14px;
  }
}
</style>
