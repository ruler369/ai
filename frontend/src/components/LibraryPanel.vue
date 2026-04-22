<script setup>
import { computed, nextTick, onBeforeUnmount, reactive, ref, watch } from 'vue'
import DOMPurify from 'dompurify'
import { marked } from 'marked'
import PdfPreviewPanel from './PdfPreviewPanel.vue'
import { buildQuickSelectionActions, shouldTriggerAiComment } from '../utils/commentAssistant'
import { splitCommentContent } from '../utils/commentContent'
import { buildCollaborationSocketUrl, parseCollaborationMessage } from '../utils/collaborationSocket'
import { findCitationTarget, splitPreviewParagraphs } from '../utils/citationLocator'
import { parseFormulaDataUrl } from '../utils/formulaImage'
import { resolveCitationPage } from '../utils/pdfPreview'
import { formatCitationMeta, normalizeLibrarySearchResults } from '../utils/researchArtifacts'
import { buildSelectionLocator, normalizeSelectedText } from '../utils/researchSelection'

marked.setOptions({ breaks: true, gfm: true, async: false })

const props = defineProps({
  projects: {
    type: Array,
    default: () => [],
  },
  token: String,
  currentUser: {
    type: Object,
    default: null,
  },
  selectedProjectId: Number,
  selectedPaperId: Number,
  previewKind: String,
  previewText: String,
  previewUrl: String,
  loadingPreview: Boolean,
  comments: {
    type: Array,
    default: () => [],
  },
  assistantResult: {
    type: Object,
    default: null,
  },
  assistantLoading: Boolean,
  librarySearch: {
    type: Object,
    default: () => ({ query: '', results: [] }),
  },
  librarySearchLoading: Boolean,
  toolrailOpen: Boolean,
})

const emit = defineEmits([
  'create-project',
  'select-project',
  'invite-member',
  'search-papers',
  'search-library',
  'select-paper',
  'upload-paper',
  'update-paper',
  'delete-paper',
  'create-comment',
  'run-assistant-tool',
  'close-toolrail',
])

const projectForm = reactive({ name: '', description: '' })
const inviteForm = reactive({ username: '', role: 'editor' })
const uploadForm = reactive({ title: '', category: '', authorsText: '', file: null, keyword: '' })
const uploadFormOpen = ref(false)
const commentForm = reactive({ content: '' })
const assistantForm = reactive({ selectedText: '', question: '' })
const latexForm = reactive({ file: null, formulaHint: '' })
const librarySearchForm = reactive({ query: '' })
const collaboration = reactive({
  status: 'offline',
  activeUsers: 0,
  latestHighlight: null,
  events: [],
})
const quickSelection = reactive({
  text: '',
  locator: '',
  visible: false,
  top: 0,
  left: 0,
})
const renameEditor = reactive({
  paperId: null,
  title: '',
  loading: false,
})

const selectedProject = computed(() => props.projects.find((project) => project.id === props.selectedProjectId) ?? null)
const selectedPaper = computed(() => selectedProject.value?.papers?.find((paper) => paper.id === props.selectedPaperId) ?? null)
const searchResults = computed(() => normalizeLibrarySearchResults(props.librarySearch))
const previewParagraphs = computed(() => splitPreviewParagraphs(props.previewText))
const enrichedComments = computed(() => props.comments.map((comment) => ({
  ...comment,
  parsed: splitCommentContent(comment.content),
})))
const quickSelectionActions = computed(() => buildQuickSelectionActions(quickSelection.text))
const aiMentionActive = computed(() => shouldTriggerAiComment(commentForm.content))
const previewTextRef = ref(null)
const previewParagraphRefs = ref([])
const activeCitationLocator = ref('')
const activePdfCitation = reactive({
  page: null,
  locator: '',
  quote: '',
})
const pendingCitationTarget = ref(null)

let collaborationSocket = null

function renderMarkdown(content) {
  return DOMPurify.sanitize(marked.parse(content || ''))
}

function setPreviewParagraphRef(element, index) {
  if (element) {
    previewParagraphRefs.value[index] = element
  }
}

function formatCommentTimestamp(createdAt) {
  const date = new Date(createdAt)
  return Number.isNaN(date.getTime()) ? '' : date.toLocaleString()
}

function resetActivePdfCitation() {
  activePdfCitation.page = null
  activePdfCitation.locator = ''
  activePdfCitation.quote = ''
}

function submitProject() {
  if (!projectForm.name.trim()) return
  emit('create-project', {
    name: projectForm.name.trim(),
    description: projectForm.description.trim(),
  })
  projectForm.name = ''
  projectForm.description = ''
}

function submitInvite() {
  if (!selectedProject.value || !inviteForm.username.trim()) return
  const normalizedUsername = inviteForm.username.trim().replace(/^[@＠]+/, '')
  if (!normalizedUsername) return
  emit('invite-member', {
    projectId: selectedProject.value.id,
    payload: {
      username: normalizedUsername,
      role: inviteForm.role,
    },
  })
}

function submitUpload() {
  if (!selectedProject.value || !uploadForm.file) return
  emit('upload-paper', {
    projectId: selectedProject.value.id,
    payload: {
      title: uploadForm.title.trim(),
      category: uploadForm.category.trim(),
      authorsText: uploadForm.authorsText.trim(),
      file: uploadForm.file,
    },
  })
  uploadForm.title = ''
  uploadForm.category = ''
  uploadForm.authorsText = ''
  uploadForm.file = null
}

function triggerSearch() {
  if (!selectedProject.value) return
  emit('search-papers', { projectId: selectedProject.value.id, keyword: uploadForm.keyword.trim() })
}

