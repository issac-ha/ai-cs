<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { agentApi, ticketApi } from '../api'
import { toast } from '../stores/toast'
import AppIcon from '../components/AppIcon.vue'
import EmptyState from '../components/EmptyState.vue'
import LoadingDots from '../components/LoadingDots.vue'
import TicketCreateModal from '../components/TicketCreateModal.vue'

const tabs = [
  { value: 'WAITING_HUMAN', label: '待接入', tone: 'amber' },
  { value: 'HUMAN', label: '服务中', tone: 'mint' },
  { value: 'CLOSED', label: '已结束', tone: 'gray' }
]

const tab = ref('WAITING_HUMAN')
const sessions = ref([])
const loadingSessions = ref(true)
const selectedId = ref(null)
const messages = ref([])
const loadingMessages = ref(false)
const draft = ref('')
const sending = ref(false)
const claiming = ref(null)
const ticketModal = ref(false)
const ticketOfSession = ref(null)
const scroller = ref(null)

const selected = computed(() => sessions.value.find((item) => item.id === selectedId.value))
const canReply = computed(() => selected.value?.status === 'HUMAN')
const sessionCount = computed(() => sessions.value.length)

let pollTimer = null

const statusMap = {
  WAITING_HUMAN: { label: '等待接入', tone: 'amber' },
  HUMAN: { label: '人工服务中', tone: 'mint' },
  CLOSED: { label: '已结束', tone: 'gray' }
}

function mapMessage(item) {
  const role =
    item.senderType === 'USER'
      ? 'user'
      : item.senderType === 'AGENT'
        ? 'agent'
        : item.senderType === 'SYSTEM'
          ? 'system'
          : 'ai'
  return {
    id: item.id,
    role,
    content: item.content,
    time: item.createdAt ? item.createdAt.replace('T', ' ').slice(11, 16) : ''
  }
}

async function loadSessions(silent = false) {
  if (!silent) loadingSessions.value = true
  try {
    const list = await agentApi.sessions(tab.value)
    sessions.value = list
    if (!silent && !selectedId.value && list.length) {
      select(list[0])
    }
    if (selectedId.value && !list.some((item) => item.id === selectedId.value)) {
      selectedId.value = null
      messages.value = []
    }
  } catch (error) {
    if (!silent) toast.error(error.message)
  } finally {
    if (!silent) loadingSessions.value = false
  }
}

async function loadMessages(id, silent = false) {
  if (!silent) loadingMessages.value = true
  try {
    const list = await agentApi.messages(id)
    if (selectedId.value !== id) return
    const mapped = list.map(mapMessage)
    if (!silent || mapped.length !== messages.value.length) {
      messages.value = mapped
      scrollToBottom()
    }
  } catch (error) {
    if (!silent) toast.error(error.message)
  } finally {
    if (!silent) loadingMessages.value = false
  }
}

async function select(session) {
  if (selectedId.value === session.id) return
  selectedId.value = session.id
  messages.value = []
  ticketOfSession.value = null
  await loadMessages(session.id)
  loadTicket(session)
}

async function loadTicket(session) {
  try {
    ticketOfSession.value = await ticketApi.bySession(session.sessionKey)
  } catch {
    ticketOfSession.value = null
  }
}

function changeTab(value) {
  if (tab.value === value) return
  tab.value = value
  selectedId.value = null
  messages.value = []
  ticketOfSession.value = null
  loadSessions()
}

async function claim(session) {
  claiming.value = session.id
  try {
    await agentApi.claim(session.id)
    toast.success(`已接入 ${session.customerName || '访客'} 的会话`)
    tab.value = 'HUMAN'
    selectedId.value = null
    await loadSessions()
    const target = sessions.value.find((item) => item.id === session.id)
    if (target) await select(target)
  } catch (error) {
    toast.error(error.message)
  } finally {
    claiming.value = null
  }
}

async function send() {
  const content = draft.value.trim()
  if (!content || sending.value || !selected.value) return
  if (!canReply.value) return toast.info('请先接入会话再回复')
  sending.value = true
  try {
    const created = await agentApi.reply(selected.value.id, content)
    messages.value.push(mapMessage(created))
    draft.value = ''
    scrollToBottom()
  } catch (error) {
    toast.error(error.message)
  } finally {
    sending.value = false
  }
}

async function scrollToBottom() {
  await nextTick()
  const el = scroller.value
  if (el) el.scrollTop = el.scrollHeight
}

function refresh() {
  loadSessions(true)
  if (selectedId.value) loadMessages(selectedId.value, true)
}

function formatTime(value) {
  if (!value) return '—'
  return value.replace('T', ' ').slice(5, 16)
}

