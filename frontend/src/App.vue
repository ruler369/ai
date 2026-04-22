<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import ElMessage from 'element-plus/es/components/message/index.mjs'
import AuthPanel from './components/AuthPanel.vue'
import DashboardPanel from './components/DashboardPanel.vue'
import LibraryPanel from './components/LibraryPanel.vue'
import ChatWorkspacePanel from './components/ChatWorkspacePanel.vue'
import { fetchMe, login, register, uploadAvatar } from './api/auth'
import {
  createPaperComment,
  createProject,
  deletePaper,
  deleteProject,
  downloadPaper,
  fetchDashboard,
  fetchPaper,
  fetchPaperComments,
  fetchPapers,
  fetchProjects,
  inviteMember,
  runPaperAssistantTool,
  searchLibrary,
  updatePaper,
  updateProject,
  uploadPaper,
} from './api/platform'
import { normalizePdfBlob } from './utils/pdfBinary'

const STORAGE_KEY = 'research-platform-auth'

function createEmptyDashboard() {
  return {
    projectCount: 0,
    paperCount: 0,
    memberCount: 0,
    commentCount: 0,
    questionCount: 0,
    recentPapers: [],
    weeklyActivity: [],
    keywordCloud: [],
  }
}

function extractErrorMessage(error, fallbackMessage) {
  const fallback = fallbackMessage || '请求失败，请稍后重试。'
  const raw = typeof error?.message === 'string' ? error.message.trim() : ''
  if (!raw) return fallback

  if (raw.startsWith('{') || raw.startsWith('[')) {
    try {
      const parsed = JSON.parse(raw)
      if (typeof parsed?.message === 'string' && parsed.message.trim()) {
        return parsed.message.trim()
      }
      if (typeof parsed?.error === 'string' && parsed.error.trim()) {
        return parsed.error.trim()
      }
    } catch {
      return raw
    }
  }
  return raw
}

function isLikelyPdfPaper(paper) {
  const mediaType = String(paper?.mediaType || '').toLowerCase()
  const originalFilename = String(paper?.originalFilename || '').toLowerCase()
  const title = String(paper?.title || '').toLowerCase()
  return mediaType.includes('pdf') || originalFilename.endsWith('.pdf') || title.endsWith('.pdf')
}

const token = ref('')
const user = ref(null)
const dashboard = ref(createEmptyDashboard())
const projects = ref([])
const activeView = ref('dashboard')
const selectedProjectId = ref(null)
const selectedPaperId = ref(null)
const loadingPreview = ref(false)
const previewKind = ref('empty')
const previewText = ref('')
const previewUrl = ref('')
const comments = ref([])
const assistantResult = ref(null)
const assistantLoading = ref(false)
const librarySearch = ref({ query: '', results: [] })
const librarySearchLoading = ref(false)
const isAiDrawerOpen = ref(false)
const isToolrailOpen = ref(false)

const selectedProject = computed(() => projects.value.find((project) => project.id === selectedProjectId.value) ?? null)
const selectedPaper = computed(() => selectedProject.value?.papers?.find((paper) => paper.id === selectedPaperId.value) ?? null)

function persistAuth() {
  localStorage.setItem(STORAGE_KEY, JSON.stringify({ token: token.value, user: user.value }))
}

function clearObjectUrl() {
  if (previewUrl.value) {
    URL.revokeObjectURL(previewUrl.value)
    previewUrl.value = ''
  }
}

function resetPreview() {
  clearObjectUrl()
  previewKind.value = 'empty'
  previewText.value = ''
}

function hydrateSelection() {
  if (!projects.value.length) {
    selectedProjectId.value = null
    selectedPaperId.value = null
    resetPreview()
    return
  }

  const projectStillExists = projects.value.some((project) => project.id === selectedProjectId.value)
  if (!projectStillExists) {
    selectedProjectId.value = projects.value[0].id
  }

  const papers = selectedProject.value?.papers ?? []
  const paperStillExists = papers.some((paper) => paper.id === selectedPaperId.value)
  selectedPaperId.value = paperStillExists ? selectedPaperId.value : (papers[0]?.id ?? null)
}

async function refreshDashboard() {
  if (!token.value) return
  dashboard.value = await fetchDashboard(token.value)
}

async function refreshProjects() {
  if (!token.value) return
  projects.value = await fetchProjects(token.value)
  hydrateSelection()
}