function submitComment() {
  if (!selectedProject.value || !selectedPaper.value || !commentForm.content.trim()) return
  emit('create-comment', {
    projectId: selectedProject.value.id,
    paperId: selectedPaper.value.id,
    payload: { content: commentForm.content.trim() },
  })
  commentForm.content = ''
}

function toggleAiCommentPrefix() {
  const content = commentForm.content.trimStart()
  commentForm.content = shouldTriggerAiComment(content)
    ? content.replace(/(^|\s)@AI\b/i, ' ').replace(/\s{2,}/g, ' ').trimStart()
    : `@AI ${content}`.trim()
}

function triggerAssistant(tool) {
  if (!selectedProject.value || !selectedPaper.value) return
  emit('run-assistant-tool', {
    projectId: selectedProject.value.id,
    paperId: selectedPaper.value.id,
    tool,
    payload: {
      selectedText: assistantForm.selectedText.trim(),
      question: assistantForm.question.trim(),
    },
  })
}

function readFileAsDataUrl(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => resolve(String(reader.result || ''))
    reader.onerror = () => reject(reader.error || new Error('Failed to read formula image'))
    reader.readAsDataURL(file)
  })
}

async function triggerLatexAssistant() {
  if (!selectedProject.value || !selectedPaper.value || !latexForm.file) {
    return
  }

  try {
    const dataUrl = await readFileAsDataUrl(latexForm.file)
    const { mimeType, base64Payload } = parseFormulaDataUrl(dataUrl, latexForm.file.type || 'image/png')

    assistantForm.selectedText = latexForm.formulaHint.trim()
    emit('run-assistant-tool', {
      projectId: selectedProject.value.id,
      paperId: selectedPaper.value.id,
      tool: 'latex',
      payload: {
        selectedText: latexForm.formulaHint.trim(),
        formulaImageBase64: base64Payload,
        formulaMimeType: mimeType,
      },
    })
    latexForm.file = null
  } catch (error) {
    console.error('Failed to read formula image.', error)
  }
}

function submitLibrarySearch() {
  const query = librarySearchForm.query.trim()
  if (!query) return
  emit('search-library', query)
}

function openSearchResult(result) {
  emit('select-paper', { projectId: result.projectId, paperId: result.paperId })
}

function beginRenamePaper(paper) {
  renameEditor.paperId = paper.id
  renameEditor.title = paper.title || ''
}

function cancelRenamePaper() {
  renameEditor.paperId = null
  renameEditor.title = ''
  renameEditor.loading = false
}

function submitRenamePaper(paper) {
  if (!selectedProject.value || renameEditor.loading || !paper?.id) return
  const newTitle = renameEditor.title.trim()
  if (!newTitle || newTitle === paper.title) {
    cancelRenamePaper()
    return
  }
  renameEditor.loading = true
  emit('update-paper', {
    projectId: selectedProject.value.id,
    paperId: paper.id,
    payload: {
      title: newTitle,
      category: paper.category,
      authorsText: paper.authorsText,
    },
  })
  cancelRenamePaper()
}

function deleteSelectedPaper(paper) {
  if (!selectedProject.value) return
  const confirmed = window.confirm(`确认删除文献“${paper.title}”？该操作不可撤销。`)
  if (!confirmed) return
  emit('delete-paper', {
    projectId: selectedProject.value.id,
    paperId: paper.id,
  })
}

function closeToolrail() {
  emit('close-toolrail')
}

function resetCollaborationState() {
  collaboration.status = 'offline'
  collaboration.activeUsers = 0
  collaboration.latestHighlight = null
  collaboration.events = []
}

function closeCollaborationSocket() {
  if (collaborationSocket) {
    collaborationSocket.onopen = null
    collaborationSocket.onmessage = null
    collaborationSocket.onerror = null
    collaborationSocket.onclose = null
    collaborationSocket.close()
    collaborationSocket = null
  }
  resetCollaborationState()
}

function pushCollaborationEvent(event) {
  collaboration.events = [event, ...collaboration.events].slice(0, 6)
}

function broadcastHighlight(locator, selectedText) {
  if (!collaborationSocket || collaborationSocket.readyState !== WebSocket.OPEN) {
    return
  }

  collaborationSocket.send(JSON.stringify({
    type: 'highlight',
    locator,
    selectedText,
  }))
}

function connectCollaborationSocket() {
  closeCollaborationSocket()

  if (!props.token || !selectedProject.value || !selectedPaper.value) {
    return
  }

  collaboration.status = 'connecting'
  const url = buildCollaborationSocketUrl({
    token: props.token,
    projectId: selectedProject.value.id,
    paperId: selectedPaper.value.id,
  })

  collaborationSocket = new WebSocket(url)

  collaborationSocket.onopen = () => {
    collaboration.status = 'online'
  }

  collaborationSocket.onmessage = (event) => {
    const payload = parseCollaborationMessage(event)
    collaboration.activeUsers = payload.activeUsers ?? collaboration.activeUsers

    if (payload.type === 'highlight') {
      collaboration.latestHighlight = payload
      pushCollaborationEvent(payload)
      
      if (props.previewKind === 'markdown') {
        activeCitationLocator.value = payload.locator
        const targetIndex = previewParagraphs.value.findIndex((_, index) => `paragraph ${index + 1}` === payload.locator)
        if (targetIndex >= 0) {
          nextTick().then(() => {
            previewParagraphRefs.value[targetIndex]?.scrollIntoView({ behavior: 'smooth', block: 'center' })
          })
        }
      } else if (props.previewKind === 'pdf') {
        const pageMatch = payload.locator?.match(/p\.(\d+)/i)
        if (pageMatch) {
          activePdfCitation.page = parseInt(pageMatch[1], 10)
          activePdfCitation.locator = payload.locator
          activePdfCitation.quote = payload.selectedText
        }
      }
      return
    }

    if (payload.type === 'presence') {
      pushCollaborationEvent(payload)
    }
  }

  collaborationSocket.onerror = () => {
    collaboration.status = 'error'
  }

  collaborationSocket.onclose = () => {
    collaboration.status = 'offline'
  }
}