watch(selectedId, () => {
  ticketModal.value = false
})

onMounted(() => {
  loadSessions()
  pollTimer = window.setInterval(refresh, 6000)
})

onBeforeUnmount(() => {
  if (pollTimer) window.clearInterval(pollTimer)
})
</script>

<template>
  <div class="workbench">
    <aside class="card queue">
      <div class="queue__tabs">
        <button
          v-for="item in tabs"
          :key="item.value"
          class="queue__tab"
          :class="{ 'is-active': tab === item.value }"
          @click="changeTab(item.value)"
        >
          {{ item.label }}
        </button>
      </div>

      <div class="queue__meta">
        <span>共 {{ sessionCount }} 个会话</span>
        <button class="queue__refresh" :disabled="loadingSessions" @click="loadSessions()">
          <AppIcon name="refresh" :size="13" />
          刷新
        </button>
      </div>

      <div class="queue__list scroll">
        <template v-if="loadingSessions && !sessions.length">
          <div v-for="n in 4" :key="n" class="queue-skeleton">
            <div class="skeleton" style="width: 36px; height: 36px; border-radius: 11px" />
            <div class="queue-skeleton__text">
              <div class="skeleton" style="width: 60%; height: 12px" />
              <div class="skeleton" style="width: 80%; height: 10px" />
            </div>
          </div>
        </template>

        <template v-else-if="sessions.length">
          <button
            v-for="session in sessions"
            :key="session.id"
            class="queue__item"
            :class="{ 'is-active': session.id === selectedId }"
            @click="select(session)"
          >
            <span class="queue__avatar">{{ (session.customerName || '访').slice(0, 1) }}</span>
            <span class="queue__info">
              <strong>{{ session.customerName || '网页访客' }}</strong>
              <small>#{{ session.id }} · {{ formatTime(session.createdAt) }}</small>
            </span>
            <span class="chip" :class="`chip--${statusMap[session.status]?.tone || 'gray'}`">
              {{ statusMap[session.status]?.label || session.status }}
            </span>
            <span
              v-if="session.status === 'WAITING_HUMAN'"
              class="queue__claim"
              role="button"
              tabindex="0"
              @click.stop="claim(session)"
            >
              {{ claiming === session.id ? '接入中' : '接入' }}
            </span>
          </button>
        </template>

        <EmptyState
          v-else
          :title="tab === 'WAITING_HUMAN' ? '暂无等待会话' : '这里还没有会话'"
          :description="
            tab === 'WAITING_HUMAN'
              ? '客户转人工后会自动进入队列，页面每 6 秒自动刷新。'
              : '切换上方标签查看其他状态的会话。'
          "
          icon="inbox"
        />
      </div>
    </aside>

    <section class="card talk">
      <template v-if="selected">
        <header class="talk__head">
          <span class="talk__avatar">{{ (selected.customerName || '访').slice(0, 1) }}</span>
          <div class="talk__who">
            <strong>{{ selected.customerName || '网页访客' }}</strong>
            <span>
              会话 #{{ selected.id }} · 知识库 {{ selected.knowledgeBaseId }}
              <span class="chip" :class="`chip--${statusMap[selected.status]?.tone || 'gray'}`">
                {{ statusMap[selected.status]?.label || selected.status }}
              </span>
            </span>
          </div>
          <div class="talk__actions">
            <span v-if="ticketOfSession" class="chip chip--violet">
              <AppIcon name="ticket" :size="12" />
              {{ ticketOfSession.ticketNo }}
            </span>
            <button
              v-else-if="selected.status === 'HUMAN'"
              class="btn btn-soft btn-sm"
              @click="ticketModal = true"
            >
              <AppIcon name="ticket" :size="13" />
              生成工单
            </button>
            <button class="icon-btn" title="刷新消息" @click="loadMessages(selected.id)">
              <AppIcon name="refresh" :size="15" />
            </button>
          </div>
        </header>

        <div ref="scroller" class="talk__body scroll">
          <div v-if="loadingMessages && !messages.length" class="talk__loading">
            <div class="skeleton" style="width: 60%; height: 46px" />
            <div class="skeleton" style="width: 45%; height: 40px; margin-left: auto" />
            <div class="skeleton" style="width: 55%; height: 52px" />
          </div>

          <div v-else-if="messages.length" class="thread">
            <div v-for="message in messages" :key="message.id" class="bubble" :class="`bubble--${message.role}`">
              <template v-if="message.role === 'system'">
                <span class="bubble__system">{{ message.content }}</span>
              </template>
              <template v-else>
                <span v-if="message.role !== 'agent'" class="bubble__avatar">
                  <AppIcon :name="message.role === 'user' ? 'user' : 'sparkles'" :size="12" />
                </span>
                <div class="bubble__stack">
                  <span class="bubble__tag">
                    {{ message.role === 'user' ? '客户' : message.role === 'agent' ? '我' : 'AI' }}
                  </span>
                  <div class="bubble__body">
                    <p>{{ message.content }}</p>
                  </div>
                  <span class="bubble__time">{{ message.time }}</span>
                </div>
              </template>
            </div>
          </div>

          <EmptyState
            v-else
            title="暂无消息"
            description="客户发送的消息会实时出现在这里。"
            icon="chat"
          />
        </div>

        <footer class="talk__foot">
          <div v-if="!canReply" class="talk__lock">
            <AppIcon name="clock" :size="14" />
            {{
              selected.status === 'WAITING_HUMAN'
                ? '该会话尚未接入，请先点击「接入」后再回复。'
                : '会话已结束，无法继续回复。'
            }}
          </div>
          <form class="composer" :class="{ 'is-disabled': !canReply }" @submit.prevent="send">
            <textarea
              v-model="draft"
              class="composer__input"
              rows="2"
              maxlength="1000"
              :disabled="!canReply"
              placeholder="输入回复内容，Enter 发送 / Shift + Enter 换行"
              @keydown.enter.exact.prevent="send"
            />
            <button class="btn btn-primary btn-sm" type="submit" :disabled="!canReply || !draft.trim() || sending">
              <AppIcon name="send" :size="14" />
              {{ sending ? '发送中…' : '发送' }}
            </button>
          </form>
        </footer>
      </template>

      <div v-else class="talk__placeholder">
        <EmptyState
          title="选择左侧会话开始处理"
          description="接入等待中的会话后，可以查看完整对话、回复客户并生成工单。"
          icon="chat"
        />
      </div>
    </section>

    <TicketCreateModal
      v-model="ticketModal"
      :session-id="selectedId || ''"
      @created="loadTicket(selected)"
    />
  </div>