async function loadComments() {
  if (!token.value || !selectedProject.value || !selectedPaperId.value) {
    comments.value = []
    return
  }
  comments.value = await fetchPaperComments(token.value, selectedProject.value.id, selectedPaperId.value)
}

async function loadSelectedPaperPreview() {
  resetPreview()
  if (!token.value || !selectedProject.value || !selectedPaperId.value) return

  loadingPreview.value = true
  try {
    const paper = await fetchPaper(token.value, selectedProject.value.id, selectedPaperId.value)
    const isTextLike = (paper.mediaType || '').includes('markdown') || (paper.mediaType || '').startsWith('text/')
    if (!isTextLike) {
      try {
        const blob = await downloadPaper(token.value, selectedProject.value.id, selectedPaperId.value)
        previewKind.value = 'pdf'
        previewUrl.value = URL.createObjectURL(blob)
      } catch (downloadError) {
        console.error('Failed to download file preview.', downloadError)
        ElMessage.error('Failed to load file preview from server.')
        previewKind.value = 'empty'
      }
      return
    }

    if ((paper.mediaType || '').includes('markdown') || (paper.mediaType || '').startsWith('text/')) {
      previewKind.value = 'markdown'
      previewText.value = paper.contentText || '无法从该文献中提取预览文本。'
    } else if (isLikelyPdfPaper(paper)) {
      try {
        const blob = await downloadPaper(token.value, selectedProject.value.id, selectedPaperId.value)
        previewKind.value = 'pdf'
        previewUrl.value = URL.createObjectURL(blob)
      } catch (downloadError) {
        console.error('PDF 下载失败：', downloadError)
        ElMessage.error('PDF 文件加载失败，请检查后端服务。')
        previewKind.value = 'empty'
      }
    } else {
      previewKind.value = 'empty'
    }
  } catch (error) {
    console.error('加载文献预览失败：', error)
    ElMessage.error('无法加载文献预览，请稍后重试。')
    previewKind.value = 'empty'
  } finally {
    loadingPreview.value = false
  }
}

async function syncSelectedPaperContext({ refreshStats = false } = {}) {
  assistantResult.value = null
  if (!selectedProject.value || !selectedPaperId.value) {
    comments.value = []
    resetPreview()
    if (refreshStats) await refreshDashboard()
    return
  }

  await loadSelectedPaperPreviewSafe()
  await loadComments()
  if (refreshStats) {
    await refreshDashboard()
  }
}

async function loadSelectedPaperPreviewSafe() {
  resetPreview()
  if (!token.value || !selectedProject.value || !selectedPaperId.value) return

  loadingPreview.value = true
  try {
    const paper = await fetchPaper(token.value, selectedProject.value.id, selectedPaperId.value)
    const mediaType = String(paper?.mediaType || '').toLowerCase()
    const isTextLike = mediaType.includes('markdown') || mediaType.startsWith('text/')

    if (isTextLike) {
      previewKind.value = 'markdown'
      previewText.value = paper.contentText || 'No previewable text was extracted from this paper.'
      return
    }

    try {
      const blob = await downloadPaper(token.value, selectedProject.value.id, selectedPaperId.value)
      const normalizedBlob = await normalizePdfBlob(blob)
      previewKind.value = 'pdf'
      previewUrl.value = URL.createObjectURL(normalizedBlob)
    } catch (downloadError) {
      console.error('Failed to load file preview.', downloadError)
      const message = downloadError instanceof Error ? downloadError.message : 'Failed to load file preview from server.'
      ElMessage.error(message)
      previewKind.value = 'empty'
    }
  } catch (error) {
    console.error('Failed to load paper preview.', error)
    ElMessage.error('Unable to load paper preview. Please retry later.')
    previewKind.value = 'empty'
  } finally {
    loadingPreview.value = false
  }
}

async function bootstrap() {
  if (!token.value) return
  const [me, overview, projectList] = await Promise.all([
    fetchMe(token.value),
    fetchDashboard(token.value),
    fetchProjects(token.value),
  ])
  user.value = me
  dashboard.value = overview
  projects.value = projectList
  hydrateSelection()
  await syncSelectedPaperContext({ refreshStats: true })
  persistAuth()
}

async function authenticate(action, payload) {
  const response = action === 'register' ? await register(payload) : await login(payload)
  token.value = response.token
  user.value = response.user
  await bootstrap()
  ElMessage.success(action === 'register' ? '注册成功。' : '登录成功。')
}

function updateProjectPaperList(projectId, papers) {
  projects.value = projects.value.map((project) => (
    project.id === projectId ? { ...project, papers } : project
  ))
}

