<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { knowledgeApi } from '../api'
import { auth } from '../stores/auth'
import { toast } from '../stores/toast'
import AppIcon from '../components/AppIcon.vue'
import AppModal from '../components/AppModal.vue'
import EmptyState from '../components/EmptyState.vue'

const knowledgeBases = ref([])
const loadingList = ref(true)
const selectedId = ref(null)

const documents = ref([])
const loadingDocs = ref(false)
const uploading = ref(false)
const dragActive = ref(false)
const fileInput = ref(null)

const searchQuery = ref('')
const searchResults = ref([])
const searching = ref(false)
const searched = ref(false)

const kbModal = ref(false)
const kbSaving = ref(false)
const editing = ref(null)
const kbForm = reactive({ name: '', description: '' })

const deleteTarget = ref(null)
const deleting = ref(false)

let pollTimer = null

const selected = computed(() => knowledgeBases.value.find((item) => item.id === selectedId.value))
const isAdmin = computed(() => auth.isAdmin.value)
const hasPendingDocs = computed(() =>
  documents.value.some((doc) => ['QUEUED', 'PROCESSING'].includes(doc.status))
)

const docStatus = {
  QUEUED: { label: '排队中', tone: 'sky' },
  PROCESSING: { label: '向量化中', tone: 'violet' },
  SUCCESS: { label: '已就绪', tone: 'mint' },
  FAILED: { label: '失败', tone: 'rose' }
}

async function loadKnowledgeBases() {
  loadingList.value = true
  try {
    knowledgeBases.value = await knowledgeApi.list()
    if (!selectedId.value && knowledgeBases.value.length) {
      selectedId.value = knowledgeBases.value[0].id
      await loadDocuments()
    }
  } catch (error) {
    toast.error(error.message)
  } finally {
    loadingList.value = false
  }
}

async function loadDocuments() {
  if (!selectedId.value) {
    documents.value = []
    return
  }
  loadingDocs.value = true
  try {
    documents.value = await knowledgeApi.documents(selectedId.value)
    if (hasPendingDocs.value) startPolling(selectedId.value)
  } catch (error) {
    toast.error(error.message)
  } finally {
    loadingDocs.value = false
  }
}

async function selectKb(kb) {
  if (selectedId.value === kb.id) return
  selectedId.value = kb.id
  stopPolling()
  searchResults.value = []
  searched.value = false
  searchQuery.value = ''
  await loadDocuments()
}

function startPolling(id) {
  stopPolling()
  let tries = 0
  pollTimer = window.setInterval(async () => {
    tries += 1
    try {
      const list = await knowledgeApi.documents(id)
      if (selectedId.value !== id) {
        stopPolling()
        return
      }
      documents.value = list
      const pending = list.some((doc) => ['QUEUED', 'PROCESSING'].includes(doc.status))
      if (!pending || tries > 30) stopPolling()
    } catch {
      stopPolling()
    }
  }, 2000)
}

function stopPolling() {
  if (pollTimer) {
    window.clearInterval(pollTimer)
    pollTimer = null
  }
}

function openCreate() {
  editing.value = null
  kbForm.name = ''
  kbForm.description = ''
  kbModal.value = true
}

function openEdit(kb) {
  editing.value = kb
  kbForm.name = kb.name
  kbForm.description = kb.description || ''
  kbModal.value = true
}

async function saveKb() {
  if (!kbForm.name.trim()) return toast.error('请填写知识库名称')
  kbSaving.value = true
  try {
    if (editing.value) {
      const updated = await knowledgeApi.update(editing.value.id, {
        name: kbForm.name.trim(),
        description: kbForm.description.trim()
      })
      const index = knowledgeBases.value.findIndex((item) => item.id === updated.id)
      if (index >= 0) knowledgeBases.value[index] = updated
      toast.success('知识库已更新')
    } else {
      const created = await knowledgeApi.create({
        name: kbForm.name.trim(),
        description: kbForm.description.trim()
      })
      knowledgeBases.value.unshift(created)
      selectedId.value = created.id
      documents.value = []
      await loadDocuments()
      toast.success('知识库已创建，可以上传文档了')
    }
    kbModal.value = false
  } catch (error) {
    toast.error(error.message)
  } finally {
    kbSaving.value = false
  }
}