</template>

<style scoped>
.workbench {
  display: grid;
  grid-template-columns: 336px minmax(0, 1fr);
  gap: 20px;
  height: calc(100vh - 148px);
  min-height: 520px;
}

/* ---------- queue ---------- */
.queue {
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.queue__tabs {
  display: flex;
  gap: 4px;
  margin: 14px 14px 0;
  padding: 4px;
  border-radius: 11px;
  background: #f1f3f9;
}

.queue__tab {
  flex: 1;
  height: 32px;
  border: 0;
  border-radius: 8px;
  background: transparent;
  color: var(--ink-4);
  font-size: 12px;
  font-weight: 600;
  transition: 0.18s ease;
}

.queue__tab.is-active {
  background: #fff;
  color: var(--ink);
  box-shadow: 0 3px 10px -6px rgba(17, 24, 39, 0.3);
}

.queue__meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 18px 8px;
  font-size: 11px;
  color: var(--ink-4);
}

.queue__refresh {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  border: 0;
  background: none;
  color: var(--ink-4);
  font-size: 11px;
  font-weight: 600;
}

.queue__refresh:hover:not(:disabled) {
  color: var(--brand);
}

.queue__list {
  flex: 1;
  padding: 4px 10px 12px;
  overflow-y: auto;
}

.queue-skeleton {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 12px;
}

.queue-skeleton__text {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 7px;
}

.queue__item {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  margin-bottom: 4px;
  padding: 11px 12px;
  border: 1px solid transparent;
  border-radius: 13px;
  background: transparent;
  text-align: left;
  transition: 0.18s ease;
}

.queue__item:hover {
  background: #f8f9fe;
}