async function handleCreateProject(payload) {
  const project = await createProject(token.value, payload)
  projects.value = [project, ...projects.value]
  selectedProjectId.value = project.id
  selectedPaperId.value = project.papers?.[0]?.id ?? null
  activeView.value = 'library'
  await syncSelectedPaperContext()
  await refreshDashboard()
  ElMessage.success('项目已创建。')
}

async function handleUpdateProject(project) {
  const newName = prompt('输入新的项目组名称：', project.name)
  if (newName !== null && newName.trim() !== '' && newName.trim() !== project.name) {
    try {
      await updateProject(token.value, project.id, { name: newName.trim(), description: project.description || '' })
      ElMessage.success('项目已重命名。')
      await refreshProjects()
    } catch (error) {
      console.error('更新项目失败：', error)
      ElMessage.error(extractErrorMessage(error, '更新项目失败，请稍后重试。'))
    }
  }
}

async function handleDeleteProject(project) {
  if (confirm(`确定要删除项目组“${project.name}”及其中所有文献吗？此操作无法撤销。`)) {
    try {
      await deleteProject(token.value, project.id)
      ElMessage.success('项目已删除。')
      if (selectedProjectId.value === project.id) {
        selectedProjectId.value = null
        selectedPaperId.value = null
        activeView.value = 'dashboard'
      }
      await refreshProjects()
      await refreshDashboard()
    } catch (error) {
      console.error('删除项目失败：', error)
      ElMessage.error(extractErrorMessage(error, '删除项目失败，可能是权限不足或网络问题。'))
    }
  }
}

async function handleInviteMember({ projectId, payload }) {
  const normalizedUsername = String(payload?.username || '').trim().replace(/^[@＠]+/, '')
  if (!normalizedUsername) {
    ElMessage.error('请输入有效的用户名。')
    return
  }

  try {
    const updated = await inviteMember(token.value, projectId, { ...payload, username: normalizedUsername })
    projects.value = projects.value.map((project) => project.id === projectId ? updated : project)
    ElMessage.success('成员已加入。')
  } catch (error) {
    console.error('邀请成员失败：', error)
    ElMessage.error(extractErrorMessage(error, '邀请成员失败，请稍后重试。'))
  }
}

async function handleUploadPaper({ projectId, payload }) {
  const uploaded = await uploadPaper(token.value, projectId, payload)
  await refreshProjects()
  selectedProjectId.value = projectId
  selectedPaperId.value = uploaded.id
  activeView.value = 'library'
  await syncSelectedPaperContext({ refreshStats: true })
  ElMessage.success('文献已上传。')
}

async function handleSearchPapers({ projectId, keyword }) {
  const papers = await fetchPapers(token.value, projectId, keyword)
  updateProjectPaperList(projectId, papers)
  selectedProjectId.value = projectId
  selectedPaperId.value = papers[0]?.id ?? null
  await syncSelectedPaperContext({ refreshStats: true })
}

async function handleUpdatePaper({ projectId, paperId, payload }) {
  try {
    await updatePaper(token.value, projectId, paperId, payload)
    await refreshProjects()
    selectedProjectId.value = projectId
    selectedPaperId.value = paperId
    await syncSelectedPaperContext()
    ElMessage.success('文献已更新。')
  } catch (error) {
    console.error('更新文献失败：', error)
    ElMessage.error(`重命名失败：${error?.message || '请稍后重试'}`)
  }
}

async function handleDeletePaper({ projectId, paperId }) {
  try {
    await deletePaper(token.value, projectId, paperId)
    if (selectedPaperId.value === paperId) {
      selectedPaperId.value = null
      isToolrailOpen.value = false
    }
    await refreshProjects()
    await syncSelectedPaperContext({ refreshStats: true })
    ElMessage.success('文献已删除。')
  } catch (error) {
    console.error('删除文献失败：', error)
    ElMessage.error(`删除失败：${error?.message || '请稍后重试'}`)
  }
}

async function handleSelectProject(projectId) {
  selectedProjectId.value = projectId
  selectedPaperId.value = selectedProject.value?.papers?.[0]?.id ?? null
  activeView.value = 'library'
  if (!selectedPaperId.value) {
    isToolrailOpen.value = false
  }
  await syncSelectedPaperContext({ refreshStats: true })
}