async function confirmDelete() {
  if (!deleteTarget.value) return
  deleting.value = true
  try {
    await knowledgeApi.remove(deleteTarget.value.id)
    toast.success('知识库已删除')
    const removedId = deleteTarget.value.id
    deleteTarget.value = null
    stopPolling()
    knowledgeBases.value = knowledgeBases.value.filter((item) => item.id !== removedId)
    if (selectedId.value === removedId) {
      selectedId.value = knowledgeBases.value[0]?.id || null
      documents.value = []
      if (selectedId.value) await loadDocuments()
    }
  } catch (error) {
    toast.error(error.message)
  } finally {
    deleting.value = false
  }
}

function pickFile() {
  if (!isAdmin.value) return toast.info('只有管理员可以上传文档')
  fileInput.value?.click()
}

async function onFileChange(event) {
  const file = event.target.files?.[0]
  event.target.value = ''
  if (file) await uploadFile(file)
}

async function onDrop(event) {
  dragActive.value = false
  if (!isAdmin.value) return toast.info('只有管理员可以上传文档')
  const file = event.dataTransfer?.files?.[0]
  if (file) await uploadFile(file)
}

async function uploadFile(file) {
  const name = file.name.toLowerCase()
  if (!/\.(txt|md|pdf)$/.test(name)) {
    return toast.error('仅支持 .txt、.md、.pdf 文件')
  }
  if (!selectedId.value) return toast.error('请先选择知识库')
  uploading.value = true
  try {
    await knowledgeApi.upload(selectedId.value, file)
    toast.success('文档已上传，正在后台解析并向量化')
    await loadDocuments()
  } catch (error) {
    toast.error(error.message)
  } finally {
    uploading.value = false
  }
}

async function search() {
  const query = searchQuery.value.trim()
  if (!query || !selectedId.value) return
  searching.value = true
  searched.value = true
  try {
    searchResults.value = await knowledgeApi.search(selectedId.value, query, 5)
  } catch (error) {
    toast.error(error.message)
    searchResults.value = []
  } finally {
    searching.value = false
  }
}