function handlePreviewMouseup() {
  if (props.previewKind !== 'markdown') {
    return
  }

  const selection = window.getSelection()
  const selectedText = normalizeSelectedText(selection?.toString() || '')
  if (!selectedText || !previewTextRef.value || !previewTextRef.value.contains(selection?.anchorNode)) {
    quickSelection.visible = false
    return
  }

  const range = selection.rangeCount ? selection.getRangeAt(0) : null
  const rect = range?.getBoundingClientRect()
  const hostRect = previewTextRef.value.getBoundingClientRect()
  quickSelection.text = selectedText
  quickSelection.locator = buildSelectionLocator(props.previewText, selectedText)
  quickSelection.top = rect ? rect.bottom - hostRect.top + 12 : 16
  quickSelection.left = rect ? Math.max(16, rect.left - hostRect.left) : 16
  quickSelection.visible = true

  broadcastHighlight(quickSelection.locator, selectedText)
}

function runQuickSelectionAction(tool) {
  if (!selectedProject.value || !selectedPaper.value || !quickSelection.text) {
    return
  }

  assistantForm.selectedText = quickSelection.text
  assistantForm.question = ''
  emit('run-assistant-tool', {
    projectId: selectedProject.value.id,
    paperId: selectedPaper.value.id,
    tool,
    payload: {
      selectedText: quickSelection.text,
      question: '',
    },
  })
  quickSelection.visible = false
}

function handlePdfSelectionHighlight(payload) {
  if (!payload?.selectedText) {
    return
  }

  assistantForm.selectedText = payload.selectedText
  broadcastHighlight(payload.locator, payload.selectedText)
}

function handlePdfSelectionAction(payload) {
  if (!selectedProject.value || !selectedPaper.value || !payload?.selectedText) {
    return
  }

  assistantForm.selectedText = payload.selectedText
  assistantForm.question = ''
  broadcastHighlight(payload.locator, payload.selectedText)
  emit('run-assistant-tool', {
    projectId: selectedProject.value.id,
    paperId: selectedPaper.value.id,
    tool: payload.tool,
    payload: {
      selectedText: payload.selectedText,
      question: '',
    },
  })
}

async function jumpToCitation(citation) {
  if (props.previewKind === 'pdf') {
    const page = resolveCitationPage(citation)
    if (!page) {
      return
    }
    activePdfCitation.page = page
    activePdfCitation.locator = citation.locator || `p.${page}`
    activePdfCitation.quote = citation.quote || ''
    assistantForm.selectedText = citation.quote || ''
    return
  }

  if (props.previewKind !== 'markdown') {
    return
  }

  const target = findCitationTarget(props.previewText, citation)
  if (!target) {
    return
  }

  activeCitationLocator.value = target.locator
  assistantForm.selectedText = target.paragraphText
  quickSelection.visible = false

  await nextTick()
  previewParagraphRefs.value[target.paragraphIndex]?.scrollIntoView({
    behavior: 'smooth',
    block: 'center',
  })
}

function openCitationTarget(projectId, paperId, citation) {
  if (!citation) {
    return
  }

  if (selectedProject.value?.id === projectId && selectedPaper.value?.id === paperId) {
    void jumpToCitation(citation)
    return
  }

  pendingCitationTarget.value = { projectId, paperId, citation }
  emit('select-paper', { projectId, paperId })
}

watch(
  () => [props.token, selectedProject.value?.id, selectedPaper.value?.id],
  () => {
    connectCollaborationSocket()
  },
  { immediate: true }
)

watch(
  () => [props.selectedProjectId, props.selectedPaperId, props.previewKind, props.previewText],
  async () => {
    previewParagraphRefs.value = []
    activeCitationLocator.value = ''
    if (props.previewKind !== 'pdf') {
      resetActivePdfCitation()
    }

    const pending = pendingCitationTarget.value
    if (!pending) {
      return
    }

    if (pending.projectId === props.selectedProjectId && pending.paperId === props.selectedPaperId) {
      if (props.previewKind === 'markdown' && !props.previewText) {
        return
      }
      if (props.previewKind === 'pdf' && !props.previewUrl) {
        return
      }
      pendingCitationTarget.value = null
      await jumpToCitation(pending.citation)
    }
  }
)

onBeforeUnmount(() => {
  closeCollaborationSocket()
})
</script>