async function handleSelectPaper({ projectId, paperId }) {
  selectedProjectId.value = projectId
  selectedPaperId.value = paperId
  activeView.value = 'library'
  await syncSelectedPaperContext({ refreshStats: true })
}

async function handleCreateComment({ projectId, paperId, payload }) {
  await createPaperComment(token.value, projectId, paperId, payload)
  await loadComments()
  await refreshDashboard()
  ElMessage.success('评论已发布。')
}

async function handleRunAssistantTool({ projectId, paperId, tool, payload }) {
  assistantLoading.value = true
  try {
    assistantResult.value = await runPaperAssistantTool(token.value, projectId, paperId, tool, payload)
    await refreshDashboard()
  } catch (error) {
    console.error('AI 工具调用失败：', error)
    const message = extractErrorMessage(error, 'AI 工具调用失败，请稍后重试。')
    assistantResult.value = {
      tool,
      content: `调用失败：${message}`,
      keywords: [],
      highlights: [],
      citations: [],
    }
    ElMessage.error(message)
  } finally {
    assistantLoading.value = false
  }
}

async function handleLibrarySearch(query) {
  const normalized = query.trim()
  if (!token.value || !normalized) {
    librarySearch.value = { query: '', results: [] }
    return
  }

  librarySearchLoading.value = true
  try {
    librarySearch.value = await searchLibrary(token.value, normalized)
    await refreshDashboard()
  } finally {
    librarySearchLoading.value = false
  }
}

async function handleAvatarChange(event) {
  const file = event.target.files?.[0]
  if (!file) return
  user.value = await uploadAvatar(token.value, file)
  persistAuth()
  ElMessage.success('头像已更新。')
}

function handleGlobalKeydown(event) {
  if (event.key !== 'Escape') return
  if (isAiDrawerOpen.value) {
    isAiDrawerOpen.value = false
    return
  }
  if (isToolrailOpen.value) {
    isToolrailOpen.value = false
  }
}

function logout() {
  token.value = ''
  user.value = null
  projects.value = []
  dashboard.value = createEmptyDashboard()
  comments.value = []
  assistantResult.value = null
  librarySearch.value = { query: '', results: [] }
  selectedProjectId.value = null
  selectedPaperId.value = null
  isAiDrawerOpen.value = false
  isToolrailOpen.value = false
  resetPreview()
  localStorage.removeItem(STORAGE_KEY)
}

