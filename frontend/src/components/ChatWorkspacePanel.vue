<script setup>
import { computed, nextTick, ref } from 'vue'
import ElMessage from 'element-plus/es/components/message/index.mjs'
import { ChatDotRound, Promotion, UserFilled } from '@element-plus/icons-vue'
import DOMPurify from 'dompurify'
import { marked } from 'marked'
import { streamChat } from '../utils/chatStream'

marked.setOptions({ breaks: true, gfm: true, async: false })

const props = defineProps({
  token: String,
  selectedProject: Object,
  selectedPaper: Object,
})

const input = ref('')
const loading = ref(false)
const messageViewport = ref(null)
const messages = ref([
  {
    role: 'assistant',
    content: '流式研究对话将在此处保持可用。您可以询问有关当前项目或当前论文的问题，回答将逐字到达。',
    loading: false,
  },
])

const canSend = computed(() => input.value.trim() && !loading.value)

function renderMarkdown(content) {
  return DOMPurify.sanitize(marked.parse(content || ''))
}

async function scrollToBottom() {
  await nextTick()
  const wrap = messageViewport.value?.wrapRef
  if (wrap) {
    wrap.scrollTop = wrap.scrollHeight
  }
}

function handleComposerKeydown(event) {
  if (event.key === 'Enter' && !event.shiftKey) {
    event.preventDefault()
    void sendMessage()
  }
}

async function sendMessage() {
  const message = input.value.trim()
  if (!message || loading.value) return

  const contextLine = props.selectedPaper
    ? `当前论文：${props.selectedPaper.title}`
    : props.selectedProject
      ? `当前项目：${props.selectedProject.name}`
      : '当前上下文：通用研究助手'

  messages.value.push({ role: 'user', content: `${contextLine}\n\n${message}`, loading: false })
  const assistantMsgObj = { role: 'assistant', content: '', loading: true }
  messages.value.push(assistantMsgObj)
  const assistantMessage = messages.value[messages.value.length - 1]
  
  input.value = ''
  loading.value = true
  await scrollToBottom()

  try {
    await streamChat({
      headers: props.token ? { Authorization: `Bearer ${props.token}` } : undefined,
      body: {
        message,
        projectId: props.selectedProject?.id ?? null,
        paperId: props.selectedPaper?.id ?? null,
      },
      timeoutMs: 30000,
      idleTimeoutMs: 12000,
      onToken: async (token) => {
        assistantMessage.content += token
        await scrollToBottom()
      },
      onDone: async () => {
        assistantMessage.loading = false
        await scrollToBottom()
      },
    })
  } catch (error) {
    const friendlyMessage = error instanceof Error ? error.message : '对话请求失败。'
    assistantMessage.loading = false
    assistantMessage.content = assistantMessage.content || `对话请求失败。\n\n> ${friendlyMessage}`
    ElMessage.error(friendlyMessage)
  } finally {
    loading.value = false
    await scrollToBottom()
  }
}
</script>

