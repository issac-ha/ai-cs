<script setup>
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { auth } from '../stores/auth'
import { toast } from '../stores/toast'

const route = useRoute()
const router = useRouter()

const mode = ref('login')
const submitting = ref(false)
const error = ref('')

const form = reactive({
  enterpriseName: '',
  username: '',
  password: ''
})

const isRegister = computed(() => mode.value === 'register')

function switchMode(next) {
  if (mode.value === next) return
  mode.value = next
  error.value = ''
}

async function submit() {
  error.value = ''
  if (!form.username.trim()) return (error.value = '请输入账号')
  if (!form.password) return (error.value = '请输入密码')
  if (isRegister.value) {
    if (!form.enterpriseName.trim()) return (error.value = '请输入企业名称')
    if (form.password.length < 8) return (error.value = '密码长度至少 8 位')
  }

  submitting.value = true
  try {
    if (isRegister.value) {
      await auth.register({
        enterpriseName: form.enterpriseName.trim(),
        username: form.username.trim(),
        password: form.password
      })
      toast.success('企业空间已创建，欢迎使用')
    } else {
      await auth.login({ username: form.username.trim(), password: form.password })
      toast.success('登录成功')
    }

    const redirect = route.query.redirect
    if (typeof redirect === 'string' && redirect.startsWith('/')) {
      router.push(redirect)
    } else {
      router.push({ name: auth.state.profile?.role === 'ADMIN' ? 'dashboard' : 'workbench' })
    }
  } catch (e) {
    error.value = e.message
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="login">
    <div class="login__stage">
      <div class="stage__grid" />
      <div class="stage__orb stage__orb--one" />
      <div class="stage__orb stage__orb--two" />

      <router-link class="stage__brand" to="/">
        <span class="stage__mark"><AppIcon name="sparkles" :size="19" /></span>
        <span>
          <strong>AICS</strong>
          <small>智能客服云</small>
        </span>
      </router-link>

      <div class="stage__content">
        <p class="stage__eyebrow">CUSTOMER SERVICE, REIMAGINED</p>
        <h1>把服务<br />做成<span>体验</span></h1>
        <p class="stage__desc">
          知识库、会话、工单与评价，收进同一条服务链路。坐席专注在人身上，
          重复的问题交给 AI。
        </p>

        <div class="preview">
          <div class="preview__row">
            <span class="preview__avatar"><AppIcon name="user" :size="12" /></span>
            <p>我买的商品想退货，流程是什么？</p>
          </div>
          <div class="preview__row preview__row--ai">
            <span class="preview__avatar preview__avatar--ai"><AppIcon name="sparkles" :size="12" /></span>
            <p>签收后 7 天内可在订单页发起退货，审核通过后会安排上门取件。</p>
          </div>
          <div class="preview__foot">
            <span class="dot dot--mint" />
            命中知识库《售后规则》· 相似度 0.93
          </div>
        </div>

        <div class="stage__metrics">
          <div>
            <strong>4.8</strong>
            <span>平均满意度</span>
          </div>
          <div>
            <strong>92%</strong>
            <span>AI 自助解决率</span>
          </div>
          <div>
            <strong>2.4s</strong>
            <span>平均响应</span>
          </div>
        </div>
      </div>

      <p class="stage__foot">AICS · 知识库驱动的人机协同客服系统</p>
    </div>

    <div class="login__panel">
      <div class="panel__inner">
        <router-link class="panel__back" to="/">
          <AppIcon name="arrowRight" :size="14" />
          返回访客端
        </router-link>

        <div class="panel__head">
          <h2>{{ isRegister ? '创建企业空间' : '欢迎回来' }}</h2>
          <p>{{ isRegister ? '注册后将自动生成管理员账号并登录' : '登录坐席控制台，继续处理今天的工作' }}</p>
        </div>

        <div class="switcher">
          <button :class="{ 'is-active': mode === 'login' }" @click="switchMode('login')">登录</button>
          <button :class="{ 'is-active': mode === 'register' }" @click="switchMode('register')">
            注册企业
          </button>
        </div>

        <form class="panel__form" @submit.prevent="submit">
          <div v-if="isRegister" class="field">
            <label class="label" for="enterprise-name">企业名称</label>
            <input
              id="enterprise-name"
              v-model="form.enterpriseName"
              class="input"
              placeholder="例如 星河科技"
              autocomplete="organization"
            />
          </div>

          <div class="field">
            <label class="label" for="login-username">账号</label>
            <input
              id="login-username"
              v-model="form.username"
              class="input"
              placeholder="管理员或客服账号"
              autocomplete="username"
            />
          </div>

          <div class="field">
            <label class="label" for="login-password">密码</label>
            <input
              id="login-password"
              v-model="form.password"
              class="input"
              type="password"
              :placeholder="isRegister ? '至少 8 位字符' : '请输入登录密码'"
              autocomplete="current-password"
            />
          </div>

          <Transition name="fade">
            <p v-if="error" class="form-error">
              <AppIcon name="shield" :size="14" />
              {{ error }}
            </p>
          </Transition>

          <button class="btn btn-primary btn-large" type="submit" :disabled="submitting">
            {{ submitting ? '处理中…' : isRegister ? '创建并进入' : '登录控制台' }}
            <AppIcon v-if="!submitting" name="arrowRight" :size="16" />
          </button>
        </form>

        <p class="panel__hint">
          {{ isRegister ? '已有账号？切换到登录。' : '还没有企业空间？' }}
          <button class="panel__link" @click="switchMode(isRegister ? 'login' : 'register')">
            {{ isRegister ? '去登录' : '免费创建' }}
          </button>
        </p>
      </div>
    </div>
  </div>
</template>

<style scoped>
.login {
  display: grid;
  grid-template-columns: minmax(0, 1.15fr) minmax(0, 0.85fr);
  min-height: 100vh;
  background: #f7f8fd;
}

/* ---------- left stage ---------- */
.login__stage {
  position: relative;
  display: flex;
  flex-direction: column;
  padding: 40px 56px;
  overflow: hidden;
  background: linear-gradient(150deg, #0b1224 0%, #171c3f 48%, #2a1a4d 100%);
  color: #fff;
}

.stage__grid {
  position: absolute;
  inset: 0;
  background-image: linear-gradient(rgba(148, 163, 184, 0.08) 1px, transparent 1px),
    linear-gradient(90deg, rgba(148, 163, 184, 0.08) 1px, transparent 1px);
  background-size: 56px 56px;
  mask-image: radial-gradient(circle at 30% 20%, black, transparent 70%);
}

.stage__orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(80px);
  pointer-events: none;
}

.stage__orb--one {
  top: -100px;
  right: -60px;
  width: 380px;
  height: 380px;
  background: rgba(99, 102, 241, 0.5);
}

.stage__orb--two {
  bottom: -140px;
  left: 10%;
  width: 420px;
  height: 420px;
  background: rgba(236, 72, 153, 0.28);
}

.stage__brand {
  position: relative;
  display: flex;
  align-items: center;
  gap: 11px;
}

.stage__mark {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border-radius: 13px;
  background: linear-gradient(140deg, #6366f1, #a855f7 60%, #ec4899);
  box-shadow: 0 14px 30px -12px rgba(168, 85, 247, 0.8);
}

.stage__brand span:last-child {
  display: flex;
  flex-direction: column;
  line-height: 1.15;
}

.stage__brand strong {
  font-size: 17px;
  font-weight: 750;
  letter-spacing: 0.08em;
}

.stage__brand small {
  margin-top: 2px;
  font-size: 10px;
  letter-spacing: 0.18em;
  color: rgba(255, 255, 255, 0.5);
}

.stage__content {
  position: relative;
  max-width: 520px;
  margin: auto 0;
  padding: 40px 0;
}

.stage__eyebrow {
  font-size: 10.5px;
  font-weight: 700;
  letter-spacing: 0.24em;
  color: rgba(165, 180, 252, 0.85);
}

.stage__content h1 {
  margin-top: 20px;
  font-size: clamp(40px, 4vw, 58px);
  font-weight: 780;
  line-height: 1.12;
  letter-spacing: -0.035em;
}

.stage__content h1 span {
  background: linear-gradient(120deg, #a5b4fc, #e9d5ff 50%, #fbcfe8);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.stage__desc {
  max-width: 420px;
  margin-top: 20px;
  font-size: 14.5px;
  line-height: 1.85;
  color: rgba(226, 232, 240, 0.72);
}

.preview {
  margin-top: 36px;
  padding: 16px 18px 12px;
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.06);
  backdrop-filter: blur(14px);
  box-shadow: 0 30px 60px -40px rgba(0, 0, 0, 0.8);
}

.preview__row {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  margin-bottom: 10px;
}

.preview__row--ai {
  margin-bottom: 12px;
}

.preview__row p {
  padding: 9px 12px;
  border-radius: 4px 12px 12px 12px;
  background: rgba(255, 255, 255, 0.1);
  font-size: 12px;
  line-height: 1.65;
  color: rgba(241, 245, 249, 0.9);
}

.preview__row--ai p {
  background: rgba(129, 140, 248, 0.22);
  border: 1px solid rgba(129, 140, 248, 0.24);
}

.preview__avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  margin-top: 2px;
  flex: none;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.12);
  color: #e2e8f0;
}

.preview__avatar--ai {
  background: linear-gradient(140deg, #6366f1, #a855f7);
  color: #fff;
}

.preview__foot {
  display: flex;
  align-items: center;
  gap: 8px;
  padding-top: 10px;
  border-top: 1px solid rgba(255, 255, 255, 0.09);
  font-size: 10.5px;
  color: rgba(203, 213, 225, 0.55);
}

.stage__metrics {
  display: flex;
  gap: 42px;
  margin-top: 38px;
}

.stage__metrics div {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.stage__metrics strong {
  font-size: 22px;
  font-weight: 750;
  letter-spacing: -0.02em;
}

.stage__metrics span {
  font-size: 11px;
  color: rgba(203, 213, 225, 0.55);
}

.stage__foot {
  position: relative;
  font-size: 10.5px;
  letter-spacing: 0.08em;
  color: rgba(203, 213, 225, 0.4);
}

/* ---------- right panel ---------- */
.login__panel {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 32px;
}

.panel__inner {
  width: min(400px, 100%);
}

.panel__back {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  margin-bottom: 34px;
  color: var(--ink-4);
  font-size: 12.5px;
  font-weight: 600;
  transition: color 0.18s ease;
}

.panel__back svg {
  transform: rotate(180deg);
}

.panel__back:hover {
  color: var(--brand);
}

.panel__head h2 {
  font-size: 27px;
  font-weight: 780;
  letter-spacing: -0.025em;
}

.panel__head p {
  margin-top: 8px;
  font-size: 13px;
  line-height: 1.6;
  color: var(--ink-4);
}

.switcher {
  display: flex;
  gap: 4px;
  margin: 26px 0 22px;
  padding: 4px;
  border-radius: 12px;
  background: #eef0f7;
}

.switcher button {
  flex: 1;
  height: 34px;
  border: 0;
  border-radius: 9px;
  background: transparent;
  color: var(--ink-4);
  font-size: 12.5px;
  font-weight: 600;
  transition: 0.18s ease;
}

.switcher button.is-active {
  background: #fff;
  color: var(--ink);
  box-shadow: 0 4px 12px -6px rgba(17, 24, 39, 0.25);
}

.panel__form {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.btn-large {
  height: 48px;
  margin-top: 6px;
  border-radius: 14px;
  font-size: 14.5px;
}

.panel__hint {
  margin-top: 22px;
  font-size: 12.5px;
  color: var(--ink-4);
  text-align: center;
}

.panel__link {
  padding: 0;
  border: 0;
  background: none;
  color: var(--brand);
  font-size: 12.5px;
  font-weight: 600;
}

.panel__link:hover {
  text-decoration: underline;
}

@media (max-width: 960px) {
  .login {
    grid-template-columns: 1fr;
  }

  .login__stage {
    display: none;
  }

  .login__panel {
    min-height: 100vh;
    background: radial-gradient(900px 420px at 50% -10%, #eef0ff, transparent 70%), #f7f8fd;
  }
}
</style>