onMounted(async () => {
  window.addEventListener('keydown', handleGlobalKeydown)
  const saved = localStorage.getItem(STORAGE_KEY)
  if (!saved) return
  try {
    const parsed = JSON.parse(saved)
    token.value = parsed.token || ''
    user.value = parsed.user || null
    await bootstrap()
  } catch {
    localStorage.removeItem(STORAGE_KEY)
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', handleGlobalKeydown)
})

watch(
  () => [activeView.value, selectedPaperId.value],
  ([view, paperId]) => {
    if (view !== 'library' || !paperId) {
      isToolrailOpen.value = false
    }
  }
)

watch(isAiDrawerOpen, (opened) => {
  if (opened) {
    isToolrailOpen.value = false
  }
})
</script>

<template>
  <div class="nui-app-shell">
    <AuthPanel v-if="!token" @login="authenticate('login', $event)" @register="authenticate('register', $event)" />

    <template v-else>
      <!-- 左侧主导航栏 -->
      <aside class="nui-sidebar">
        <header class="nui-sidebar-header">
          <div style="font-weight: 700; font-size: 1.125rem; letter-spacing: -0.025em; color: var(--nui-primary-text);">
            ResearchOS
          </div>
        </header>

        <nav class="nui-sidebar-nav">
          <a :class="['nui-sidebar-item', activeView === 'dashboard' ? 'active' : '']" @click.prevent="activeView = 'dashboard'">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="3" width="7" height="7"></rect><rect x="14" y="3" width="7" height="7"></rect><rect x="14" y="14" width="7" height="7"></rect><rect x="3" y="14" width="7" height="7"></rect></svg>
            主页
          </a>
          <a :class="['nui-sidebar-item', activeView === 'library' ? 'active' : '']" @click.prevent="activeView = 'library'">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M22 19a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h5l2 3h9a2 2 0 0 1 2 2z"></path></svg>
            工作空间
          </a>
          
          <div style="margin-top: 1.5rem; margin-bottom: 0.25rem; padding: 0 0.75rem; font-size: 0.75rem; font-weight: 600; color: var(--nui-text-light); text-transform: uppercase;">
            工具
          </div>
          
          <a class="nui-sidebar-item" @click.prevent="isAiDrawerOpen = !isAiDrawerOpen; if (isAiDrawerOpen) isToolrailOpen = false" :style="{ background: isAiDrawerOpen ? 'var(--nui-bg)' : '' }">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 11.5a8.38 8.38 0 0 1-.9 3.8 8.5 8.5 0 0 1-7.6 4.7 8.38 8.38 0 0 1-3.8-.9L3 21l1.9-5.7a8.38 8.38 0 0 1-.9-3.8 8.5 8.5 0 0 1 4.7-7.6 8.38 8.38 0 0 1 3.8-.9h.5a8.48 8.48 0 0 1 8 8v.5z"></path></svg>
            AI 助手
            <span v-if="isAiDrawerOpen" style="margin-left: auto; width: 6px; height: 6px; border-radius: 50%; background: var(--nui-primary-text);"></span>
          </a>

          <div style="margin-top: 1.5rem; margin-bottom: 0.25rem; padding: 0 0.75rem; font-size: 0.75rem; font-weight: 600; color: var(--nui-text-light); text-transform: uppercase;">
            项目列表
          </div>

          <div style="display: flex; flex-direction: column; gap: 2px;">
            <div 
              v-for="project in projects" 
              :key="project.id"
              class="project-sidebar-item"
            >
              <a 
                :class="['nui-sidebar-item', selectedProjectId === project.id && activeView === 'library' ? 'active' : '']"
                style="padding-top: 0.35rem; padding-bottom: 0.35rem; flex: 1; min-width: 0;"
                @click.prevent="handleSelectProject(project.id)"
              >
                <span style="display: inline-block; width: 8px; height: 8px; border-radius: 50%; border: 2px solid var(--nui-border-hover); margin-right: 2px; flex-shrink: 0;"></span>
                <span style="flex: 1; white-space: nowrap; overflow: hidden; text-overflow: ellipsis;">{{ project.name }}</span>
                <span class="project-count" style="font-size: 0.75rem; color: var(--nui-text-light);">{{ project.papers?.length || 0 }}</span>
              </a>
              <div class="project-actions">
                <button @click.stop="handleUpdateProject(project)" title="修改名称">
                  <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 20h9"></path><path d="M16.5 3.5a2.121 2.121 0 0 1 3 3L7 19l-4 1 1-4L16.5 3.5z"></path></svg>
                </button>
                <button @click.stop="handleDeleteProject(project)" title="删除项目">
                  <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="3 6 5 6 21 6"></polyline><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"></path></svg>
                </button>
              </div>
            </div>
          </div>
        </nav>

        <footer class="nui-sidebar-footer">
          <div style="display: flex; align-items: center; justify-content: space-between;">
            <div style="display: flex; align-items: center; gap: 0.75rem;">
              <label style="cursor: pointer; display: block;" title="上传头像">
                <div class="nui-avatar">{{ user?.displayName?.slice(0, 1) || 'U' }}</div>
                <input type="file" accept="image/*" @change="handleAvatarChange" style="display: none;">
              </label>
              <div style="display: flex; flex-direction: column;">
                <strong style="font-size: 0.8125rem; font-weight: 600; color: var(--nui-text-base);">{{ user?.displayName }}</strong>
                <span style="font-size: 0.75rem; color: var(--nui-text-muted);">@{{ user?.username }}</span>
              </div>
            </div>
            
            <button class="nui-btn nui-btn-ghost" @click="logout" style="padding: 0.375rem;" title="退出登录">
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"></path>
                <polyline points="16 17 21 12 16 7"></polyline>
                <line x1="21" y1="12" x2="9" y2="12"></line>
              </svg>
            </button>
          </div>
        </footer>
      </aside>

      <!-- 中间主内容区 -->
      <main class="nui-main-content">
        <div class="nui-scrollable">
          <transition name="fade" mode="out-in">
            <DashboardPanel v-if="activeView === 'dashboard'" :dashboard="dashboard" />
            <LibraryPanel
              v-else-if="activeView === 'library'"
              :projects="projects"
              :token="token"
              :current-user="user"
              :selected-project-id="selectedProjectId"
              :selected-paper-id="selectedPaperId"
              :preview-kind="previewKind"
              :preview-text="previewText"
              :preview-url="previewUrl"
              :loading-preview="loadingPreview"
              :comments="comments"
              :assistant-result="assistantResult"
              :assistant-loading="assistantLoading"
              :library-search="librarySearch"
              :library-search-loading="librarySearchLoading"
              :toolrail-open="isToolrailOpen"
              @create-project="handleCreateProject"
              @select-project="handleSelectProject"
              @invite-member="handleInviteMember"
              @search-papers="handleSearchPapers"
              @search-library="handleLibrarySearch"
              @select-paper="handleSelectPaper"
              @upload-paper="handleUploadPaper"
              @update-paper="handleUpdatePaper"
              @delete-paper="handleDeletePaper"
              @create-comment="handleCreateComment"
              @run-assistant-tool="handleRunAssistantTool"
              @close-toolrail="isToolrailOpen = false"
            />
          </transition>
        </div>

        <!-- 论文工具浮动按钮 -->
        <div
          v-if="activeView === 'library' && isToolrailOpen"
          style="position: fixed; inset: 0; z-index: 30; background: transparent;"
          @click="isToolrailOpen = false"
        ></div>
        <button
          v-if="activeView === 'library' && selectedPaperId && !isAiDrawerOpen"
          class="nui-fab-toolrail"
          :class="{ 'is-active': isToolrailOpen }"
          title="论文 AI 工具"
          @click="isToolrailOpen = !isToolrailOpen"
        >
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <circle cx="12" cy="12" r="3"></circle>
            <path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 0 1 0 2.83 2 2 0 0 1-2.83 0l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-2 2 2 2 0 0 1-2-2v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 0 1-2.83 0 2 2 0 0 1 0-2.83l.06-.06A1.65 1.65 0 0 0 4.68 15a1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1-2-2 2 2 0 0 1 2-2h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 0 1 0-2.83 2 2 0 0 1 2.83 0l.06.06A1.65 1.65 0 0 0 9 4.68a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 2-2 2 2 0 0 1 2 2v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 0 1 2.83 0 2 2 0 0 1 0 2.83l-.06.06A1.65 1.65 0 0 0 19.4 9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 0 1 2 2 2 2 0 0 1-2 2h-.09a1.65 1.65 0 0 0-1.51 1z"></path>
          </svg>
        </button>
      </main>

      <!-- 右侧 AI 助手抽屉 -->
      <aside v-if="isAiDrawerOpen" class="nui-right-drawer">
        <header style="padding: 1.25rem 1.5rem; border-bottom: 1px solid var(--nui-border); display: flex; justify-content: space-between; align-items: center; background: var(--nui-bg);">
          <h2 class="text-h3" style="display: flex; align-items: center; gap: 0.5rem; margin: 0;">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 11.5a8.38 8.38 0 0 1-.9 3.8 8.5 8.5 0 0 1-7.6 4.7 8.38 8.38 0 0 1-3.8-.9L3 21l1.9-5.7a8.38 8.38 0 0 1-.9-3.8 8.5 8.5 0 0 1 4.7-7.6 8.38 8.38 0 0 1 3.8-.9h.5a8.48 8.48 0 0 1 8 8v.5z"></path></svg>
            智能终端
          </h2>
          <button class="nui-btn nui-btn-ghost" style="padding: 0.25rem;" @click="isAiDrawerOpen = false">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><line x1="18" y1="6" x2="6" y2="18"></line><line x1="6" y1="6" x2="18" y2="18"></line></svg>
          </button>
        </header>

        <div style="flex: 1; overflow: hidden; position: relative; background: var(--nui-bg);">
          <ChatWorkspacePanel
            :token="token"
            :selected-project="selectedProject"
            :selected-paper="selectedPaper"
          />
        </div>
      </aside>
    </template>
  </div>
</template>

<style scoped>
.project-sidebar-item {
  display: flex;
  align-items: center;
  position: relative;
}
.project-actions {
  display: none;
  position: absolute;
  right: 0.5rem;
  top: 50%;
  transform: translateY(-50%);
  gap: 0.25rem;
  background: var(--nui-bg-subtle);
  padding-left: 0.5rem;
}
.project-sidebar-item:hover .project-actions {
  display: flex;
}
.project-sidebar-item:hover .project-count {
  opacity: 0;
}
.project-actions button {
  background: none;
  border: none;
  padding: 0.2rem;
  cursor: pointer;
  color: var(--nui-text-muted);
  border-radius: 4px;
}
.project-actions button:hover {
  background: var(--nui-border);
  color: var(--nui-text-base);
}
.project-sidebar-item .active + .project-actions {
  background: var(--nui-border);
}
</style>