<template>
  <section style="display: flex; flex-direction: column; max-width: 64rem; margin: 0 auto; height: calc(100vh - 8rem);">
    <header style="padding: 1.5rem 0; text-align: center;">
      <h2 class="text-h1" style="background: linear-gradient(to right, var(--nui-primary), #0ea5e9); -webkit-background-clip: text; -webkit-text-fill-color: transparent; display: inline-block;">
        智能研究对话
      </h2>
      <p class="text-muted" style="margin-top: 0.5rem; display: flex; align-items: center; justify-content: center; gap: 0.5rem;">
        <span class="nui-badge">{{ selectedPaper?.title || selectedProject?.name || '全局对话空间' }}</span>
      </p>
    </header>

    <div class="nui-card" style="flex: 1; display: flex; flex-direction: column; overflow: hidden; box-shadow: var(--nui-shadow-lg); background: var(--nui-panel);">
      <el-scrollbar ref="messageViewport" style="flex: 1; padding: 2rem;">
        <div style="display: flex; flex-direction: column; gap: 2rem; max-width: 48rem; margin: 0 auto;">
          <article v-for="(message, index) in messages" :key="index" :style="{ display: 'flex', gap: '1rem', flexDirection: message.role === 'user' ? 'row-reverse' : 'row' }">
            <div class="nui-avatar" style="flex-shrink: 0; background: var(--nui-bg-subtle); border-color: var(--nui-border); color: var(--nui-text-muted);">
              <el-icon v-if="message.role === 'user'"><UserFilled /></el-icon>
              <el-icon v-else style="color: var(--nui-primary);"><ChatDotRound /></el-icon>
            </div>
            <div :style="{ maxWidth: '85%', padding: '1.25rem 1.5rem', borderRadius: '1.25rem', backgroundColor: message.role === 'user' ? 'var(--nui-primary)' : 'var(--nui-bg-subtle)', color: message.role === 'user' ? 'white' : 'var(--nui-text-base)', border: message.role === 'user' ? 'none' : '1px solid var(--nui-border)', borderTopRightRadius: message.role === 'user' ? '0.25rem' : '1.25rem', borderTopLeftRadius: message.role === 'assistant' ? '0.25rem' : '1.25rem' }">
              <div v-if="message.role === 'assistant'" class="text-xs font-semibold" style="margin-bottom: 0.5rem; color: var(--nui-text-muted);">研究助手</div>
              <div class="nui-prose" v-html="renderMarkdown(message.content)" :style="{ color: message.role === 'user' ? 'white' : 'inherit' }"></div>
              <div v-if="message.loading" style="display: flex; gap: 0.25rem; margin-top: 0.5rem; align-items: center;">
                <span style="width: 6px; height: 6px; background: var(--nui-primary); border-radius: 50%; animation: pulse 1s infinite;"></span>
                <span style="width: 6px; height: 6px; background: var(--nui-primary); border-radius: 50%; animation: pulse 1s infinite 0.2s;"></span>
                <span style="width: 6px; height: 6px; background: var(--nui-primary); border-radius: 50%; animation: pulse 1s infinite 0.4s;"></span>
              </div>
            </div>
          </article>
        </div>
      </el-scrollbar>

      <footer style="padding: 1.5rem 2rem; background: var(--nui-panel); border-top: 1px solid var(--nui-border);">
        <div style="max-width: 48rem; margin: 0 auto; position: relative;">
          <textarea
            v-model="input"
            class="nui-input"
            style="padding: 1rem 4rem 1rem 1.5rem; border-radius: 2rem; resize: none; overflow: hidden; min-height: 3.5rem; width: 100%; box-shadow: var(--nui-shadow-md);"
            rows="1"
            placeholder="询问关于当前论文的问题，或者让助手在整个项目中关联线索。按 Enter 键发送，Shift+Enter 换行。"
            @keydown="handleComposerKeydown"
            @input="(event) => { event.target.style.height = 'auto'; event.target.style.height = `${event.target.scrollHeight}px`; }"
          ></textarea>
          <button
            @click="sendMessage"
            :disabled="!canSend"
            class="nui-btn nui-btn-solid"
            style="position: absolute; right: 0.5rem; bottom: 0.5rem; border-radius: 50%; width: 2.5rem; height: 2.5rem; padding: 0; display: flex; align-items: center; justify-content: center;"
          >
            <el-icon v-if="!loading"><Promotion /></el-icon>
            <svg v-else class="animate-spin" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 12a9 9 0 1 1-6.219-8.56"></path></svg>
          </button>
        </div>
        <div class="text-xs" style="text-align: center; margin-top: 0.75rem; color: var(--nui-text-light);">
          AI 输出的结果仍需人工验证，尤其是结论、引用和翻译选择。
        </div>
      </footer>
    </div>
  </section>
</template>

<style scoped>
@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.3; }
}
.nui-prose:deep(p) { margin: 0.5em 0; }
.nui-prose:deep(a) { text-decoration: underline; text-underline-offset: 4px; }
.nui-prose:deep(pre) { background: rgba(0,0,0,0.05); padding: 1rem; border-radius: 0.5rem; overflow-x: auto; font-size: 0.875rem; margin: 0.5em 0; }
.nui-prose:deep(code:not(pre code)) { background: rgba(0,0,0,0.05); padding: 0.1rem 0.3rem; border-radius: 0.25rem; font-family: monospace; }
</style>