.queue__item.is-active {
  border-color: #dfe3ff;
  background: linear-gradient(120deg, #f2f4ff, #faf5ff);
}

.queue__avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  flex: none;
  border-radius: 11px;
  background: linear-gradient(145deg, #eef0ff, #f6ecff);
  color: #5b54ea;
  font-size: 13px;
  font-weight: 700;
}

.queue__info {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
  margin-right: auto;
}

.queue__info strong {
  overflow: hidden;
  font-size: 12.5px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.queue__info small {
  color: var(--ink-4);
  font-size: 10.5px;
}

.queue__item .chip {
  height: 21px;
  padding: 0 8px;
  font-size: 10.5px;
}

.queue__claim {
  padding: 4px 9px;
  border-radius: 7px;
  background: linear-gradient(135deg, #4f46e5, #7c3aed);
  color: #fff;
  font-size: 10.5px;
  font-weight: 600;
  cursor: pointer;
}

/* ---------- talk ---------- */
.talk {
  display: flex;
  flex-direction: column;
  min-width: 0;
  overflow: hidden;
}

.talk__head {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 20px;
  border-bottom: 1px solid var(--line);
  background: linear-gradient(120deg, #f8f9ff, #fdfaff);
}

.talk__avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  flex: none;
  border-radius: 13px;
  background: linear-gradient(140deg, #4f46e5, #7c3aed);
  color: #fff;
  font-size: 15px;
  font-weight: 700;
}

.talk__who {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.talk__who strong {
  font-size: 14px;
  font-weight: 700;
}

.talk__who > span {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 11px;
  color: var(--ink-4);
}

.talk__who .chip {
  height: 20px;
  padding: 0 8px;
  font-size: 10px;
}

.talk__actions {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-left: auto;
}

.talk__body {
  flex: 1;
  padding: 20px;
  overflow-y: auto;
  background: linear-gradient(180deg, #fbfcff, #f7f9ff);
}

.talk__loading {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.thread {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.bubble {
  display: flex;
  align-items: flex-end;
  gap: 9px;
}

.bubble--agent {
  flex-direction: row-reverse;
}

.bubble--system {
  justify-content: center;
}

.bubble__avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 26px;
  height: 26px;
  flex: none;
  border-radius: 8px;
  border: 1px solid var(--line);
  background: #fff;
  color: var(--brand);
}

.bubble--user .bubble__avatar {
  background: #eef0ff;
  border-color: #dfe3ff;
}

.bubble__stack {
  display: flex;
  flex-direction: column;
  gap: 4px;
  max-width: min(72%, 560px);
}

.bubble--agent .bubble__stack {
  align-items: flex-end;
}

.bubble__tag {
  padding: 0 2px;
  font-size: 10px;
  color: var(--ink-4);
}

.bubble__body {
  padding: 10px 14px;
  border: 1px solid #eef0f7;
  border-radius: 14px 14px 14px 5px;
  background: #fff;
  box-shadow: 0 8px 20px -20px rgba(23, 32, 64, 0.6);
  font-size: 13px;
  line-height: 1.7;
  color: var(--ink-2);
}

.bubble__body p {
  white-space: pre-wrap;
  word-break: break-word;
}

.bubble--ai .bubble__body {
  border-color: #e5e8ff;
  background: #f7f8ff;
}

.bubble--agent .bubble__body {
  border: 0;
  border-radius: 14px 14px 5px 14px;
  background: linear-gradient(135deg, #5b54ea, #7c3aed);
  color: #fff;
  box-shadow: 0 14px 26px -20px rgba(79, 70, 229, 0.9);
}

.bubble__time {
  padding: 0 2px;
  font-size: 10px;
  color: #aab1c5;
}

.bubble__system {
  padding: 6px 12px;
  border-radius: 8px;
  background: #f1f3f9;
  color: var(--ink-4);
  font-size: 11px;
}

.talk__foot {
  padding: 12px 18px 16px;
  border-top: 1px solid var(--line);
  background: #fff;
}

.talk__lock {
  display: flex;
  align-items: center;
  gap: 7px;
  margin-bottom: 10px;
  padding: 8px 11px;
  border-radius: 9px;
  background: var(--amber-soft);
  color: #92621b;
  font-size: 11.5px;
}

.composer {
  display: flex;
  align-items: flex-end;
  gap: 10px;
  padding: 8px 8px 8px 14px;
  border: 1px solid var(--line-strong);
  border-radius: 14px;
  background: #fbfcff;
  transition: 0.18s ease;
}

.composer:focus-within {
  border-color: #b9c0f2;
  background: #fff;
  box-shadow: 0 0 0 4px rgba(99, 102, 241, 0.1);
}

.composer.is-disabled {
  background: #f6f7fb;
  opacity: 0.8;
}

.composer__input {
  flex: 1;
  min-height: 40px;
  max-height: 110px;
  padding: 8px 0;
  border: 0;
  background: transparent;
  font-size: 13px;
  line-height: 1.6;
  resize: none;
  outline: none;
}

.composer__input::placeholder {
  color: #a8b0c4;
}

.talk__placeholder {
  display: flex;
  flex: 1;
  align-items: center;
  justify-content: center;
  background: linear-gradient(180deg, #fbfcff, #f7f9ff);
}

@media (max-width: 1080px) {
  .workbench {
    grid-template-columns: 1fr;
    height: auto;
  }

  .queue {
    max-height: 320px;
  }

  .talk {
    min-height: 540px;
    height: calc(100vh - 360px);
  }
}

@media (max-width: 620px) {
  .talk__who > span {
    flex-wrap: wrap;
  }

  .talk__actions .btn {
    padding: 0 10px;
  }

  .bubble__stack {
    max-width: 84%;
  }
}
</style>