function formatSize(size) {
  if (!size && size !== 0) return '—'
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / 1024 / 1024).toFixed(1)} MB`
}

onMounted(loadKnowledgeBases)
onBeforeUnmount(stopPolling)
</script>

<template>
  <div class="kb">
    <aside class="card kb-list">
      <div class="kb-list__head">
        <div>
          <h3 class="card-title">知识库</h3>
          <p class="card-sub">共 {{ knowledgeBases.length }} 个</p>
        </div>
        <button v-if="isAdmin" class="icon-btn" title="新建知识库" @click="openCreate">
          <AppIcon name="plus" :size="16" />
        </button>
      </div>

      <div class="kb-list__body scroll">
        <template v-if="loadingList">
          <div v-for="n in 3" :key="n" class="kb-skeleton">
            <div class="skeleton" style="width: 70%; height: 14px" />
            <div class="skeleton" style="width: 90%; height: 11px" />
          </div>
        </template>
        <template v-else-if="knowledgeBases.length">
          <button
            v-for="kb in knowledgeBases"
            :key="kb.id"
            class="kb-item"
            :class="{ 'is-active': kb.id === selectedId }"
            @click="selectKb(kb)"
          >
            <span class="kb-item__icon"><AppIcon name="book" :size="16" /></span>
            <span class="kb-item__meta">
              <strong>{{ kb.name }}</strong>
              <small>{{ kb.description || '暂无描述' }}</small>
            </span>
            <span class="kb-item__id">#{{ kb.id }}</span>
          </button>
        </template>
        <EmptyState
          v-else
          title="还没有知识库"
          description="创建知识库后即可上传文档，AI 会基于文档内容回答问题。"
          icon="book"
        >
          <template v-if="isAdmin" #action>
            <button class="btn btn-primary btn-sm" @click="openCreate">
              <AppIcon name="plus" :size="14" />
              新建知识库
            </button>
          </template>
        </EmptyState>
      </div>
    </aside>

    <div class="kb-main">
      <template v-if="selected">
        <article class="card kb-detail">
          <div class="kb-detail__head">
            <div class="kb-detail__title">
              <h2>{{ selected.name }}</h2>
              <p>{{ selected.description || '暂无描述，可以补充一些使用说明。' }}</p>
            </div>
            <div class="kb-detail__actions">
              <span class="chip chip--violet">ID {{ selected.id }}</span>
              <template v-if="isAdmin">
                <button class="btn btn-ghost btn-sm" @click="openEdit(selected)">编辑</button>
                <button class="btn btn-danger btn-sm" @click="deleteTarget = selected">删除</button>
              </template>
            </div>
          </div>

          <div class="kb-detail__body">
            <div class="section-head">
              <div>
                <h3 class="card-title">文档</h3>
                <p class="card-sub">支持 txt / md / pdf，上传后自动切分并向量化</p>
              </div>
              <span v-if="hasPendingDocs" class="chip chip--sky">
                <i class="chip__dot" />
                后台处理中
              </span>
            </div>

            <div
              class="dropzone"
              :class="{ 'is-drag': dragActive, 'is-busy': uploading }"
              @click="pickFile"
              @dragover.prevent="dragActive = true"
              @dragleave.prevent="dragActive = false"
              @drop.prevent="onDrop"
            >
              <input
                ref="fileInput"
                type="file"
                accept=".txt,.md,.pdf"
                hidden
                @change="onFileChange"
              />
              <span class="dropzone__icon">
                <AppIcon name="upload" :size="20" />
              </span>
              <div>
                <strong>{{ uploading ? '正在上传…' : '拖拽文件到此处，或点击选择' }}</strong>
                <p>单个文件不超过 10MB{{ isAdmin ? '' : ' · 仅管理员可上传' }}</p>
              </div>
            </div>

            <div class="doc-table">
              <div class="doc-table__head">
                <span>文件</span>
                <span>大小</span>
                <span>状态</span>
              </div>
              <div v-if="loadingDocs && !documents.length" class="doc-table__loading">
                <div v-for="n in 2" :key="n" class="skeleton" style="height: 40px; margin: 10px 18px" />
              </div>
              <template v-else-if="documents.length">
                <div v-for="doc in documents" :key="doc.id" class="doc-row">
                  <div class="doc-row__name">
                    <span class="doc-row__icon"><AppIcon name="book" :size="14" /></span>
                    <div>
                      <strong>{{ doc.originalName }}</strong>
                      <p v-if="doc.status === 'FAILED' && doc.errorMessage">{{ doc.errorMessage }}</p>
                      <p v-else>文档 ID {{ doc.id }}</p>
                    </div>
                  </div>
                  <span class="doc-row__size">{{ formatSize(doc.fileSize) }}</span>
                  <span class="chip" :class="`chip--${docStatus[doc.status]?.tone || 'gray'}`">
                    <i class="chip__dot" />
                    {{ docStatus[doc.status]?.label || doc.status }}
                  </span>
                </div>
              </template>
              <EmptyState
                v-else
                title="暂无文档"
                description="上传一份售后规则或产品手册，AI 就能基于它回答客户问题。"
                icon="upload"
              />
            </div>
          </div>
        </article>

        <article class="card kb-search">
          <div class="card-head">
            <div>
              <h3 class="card-title">检索测试</h3>
              <p class="card-sub">输入问题，查看会被引用的知识片段与相似度</p>
            </div>
          </div>
          <div class="card-body">
            <form class="search-bar" @submit.prevent="search">
              <span class="search-bar__icon"><AppIcon name="search" :size="16" /></span>
              <input
                v-model="searchQuery"
                class="search-bar__input"
                placeholder="例如：退款需要什么流程？"
                maxlength="200"
              />
              <button class="btn btn-primary btn-sm" type="submit" :disabled="searching || !searchQuery.trim()">
                {{ searching ? '检索中…' : '检索' }}
              </button>
            </form>

            <div v-if="searching" class="search-loading">
              <div v-for="n in 2" :key="n" class="skeleton" style="height: 54px; margin-bottom: 10px" />
            </div>
            <div v-else-if="searchResults.length" class="results">
              <div v-for="item in searchResults" :key="item.id" class="result">
                <div class="result__head">
                  <span class="result__score">相似度 {{ item.score ? item.score.toFixed(3) : '—' }}</span>
                  <span class="result__doc">文档 {{ item.documentId }} · 片段 {{ item.id }}</span>
                </div>
                <p class="result__content">{{ item.content }}</p>
              </div>
            </div>
            <EmptyState
              v-else-if="searched"
              title="没有匹配到内容"
              description="换一种问法，或确认相关文档已完成向量化。"
              icon="search"
            />
            <p v-else class="search-hint">
              检索结果来自向量相似度计算，与访客侧 AI 回答使用的知识一致。
            </p>
          </div>
        </article>
      </template>

      <EmptyState
        v-else
        title="选择一个知识库"
        description="从左侧选择知识库，查看文档、上传资料并测试检索效果。"
        icon="book"
      />
    </div>

    <AppModal
      v-model="kbModal"
      :title="editing ? '编辑知识库' : '新建知识库'"
      :subtitle="editing ? '修改名称与说明不会影响已入库的文档' : '创建后可以继续上传文档'"
      width="480px"
    >
      <div class="kb-form">
        <div class="field">
          <label class="label" for="kb-name">名称</label>
          <input id="kb-name" v-model="kbForm.name" class="input" maxlength="100" placeholder="例如 售后知识库" />
        </div>
        <div class="field">
          <label class="label" for="kb-desc">描述</label>
          <textarea
            id="kb-desc"
            v-model="kbForm.description"
            class="textarea"
            maxlength="500"
            placeholder="简单说明这个知识库收录的内容"
          />
        </div>
      </div>
      <template #footer>
        <button class="btn btn-ghost" @click="kbModal = false">取消</button>
        <button class="btn btn-primary" :disabled="kbSaving" @click="saveKb">
          {{ kbSaving ? '保存中…' : '保存' }}
        </button>
      </template>
    </AppModal>

    <AppModal
      :model-value="Boolean(deleteTarget)"
      title="删除知识库"
      subtitle="删除后其中的文档与向量数据将无法恢复"
      width="420px"
      @update:model-value="deleteTarget = null"
    >
      <p class="confirm-text">
        确认删除知识库「<strong>{{ deleteTarget?.name }}</strong>」吗？
      </p>
      <template #footer>
        <button class="btn btn-ghost" @click="deleteTarget = null">取消</button>
        <button class="btn btn-danger" :disabled="deleting" @click="confirmDelete">
          {{ deleting ? '删除中…' : '确认删除' }}
        </button>
      </template>
    </AppModal>
  </div>
</template>

<style scoped>
.kb {
  display: grid;
  grid-template-columns: 292px minmax(0, 1fr);
  gap: 20px;
  align-items: start;
}

/* ---------- list ---------- */
.kb-list {
  display: flex;
  flex-direction: column;
  max-height: calc(100vh - 150px);
  overflow: hidden;
}

.kb-list__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  padding: 20px 20px 14px;
  border-bottom: 1px solid var(--line);
}

.kb-list__body {
  padding: 10px;
  overflow-y: auto;
}

.kb-skeleton {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 14px;
}

.kb-item {
  display: flex;
  align-items: center;
  gap: 11px;
  width: 100%;
  padding: 12px;
  border: 1px solid transparent;
  border-radius: 13px;
  background: transparent;
  text-align: left;
  transition: 0.18s ease;
}

.kb-item:hover {
  background: #f8f9fe;
}

.kb-item.is-active {
  border-color: #dfe3ff;
  background: linear-gradient(120deg, #f2f4ff, #faf5ff);
  box-shadow: 0 10px 22px -20px rgba(79, 70, 229, 0.7);
}

.kb-item__icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  flex: none;
  border-radius: 10px;
  background: #eef0ff;
  color: var(--brand);
}

.kb-item.is-active .kb-item__icon {
  background: linear-gradient(140deg, #4f46e5, #7c3aed);
  color: #fff;
}

.kb-item__meta {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.kb-item__meta strong {
  overflow: hidden;
  font-size: 13px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.kb-item__meta small {
  overflow: hidden;
  color: var(--ink-4);
  font-size: 11px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.kb-item__id {
  margin-left: auto;
  flex: none;
  color: #b3bacd;
  font-size: 10.5px;
  font-weight: 600;
}

/* ---------- main ---------- */
.kb-main {
  display: flex;
  flex-direction: column;
  gap: 20px;
  min-width: 0;
}

.kb-detail__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20px;
  padding: 22px 24px;
  background: linear-gradient(120deg, #f7f8ff 0%, #fbf8ff 60%, #fff7fb 100%);
  border-bottom: 1px solid var(--line);
  border-radius: var(--radius-lg) var(--radius-lg) 0 0;
}

.kb-detail__title h2 {
  font-size: 20px;
  font-weight: 750;
  letter-spacing: -0.02em;
}

.kb-detail__title p {
  max-width: 540px;
  margin-top: 5px;
  font-size: 12.5px;
  line-height: 1.6;
  color: var(--ink-4);
}

.kb-detail__actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: none;
}

.kb-detail__body {
  padding: 20px 24px 24px;
}

.section-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 14px;
}

.dropzone {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 16px 18px;
  border: 1.5px dashed #d8deee;
  border-radius: 15px;
  background: #fbfcff;
  cursor: pointer;
  transition: 0.2s ease;
}

.dropzone:hover {
  border-color: #b9c0f2;
  background: #f7f8ff;
}

.dropzone.is-drag {
  border-color: var(--brand);
  background: #f1f3ff;
  box-shadow: 0 0 0 4px rgba(99, 102, 241, 0.1);
}

.dropzone.is-busy {
  pointer-events: none;
  opacity: 0.7;
}

.dropzone__icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 42px;
  height: 42px;
  flex: none;
  border-radius: 13px;
  background: linear-gradient(145deg, #eef0ff, #f6ecff);
  color: var(--brand);
}

.dropzone strong {
  display: block;
  font-size: 13px;
  font-weight: 600;
}

.dropzone p {
  margin-top: 3px;
  font-size: 11.5px;
  color: var(--ink-4);
}

/* ---------- docs ---------- */
.doc-table {
  margin-top: 16px;
  border: 1px solid var(--line);
  border-radius: 15px;
  overflow: hidden;
}

.doc-table__head {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 100px 110px;
  padding: 10px 18px;
  background: #fafbfe;
  border-bottom: 1px solid var(--line);
  color: var(--ink-4);
  font-size: 10.5px;
  font-weight: 700;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.doc-table__head span:last-child {
  text-align: right;
}

.doc-table__loading {
  padding: 6px 0;
}

.doc-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 100px 110px;
  align-items: center;
  padding: 12px 18px;
  border-bottom: 1px solid #f2f4fa;
  transition: background 0.15s ease;
}

.doc-row:last-child {
  border-bottom: 0;
}

.doc-row:hover {
  background: #fafbff;
}

.doc-row__name {
  display: flex;
  align-items: center;
  gap: 11px;
  min-width: 0;
}

.doc-row__icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  flex: none;
  border-radius: 9px;
  background: #f3f5fc;
  color: var(--ink-3);
}

.doc-row__name strong {
  display: block;
  overflow: hidden;
  font-size: 12.5px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.doc-row__name p {
  overflow: hidden;
  margin-top: 2px;
  color: var(--ink-4);
  font-size: 10.5px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.doc-row__size {
  font-size: 12px;
  color: var(--ink-3);
}

.doc-row .chip {
  justify-self: end;
}

/* ---------- search ---------- */
.search-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 5px 6px 5px 14px;
  border: 1px solid var(--line-strong);
  border-radius: 13px;
  background: #fbfcff;
  transition: 0.18s ease;
}

.search-bar:focus-within {
  border-color: #b9c0f2;
  background: #fff;
  box-shadow: 0 0 0 4px rgba(99, 102, 241, 0.1);
}

.search-bar__icon {
  display: flex;
  color: var(--ink-4);
}

.search-bar__input {
  flex: 1;
  min-width: 0;
  padding: 8px 0;
  border: 0;
  background: transparent;
  font-size: 13px;
  outline: none;
}

.search-bar .btn {
  height: 34px;
  flex: none;
}

.search-loading {
  margin-top: 16px;
}

.results {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 16px;
}

.result {
  padding: 13px 15px;
  border: 1px solid var(--line);
  border-radius: 13px;
  background: #fbfcff;
  transition: 0.18s ease;
}

.result:hover {
  border-color: #dfe3ff;
  background: #fff;
  box-shadow: var(--shadow-sm);
}

.result__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 7px;
}

.result__score {
  height: 20px;
  padding: 0 8px;
  border-radius: 6px;
  background: var(--brand-soft);
  color: var(--brand-deep);
  font-size: 10.5px;
  font-weight: 700;
  line-height: 20px;
}

.result__doc {
  color: var(--ink-4);
  font-size: 10.5px;
}

.result__content {
  color: var(--ink-3);
  font-size: 12.5px;
  line-height: 1.7;
  white-space: pre-wrap;
}

.search-hint {
  margin-top: 14px;
  font-size: 11.5px;
  color: var(--ink-4);
}

/* ---------- modal ---------- */
.kb-form {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 6px 0 4px;
}

.confirm-text {
  padding: 8px 0 10px;
  font-size: 13px;
  line-height: 1.7;
  color: var(--ink-3);
}

.confirm-text strong {
  color: var(--ink);
}

@media (max-width: 1080px) {
  .kb {
    grid-template-columns: 1fr;
  }

  .kb-list {
    max-height: 260px;
  }

  .kb-list__body {
    display: flex;
    gap: 8px;
    overflow-x: auto;
    overflow-y: hidden;
  }

  .kb-item {
    min-width: 220px;
  }
}

@media (max-width: 620px) {
  .kb-detail__head {
    flex-direction: column;
  }

  .doc-table__head,
  .doc-row {
    grid-template-columns: minmax(0, 1fr) auto;
  }

  .doc-row__size,
  .doc-table__head span:nth-child(2) {
    display: none;
  }
}
</style>