<template>
  <div class="research-library-layout" style="display: flex; gap: 1.5rem; width: 100%; height: 100%; align-items: stretch; min-height: 0;">
    <aside class="nui-card research-library-projects" style="width: 16rem; flex-shrink: 0; display: flex; flex-direction: column; overflow: hidden;">
      <div style="padding: 1.5rem; border-bottom: 1px solid var(--nui-border); flex-shrink: 0;">
        <h2 class="text-h2" style="margin-bottom: 1rem;">工作空间</h2>

        <form class="nui-form-group" @submit.prevent="submitProject">
          <input v-model="projectForm.name" type="text" class="nui-input" placeholder="新项目名称" required>
          <div style="display: flex; gap: 0.5rem; margin-top: 0.25rem;">
            <input v-model="projectForm.description" type="text" class="nui-input" placeholder="简短描述" style="flex: 1;">
            <button class="nui-btn nui-btn-solid" type="submit">添加</button>
          </div>
        </form>
      </div>

      <div style="flex: 1; overflow-y: auto; padding: 1rem;">
        <div style="margin-bottom: 0.5rem; padding: 0 0.5rem;">
          <span class="text-xs">项目组</span>
        </div>
        <div style="display: flex; flex-direction: column; gap: 0.25rem;">
          <button
            v-for="project in projects"
            :key="project.id"
            :style="{
              padding: '0.75rem 1rem',
              borderRadius: 'var(--nui-radius-md)',
              textAlign: 'left',
              transition: 'all 0.2s',
              backgroundColor: project.id === selectedProjectId ? 'var(--nui-bg-subtle)' : 'transparent',
              border: '1px solid',
              borderColor: project.id === selectedProjectId ? 'var(--nui-border)' : 'transparent',
            }"
            @click="emit('select-project', project.id)"
          >
            <strong class="text-base" style="display: block; color: var(--nui-text-base);">{{ project.name }}</strong>
            <span class="text-muted" style="font-size: 0.75rem;">
              {{ project.papers?.length || 0 }} 篇论文 / {{ project.members?.length || 0 }} 位成员
            </span>
          </button>
        </div>
      </div>
    </aside>

      <main v-if="selectedProject" class="research-library-stage" style="flex: 1; display: flex; gap: 1.5rem; min-width: 0;">
        <section class="research-library-context" style="width: 22rem; display: flex; flex-direction: column; gap: 1rem; flex-shrink: 0; overflow-y: auto;">
        <div class="nui-card" style="padding: 1rem; flex-shrink: 0;">
          <h3 class="text-h3" style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 1rem;">
            <span>{{ selectedProject.name }}</span>
            <span class="nui-badge">{{ selectedProject.members?.length || 0 }} 位成员</span>
          </h3>
          <form style="display: flex; gap: 0.5rem; align-items: stretch;" @submit.prevent="submitInvite">
            <input v-model="inviteForm.username" type="text" class="nui-input" placeholder="@用户名" required>
            <button class="nui-btn nui-btn-white" type="submit">邀请</button>
          </form>
        </div>

        <div class="nui-card" style="padding: 1rem; display: flex; flex-direction: column; gap: 0.5rem; flex-shrink: 0;">
          <div style="display: flex; align-items: center; justify-content: space-between;">
            <h3 class="text-h3">实时协作</h3>
            <span class="nui-badge">{{ collaboration.activeUsers }} 在线</span>
          </div>
          <div class="text-xs" style="color: var(--nui-text-muted);">状态：{{ collaboration.status === 'offline' ? '离线' : collaboration.status === 'connecting' ? '连接中' : collaboration.status === 'online' ? '在线' : '异常' }}</div>
          <div v-if="collaboration.latestHighlight" style="padding: 0.5rem; border-radius: var(--nui-radius-md); background: var(--nui-bg-subtle); border: 1px solid var(--nui-border);">
            <strong class="text-xs" style="display: block; color: var(--nui-primary-text); margin-bottom: 0.3rem;">
              {{ collaboration.latestHighlight.displayName }} 高亮了 {{ collaboration.latestHighlight.locator }}
            </strong>
            <div class="text-sm" style="line-height: 1.5;">{{ collaboration.latestHighlight.selectedText }}</div>
          </div>
          <div v-if="collaboration.events.length" style="display: flex; flex-direction: column; gap: 0.35rem;">
            <div v-for="(event, index) in collaboration.events" :key="`${event.type}-${event.timestamp}-${index}`" class="text-xs" style="padding: 0.55rem 0.7rem; border-radius: var(--nui-radius-md); background: var(--nui-bg-subtle); color: var(--nui-text-muted);">
              <template v-if="event.type === 'presence'">
                {{ event.displayName }} {{ event.action === 'join' ? '加入了' : '离开了' }} 此论文视图。
              </template>
              <template v-else>
                {{ event.displayName }} 更新了 {{ event.locator }}。
              </template>
            </div>
          </div>
          <div class="text-xs" style="color: var(--nui-text-light);">
            在 Markdown 预览中，选择文本会向查看同一论文的队友广播共享高亮。
          </div>
        </div>

        <div class="nui-card" style="flex-shrink: 0; display: flex; flex-direction: column; overflow: hidden;">
          <div style="padding: 1rem; border-bottom: 1px solid var(--nui-border); display: flex; flex-direction: column; gap: 0.5rem; background: var(--nui-bg-subtle);">
            <div style="display: flex; align-items: center; justify-content: space-between; cursor: pointer; user-select: none;" @click="uploadFormOpen = !uploadFormOpen">
              <h3 class="text-h3" style="margin-bottom: 0;">文献</h3>
              <button class="nui-btn nui-btn-ghost" style="padding: 0.25rem; margin: -0.25rem;" type="button">
                <svg v-if="!uploadFormOpen" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><line x1="12" y1="5" x2="12" y2="19"></line><line x1="5" y1="12" x2="19" y2="12"></line></svg>
                <svg v-else width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><line x1="5" y1="12" x2="19" y2="12"></line></svg>
              </button>
            </div>

            <form v-show="uploadFormOpen" style="display: flex; flex-direction: column; gap: 0.5rem; margin-top: 0.25rem;" @submit.prevent="submitUpload">
              <input v-model="uploadForm.title" type="text" class="nui-input border-dashed" placeholder="论文标题">
              <div style="display: flex; gap: 0.5rem;">
                <input v-model="uploadForm.category" type="text" class="nui-input" placeholder="类别">
                <input v-model="uploadForm.authorsText" type="text" class="nui-input" placeholder="作者">
              </div>
              <div style="display: flex; gap: 0.5rem;">
                <label class="nui-btn nui-btn-white" style="flex: 1; cursor: pointer; justify-content: center; font-size: 0.75rem;">
                  <span>{{ uploadForm.file?.name || '选择文件 (.pdf, .md)' }}</span>
                  <input
                    type="file"
                    style="display:none;"
                    accept=".md,.markdown,.pdf,text/markdown,application/pdf"
                    @change="uploadForm.file = $event.target.files?.[0] ?? null"
                  >
                </label>
                <button class="nui-btn nui-btn-solid" type="submit">上传</button>
              </div>
            </form>
          </div>

          <div style="padding: 0.75rem; border-bottom: 1px solid var(--nui-border);">
            <div style="position: relative;">
              <input v-model="uploadForm.keyword" type="text" class="nui-input" placeholder="在当前项目中搜索" style="padding-right: 4rem;">
              <button class="nui-btn nui-btn-ghost" style="position: absolute; right: 0.25rem; top: 0.25rem; bottom: 0.25rem; padding: 0 0.5rem;" @click="triggerSearch">搜索</button>
            </div>
          </div>

          <div style="display: flex; flex-direction: column; padding: 0.5rem;">
            <article
              v-for="paper in selectedProject.papers"
              :key="paper.id"
              :style="{
                padding: '1rem',
                borderRadius: 'var(--nui-radius-md)',
                marginBottom: '0.5rem',
                cursor: 'pointer',
                transition: 'all 0.2s',
                backgroundColor: paper.id === selectedPaperId ? 'var(--nui-primary-light)' : 'var(--nui-panel)',
                border: '1px solid',
                borderColor: paper.id === selectedPaperId ? 'var(--nui-primary)' : 'var(--nui-border)',
              }"
              @click="emit('select-paper', { projectId: selectedProject.id, paperId: paper.id })"
            >
              <strong class="text-base" style="display: block; margin-bottom: 0.25rem; line-height: 1.4; color: var(--nui-text-base);">
                {{ paper.title }}
              </strong>
              <span class="text-xs" style="color: var(--nui-text-muted);">{{ paper.category || '未分类' }}</span>
              <div v-if="paper.id === selectedPaperId" style="display: flex; gap: 0.5rem; margin-top: 0.75rem;">
                <button class="nui-btn nui-btn-white" style="font-size: 0.75rem; padding: 0.25rem 0.5rem;" @click.stop="beginRenamePaper(paper)">
                  重命名
                </button>
                <button class="nui-btn nui-btn-danger" style="font-size: 0.75rem; padding: 0.25rem 0.5rem;" @click.stop="deleteSelectedPaper(paper)">
                  删除
                </button>
              </div>
            </article>
          </div>
        </div>
      </section>

      <section v-if="selectedPaper" style="flex: 1; display: flex; gap: 1.5rem; min-width: 0;">
        <div class="nui-card" style="flex: 1; display: flex; flex-direction: column; overflow: hidden; min-width: 0;">
          <header style="padding: 1rem 1.5rem; border-bottom: 1px solid var(--nui-border); display: flex; justify-content: space-between; align-items: center; background: var(--nui-panel);">
            <div style="font-weight: 600; font-size: 1rem; color: var(--nui-text-base); white-space: nowrap; overflow: hidden; text-overflow: ellipsis;">
              {{ selectedPaper.title }}
            </div>
            <div class="nui-badge">{{ previewKind === 'empty' ? '预览' : previewKind?.toUpperCase() }}</div>
          </header>
          <div style="flex: 1; overflow: auto; background: var(--nui-bg-subtle); padding: 1rem; position: relative;">
            <div v-if="loadingPreview" style="display: flex; align-items: center; justify-content: center; height: 100%; color: var(--nui-text-muted);">
              正在加载预览...
            </div>
            <template v-else>
              <div
                v-if="previewKind === 'pdf' && activePdfCitation.page"
                class="nui-card"
                style="margin-bottom: 1rem; padding: 0.9rem 1rem; border: 1px solid var(--nui-primary); background: var(--nui-primary-light); display: flex; flex-direction: column; gap: 0.4rem;"
              >
                <div style="display: flex; align-items: center; justify-content: space-between; gap: 0.75rem;">
                  <strong class="text-xs" style="color: var(--nui-primary-text);">
                    PDF 引用定位：{{ activePdfCitation.locator || `p.${activePdfCitation.page}` }}
                  </strong>
                  <span class="nui-badge">第 {{ activePdfCitation.page }} 页</span>
                </div>
                <div v-if="activePdfCitation.quote" class="text-sm" style="line-height: 1.6; color: var(--nui-text-base);">
                  {{ activePdfCitation.quote }}
                </div>
              </div>
              <div
                v-if="previewKind === 'markdown'"
                ref="previewTextRef"
                class="nui-prose"
                style="background: var(--nui-panel); padding: 2rem; border-radius: var(--nui-radius-lg); box-shadow: var(--nui-shadow-sm); min-height: 100%; margin: 0; display: flex; flex-direction: column; gap: 1rem;"
                @mouseup="handlePreviewMouseup"
              >
                <div
                  v-for="(paragraph, index) in previewParagraphs"
                  :key="`${index}-${paragraph.slice(0, 24)}`"
                  :ref="(element) => setPreviewParagraphRef(element, index)"
                  :style="{
                    whiteSpace: 'pre-wrap',
                    padding: '0.85rem 1rem',
                    borderRadius: 'var(--nui-radius-md)',
                    border: activeCitationLocator === `paragraph ${index + 1}` ? '1px solid var(--nui-primary)' : '1px solid transparent',
                    background: activeCitationLocator === `paragraph ${index + 1}` ? 'var(--nui-primary-light)' : 'transparent',
                    boxShadow: activeCitationLocator === `paragraph ${index + 1}` ? 'var(--nui-shadow-sm)' : 'none',
                    transition: 'all 0.2s ease',
                  }"
                >
                  {{ paragraph }}
                </div>
              </div>
              <PdfPreviewPanel
                v-else-if="previewKind === 'pdf'"
                :preview-url="previewUrl"
                :page="activePdfCitation.page || 1"
                :citation="activePdfCitation"
                @selection-action="handlePdfSelectionAction"
                @selection-highlight="handlePdfSelectionHighlight"
              />
              <div v-else style="display: flex; align-items: center; justify-content: center; height: 100%; color: var(--nui-text-muted);">
                此文件类型无法预览。
              </div>
            </template>
            <div
              v-if="quickSelection.visible && quickSelectionActions.length"
              class="nui-card"
              :style="{
                position: 'absolute',
                top: `${quickSelection.top}px`,
                left: `${quickSelection.left}px`,
                padding: '0.75rem',
                display: 'flex',
                gap: '0.5rem',
                alignItems: 'center',
                flexWrap: 'wrap',
                zIndex: 3,
              }"
            >
              <span class="text-xs" style="color: var(--nui-text-muted); max-width: 12rem;">
                {{ quickSelection.locator || '选中文段' }}
              </span>
              <button
                v-for="action in quickSelectionActions"
                :key="action.key"
                class="nui-btn nui-btn-white"
                style="font-size: 0.75rem; padding: 0.35rem 0.6rem;"
                @click="runQuickSelectionAction(action.tool)"
              >
                {{ action.label }}
              </button>
            </div>
          </div>
        </div>

        <div
          class="research-library-toolrail"
          :class="{ 'is-open': toolrailOpen }"
          style="width: 24rem; display: flex; flex-direction: column; gap: 1.5rem; flex-shrink: 0; overflow-y: auto;"
        >
          <div class="nui-card" style="padding: 1.5rem; display: flex; flex-direction: column; gap: 1rem; flex-shrink: 0;">
            <div style="display: flex; align-items: center; justify-content: space-between; gap: 0.5rem; color: var(--nui-primary-text);">
              <h3 class="text-h3" style="color: inherit; margin: 0;">AI 工具</h3>
              <button class="nui-btn nui-btn-ghost" type="button" style="padding: 0.25rem 0.45rem; margin: -0.25rem;" @click="closeToolrail">
                关闭
              </button>
            </div>

            <textarea v-model="assistantForm.selectedText" class="nui-input" rows="3" placeholder="可选文段进行总结、解释、翻译或润色" style="font-size: 0.875rem; resize: vertical; min-height: 4.5rem; flex-shrink: 0;"></textarea>
            <textarea v-model="assistantForm.question" class="nui-input" rows="2" placeholder="提出问题并要求提供当前论文的引用证据" style="font-size: 0.875rem; resize: vertical; min-height: 3rem; flex-shrink: 0;"></textarea>

            <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 0.5rem;">
              <button class="nui-btn nui-btn-white" @click="triggerAssistant('summary')">总结</button>
              <button class="nui-btn nui-btn-white" @click="triggerAssistant('explain')">解释</button>
              <button class="nui-btn nui-btn-white" @click="triggerAssistant('translate')">翻译</button>
              <button class="nui-btn nui-btn-white" @click="triggerAssistant('polish')">润色</button>
              <button class="nui-btn nui-btn-white" @click="triggerAssistant('keywords')">提取关键词</button>
              <button class="nui-btn nui-btn-solid" @click="triggerAssistant('qa')">带引用提问</button>
            </div>

            <div style="padding: 0.9rem; border-radius: var(--nui-radius-md); background: var(--nui-panel); border: 1px solid var(--nui-border); display: flex; flex-direction: column; gap: 0.75rem;">
              <div style="display: flex; align-items: center; justify-content: space-between; gap: 0.75rem;">
                <strong class="text-xs" style="color: var(--nui-primary-text); text-transform: uppercase;">公式转 LaTeX</strong>
                <span class="text-xs" style="color: var(--nui-text-muted);">截图或截取公式</span>
              </div>
              <label class="nui-btn nui-btn-white" style="justify-content: flex-start; gap: 0.5rem; overflow: hidden;">
                <span style="white-space: nowrap; overflow: hidden; text-overflow: ellipsis;">
                  {{ latexForm.file?.name || '选择公式图片' }}
                </span>
                <input
                  type="file"
                  accept="image/*"
                  style="display: none;"
                  @change="(event) => { latexForm.file = event.target.files?.[0] || null }"
                >
              </label>
              <textarea
                v-model="latexForm.formulaHint"
                class="nui-input"
                rows="2"
                placeholder="可选提示，例如：a / b 或者 sum_i x_i"
                style="font-size: 0.875rem; resize: vertical; min-height: 3rem; flex-shrink: 0;"
              ></textarea>
              <button class="nui-btn nui-btn-solid" :disabled="!latexForm.file" @click="triggerLatexAssistant">
                公式 -> LaTeX
              </button>
            </div>

            <div v-if="assistantLoading" style="padding: 1rem; border-radius: var(--nui-radius-md); background: var(--nui-bg-subtle); display: flex; align-items: center; gap: 0.5rem; color: var(--nui-text-muted); font-size: 0.875rem;">
              AI 正在分析论文...
            </div>
            <div v-else-if="assistantResult" style="padding: 1rem; border-radius: var(--nui-radius-md); background: var(--nui-bg-subtle); border: 1px solid var(--nui-border); display: flex; flex-direction: column; gap: 0.75rem;">
              <strong class="text-xs" style="color: var(--nui-primary-text); display: block; text-transform: uppercase;">
                {{ assistantResult.tool }} 结果
              </strong>
              <div class="nui-prose" style="font-size: 0.875rem; line-height: 1.6;" v-html="renderMarkdown(assistantResult.content)"></div>
              <div v-if="assistantResult.keywords?.filter(k => k && k.toLowerCase() !== 'null').length" style="display: flex; flex-wrap: wrap; gap: 0.4rem;">
                <span v-for="keyword in assistantResult.keywords.filter(k => k && k.toLowerCase() !== 'null')" :key="keyword" class="nui-badge">{{ keyword }}</span>
              </div>
              <div v-if="assistantResult.citations?.length" style="display: flex; flex-direction: column; gap: 0.5rem;">
                <strong class="text-xs" style="color: var(--nui-text-muted);">引用</strong>
                <article v-for="(citation, index) in assistantResult.citations" :key="`${citation.locator}-${index}`" style="padding: 0.85rem; border-radius: var(--nui-radius-md); background: var(--nui-panel); border: 1px solid var(--nui-border); display: flex; flex-direction: column; gap: 0.55rem;">
                  <div style="display: flex; align-items: center; justify-content: space-between; gap: 0.75rem;">
                    <div class="text-xs" style="color: var(--nui-primary-text);">{{ formatCitationMeta(citation) }}</div>
                    <button class="nui-btn nui-btn-white" style="font-size: 0.7rem; padding: 0.3rem 0.55rem;" @click="openCitationTarget(selectedProject.id, selectedPaper.id, citation)">
                      定位
                    </button>
                  </div>
                  <div class="text-sm" style="line-height: 1.6;">{{ citation.quote }}</div>
                </article>
              </div>
            </div>
          </div>

          <div class="nui-card" style="padding: 1.5rem; display: flex; flex-direction: column; gap: 1rem; flex-shrink: 0;">
            <h3 class="text-h3">文献库语义搜索</h3>
            <form style="display: flex; gap: 0.5rem;" @submit.prevent="submitLibrarySearch">
              <input v-model="librarySearchForm.query" type="text" class="nui-input" placeholder="在所有上传的文献中提问">
              <button class="nui-btn nui-btn-solid" type="submit">搜索</button>
            </form>

            <div v-if="librarySearchLoading" style="padding: 1rem; border-radius: var(--nui-radius-md); background: var(--nui-bg-subtle); color: var(--nui-text-muted);">
              正在全局检索文献库...
            </div>
            <div v-else-if="props.librarySearch?.query && !searchResults.length" style="padding: 1rem; border-radius: var(--nui-radius-md); background: var(--nui-bg-subtle); color: var(--nui-text-muted);">
              未找到与“{{ props.librarySearch.query }}”相关的文献。
            </div>
            <div v-else-if="searchResults.length" style="display: flex; flex-direction: column; gap: 0.75rem;">
              <article v-for="result in searchResults" :key="`${result.projectId}-${result.paperId}`" style="padding: 1rem; border-radius: var(--nui-radius-lg); background: var(--nui-bg-subtle); border: 1px solid var(--nui-border); display: flex; flex-direction: column; gap: 0.5rem;">
                <div style="display: flex; align-items: flex-start; justify-content: space-between; gap: 0.75rem;">
                  <div>
                    <strong class="text-sm" style="display: block;">{{ result.paperTitle }}</strong>
                    <span class="text-xs" style="color: var(--nui-text-muted);">{{ result.projectName }} / 相关性 {{ result.score }}</span>
                  </div>
                  <button class="nui-btn nui-btn-white" style="font-size: 0.75rem; padding: 0.35rem 0.6rem;" @click="openSearchResult(result)">
                    打开
                  </button>
                </div>
                <div class="text-sm" style="line-height: 1.5; color: var(--nui-text-base);">{{ result.snippet }}</div>
                <div v-if="result.citations.length" style="display: flex; flex-direction: column; gap: 0.35rem;">
                  <article v-for="(citation, index) in result.citations" :key="`${result.paperId}-${citation.locator}-${index}`" class="text-xs" style="padding: 0.75rem; border-radius: var(--nui-radius-md); background: var(--nui-panel); border: 1px solid var(--nui-border); display: flex; flex-direction: column; gap: 0.45rem;">
                    <div style="display: flex; align-items: center; justify-content: space-between; gap: 0.6rem;">
                      <strong style="display: block; color: var(--nui-primary-text);">{{ formatCitationMeta(citation) }}</strong>
                      <button class="nui-btn nui-btn-white" style="font-size: 0.7rem; padding: 0.3rem 0.55rem;" @click="openCitationTarget(result.projectId, result.paperId, citation)">
                        定位
                      </button>
                    </div>
                    <span style="line-height: 1.6;">{{ citation.quote }}</span>
                  </article>
                </div>
              </article>
            </div>
          </div>

          <div class="nui-card" style="flex-shrink: 0; padding: 1.5rem; display: flex; flex-direction: column; gap: 1rem;">
            <h3 class="text-h3">评论区</h3>
            <form style="display: flex; flex-direction: column; gap: 0.5rem;" @submit.prevent="submitComment">
              <textarea v-model="commentForm.content" class="nui-input" rows="2" placeholder="写下一条共享评论"></textarea>
              <div style="display: flex; align-items: center; justify-content: space-between; gap: 0.75rem;">
                <div class="text-xs" :style="{ color: aiMentionActive ? 'var(--nui-primary-text)' : 'var(--nui-text-muted)' }">
                  {{ aiMentionActive ? '发布后 AI 助手将自动回复。' : '在评论中使用 @AI 可邀请助手参与讨论。' }}
                </div>
                <div style="display: flex; gap: 0.5rem;">
                  <button class="nui-btn nui-btn-white" type="button" @click="toggleAiCommentPrefix">@AI</button>
                  <button class="nui-btn nui-btn-solid" type="submit">发布</button>
                </div>
              </div>
            </form>

            <div style="display: flex; flex-direction: column; gap: 1rem; margin-top: 0.5rem;">
              <div v-for="comment in enrichedComments" :key="comment.id" style="padding: 1rem; background: var(--nui-bg-subtle); border-radius: var(--nui-radius-lg); border: 1px solid var(--nui-border); display: flex; flex-direction: column; gap: 0.75rem;">
                <div style="display: flex; justify-content: space-between; margin-bottom: 0.5rem;">
                  <strong class="text-sm">{{ comment.author?.displayName || comment.author?.username }}</strong>
                  <span class="text-xs" style="color: var(--nui-text-light);">{{ formatCommentTimestamp(comment.createdAt) }}</span>
                </div>
                <div class="nui-prose text-sm" style="line-height: 1.6; color: var(--nui-text-base);" v-html="renderMarkdown(comment.parsed.bodyMarkdown)"></div>
                <article v-if="comment.parsed.source" style="padding: 0.85rem; border-radius: var(--nui-radius-md); background: var(--nui-panel); border: 1px solid var(--nui-border); display: flex; flex-direction: column; gap: 0.55rem;">
                  <div style="display: flex; align-items: center; justify-content: space-between; gap: 0.75rem;">
                    <strong class="text-xs" style="color: var(--nui-primary-text);">{{ comment.parsed.source.locator }}</strong>
                    <button class="nui-btn nui-btn-white" style="font-size: 0.7rem; padding: 0.3rem 0.55rem;" @click="openCitationTarget(selectedProject.id, selectedPaper.id, comment.parsed.source)">
                      定位
                    </button>
                  </div>
                  <div class="text-sm" style="line-height: 1.6;">{{ comment.parsed.source.quote }}</div>
                </article>
              </div>
            </div>
          </div>
        </div>
      </section>

      <div v-else class="nui-card" style="flex: 1; display: flex; align-items: center; justify-content: center; background: transparent; border: 2px dashed var(--nui-border);">
        <p class="text-muted" style="font-size: 1.125rem;">选择一篇文献以开始阅读或进行带引用的提问。</p>
      </div>
    </main>

    <main v-else class="nui-card" style="flex: 1; display: flex; align-items: center; justify-content: center; background: transparent; border: 2px dashed var(--nui-border);">
      <div style="text-align: center;">
        <h2 class="text-h2" style="margin-bottom: 0.5rem;">欢迎来到工作空间</h2>
        <p class="text-muted">创建一个项目，开始构建您团队共享的文献库。</p>
      </div>
    </main>

    <div
      v-if="renameEditor.paperId && selectedProject"
      style="position: fixed; inset: 0; background: rgba(15, 23, 42, 0.28); z-index: 80; display: flex; align-items: center; justify-content: center; padding: 1rem;"
      @click.self="cancelRenamePaper"
    >
      <form
        class="nui-card"
        style="width: min(30rem, 100%); padding: 1.2rem; display: flex; flex-direction: column; gap: 0.8rem;"
        @submit.prevent="submitRenamePaper(selectedProject.papers.find((paper) => paper.id === renameEditor.paperId) || {})"
      >
        <strong class="text-h3">重命名文献</strong>
        <input v-model="renameEditor.title" type="text" class="nui-input" placeholder="请输入新的文献标题" autofocus>
        <div style="display: flex; justify-content: flex-end; gap: 0.5rem;">
          <button class="nui-btn nui-btn-ghost" type="button" @click="cancelRenamePaper">取消</button>
          <button class="nui-btn nui-btn-solid" type="submit">保存</button>
        </div>
      </form>
    </div>
  </div>
</template>

<style scoped>
.research-library-layout {
  position: relative;
}

.research-library-stage {
  min-width: 0;
}

.research-library-context {
  scrollbar-width: thin;
}

.research-library-toolrail {
  width: 0 !important;
  min-width: 0;
  opacity: 0;
  pointer-events: none;
  overflow: hidden;
  transform: translateX(1rem);
  transition: opacity 0.2s ease, transform 0.2s ease;
}

.research-library-toolrail.is-open {
  position: fixed;
  top: 7.25rem;
  right: 1.5rem;
  bottom: 1.5rem;
  width: min(24rem, calc(100vw - 3rem)) !important;
  padding: 0.25rem;
  opacity: 1;
  pointer-events: auto;
  overflow-y: auto;
  z-index: 35;
  transform: translateX(0);
  border-radius: 1.25rem;
  background: rgba(255, 255, 255, 0.78);
  backdrop-filter: blur(18px);
}

@media (max-width: 1180px) {
  .research-library-projects,
  .research-library-context {
    width: 18rem !important;
  }
}

@media (max-width: 960px) {
  .research-library-layout {
    flex-direction: column;
  }

  .research-library-projects,
  .research-library-context {
    width: 100% !important;
  }

  .research-library-stage {
    flex-direction: column;
  }

  .research-library-toolrail.is-open {
    top: auto;
    left: 1rem;
    right: 1rem;
    bottom: 1rem;
    width: auto !important;
  }
}
</style>
