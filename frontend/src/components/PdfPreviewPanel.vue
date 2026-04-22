<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import 'pdfjs-dist/web/pdf_viewer.css'
import { buildQuickSelectionActions } from '../utils/commentAssistant'
import { findHighlightedTextIndexes } from '../utils/pdfHighlight'
import { buildPdfSelectionLocator } from '../utils/pdfPreview'
import { normalizeSelectedText } from '../utils/researchSelection'

const props = defineProps({
  previewUrl: String,
  page: Number,
  forceNative: {
    type: Boolean,
    default: false,
  },
  citation: {
    type: Object,
    default: () => ({}),
  },
})

const emit = defineEmits(['selection-action', 'selection-highlight'])

const canvasRef = ref(null)
const textLayerRef = ref(null)
const state = reactive({
  currentPage: 1,
  pageCount: 0,
  loading: false,
  error: '',
  useNativePreview: false,
  lastWidth: 0,
})
const quickSelection = reactive({
  visible: false,
  top: 0,
  left: 0,
  text: '',
  locator: '',
})

const viewportRef = ref(null)
let currentScale = 1.35
let resizeObserver = null
let resizeTimer = null
const canGoPrev = computed(() => state.currentPage > 1)
const canGoNext = computed(() => state.currentPage < state.pageCount)
const quickSelectionActions = computed(() => buildQuickSelectionActions(quickSelection.text))

let pdfjsPromise = null
let pdfDocument = null
let loadedUrl = ''
let activeTextLayer = null
let renderToken = 0

function clampPage(page, maxPage = state.pageCount || 1) {
  const parsed = Number(page)
  if (!Number.isInteger(parsed) || parsed <= 0) {
    return 1
  }
  return Math.min(parsed, Math.max(maxPage, 1))
}

function hideQuickSelection() {
  quickSelection.visible = false
  quickSelection.text = ''
  quickSelection.locator = ''
}

async function loadPdfjs() {
  if (!pdfjsPromise) {
    pdfjsPromise = import('pdfjs-dist').then((module) => {
      module.GlobalWorkerOptions.workerSrc = new URL(
        'pdfjs-dist/build/pdf.worker.min.mjs',
        import.meta.url
      ).toString()
      return module
    })
  }
  return pdfjsPromise
}

function clearCanvas() {
  const canvas = canvasRef.value
  const textLayer = textLayerRef.value
  if (!canvas || !textLayer) {
    return
  }

  const context = canvas.getContext('2d')
  context?.clearRect(0, 0, canvas.width || 0, canvas.height || 0)
  textLayer.replaceChildren()
}

async function destroyDocument() {
  activeTextLayer?.cancel?.()
  activeTextLayer = null

  if (pdfDocument?.cleanup) {
    pdfDocument.cleanup()
  }
  if (pdfDocument?.destroy) {
    await pdfDocument.destroy()
  }

  pdfDocument = null
  loadedUrl = ''
}

async function ensureDocument(url) {
  const pdfjs = await loadPdfjs()
  if (pdfDocument && loadedUrl === url) {
    return { pdfjs, pdfDocument }
  }

  await destroyDocument()
  let loadingTask
  if (url.startsWith('blob:') || url.startsWith('data:')) {
    const response = await fetch(url)
    const buffer = await response.arrayBuffer()
    loadingTask = pdfjs.getDocument({ data: new Uint8Array(buffer) })
  } else {
    loadingTask = pdfjs.getDocument(url)
  }
  pdfDocument = await loadingTask.promise
  loadedUrl = url
  return { pdfjs, pdfDocument }
}

function applyCitationHighlight() {
  if (!activeTextLayer) {
    return
  }

  activeTextLayer.textDivs.forEach((element) => {
    element.classList.remove('highlight', 'selected', 'begin', 'middle', 'end')
  })

  const indexes = findHighlightedTextIndexes(
    activeTextLayer.textContentItemsStr.map((str) => ({ str })),
    props.citation?.quote
  )

  indexes.forEach((index, order) => {
    const element = activeTextLayer.textDivs[index]
    if (!element) {
      return
    }

    element.classList.add('highlight')
    if (indexes.length === 1) {
      element.classList.add('selected')
      return
    }
    if (order === 0) {
      element.classList.add('begin')
      return
    }
    if (order === indexes.length - 1) {
      element.classList.add('end')
      return
    }
    element.classList.add('middle')
  })
}

async function renderPage(requestedPage = state.currentPage || 1) {
  const url = String(props.previewUrl || '').trim()
  if (!url) {
    state.pageCount = 0
    state.currentPage = 1
    state.error = ''
    state.useNativePreview = false
    clearCanvas()
    return
  }

  if (!canvasRef.value || !textLayerRef.value) {
    await nextTick()
  }

  if (!canvasRef.value || !textLayerRef.value) {
    return
  }

  const token = ++renderToken
  state.loading = true
  state.error = ''
  state.useNativePreview = false
  let pageRendered = false

  try {
    const { pdfjs, pdfDocument: documentRef } = await ensureDocument(url)
    if (token !== renderToken) {
      return
    }

    state.pageCount = documentRef.numPages
    state.currentPage = clampPage(requestedPage, documentRef.numPages)

    const page = await documentRef.getPage(state.currentPage)
    if (token !== renderToken) {
      return
    }

    const baseViewport = page.getViewport({ scale: 1.0 })
    let containerWidth = viewportRef.value?.clientWidth || 800
    // 计算可用宽度（减去内边距等）
    let availableWidth = Math.max(containerWidth - 48, 300)
    currentScale = availableWidth / baseViewport.width

    const viewport = page.getViewport({ scale: currentScale })
    const canvas = canvasRef.value
    const textLayer = textLayerRef.value
    const context = canvas.getContext('2d')
    if (!context) {
      throw new Error('Canvas context is unavailable.')
    }

    canvas.width = Math.ceil(viewport.width)
    canvas.height = Math.ceil(viewport.height)
    canvas.style.width = `${Math.ceil(viewport.width)}px`
    canvas.style.height = `${Math.ceil(viewport.height)}px`
    textLayer.style.width = `${Math.ceil(viewport.width)}px`
    textLayer.style.height = `${Math.ceil(viewport.height)}px`
    textLayer.replaceChildren()

    await page.render({
      canvasContext: context,
      viewport,
    }).promise
    pageRendered = true

    if (token !== renderToken) {
      return
    }

    try {
      activeTextLayer?.cancel?.()
      activeTextLayer = new pdfjs.TextLayer({
        textContentSource: await page.getTextContent(),
        container: textLayer,
        viewport,
      })
      await activeTextLayer.render()

      if (token !== renderToken) {
        return
      }
      applyCitationHighlight()
    } catch (textLayerError) {
      activeTextLayer = null
      textLayer.replaceChildren()
      console.warn('Text layer rendering failed, fallback to canvas-only PDF preview.', textLayerError)
    }
  } catch (error) {
    if (token !== renderToken) {
      return
    }
    const message = error instanceof Error ? error.message : 'Failed to render PDF preview.'
    if (pageRendered) {
      state.error = ''
      state.useNativePreview = false
      return
    }
    if (url.startsWith('blob:') || url.startsWith('http')) {
      state.useNativePreview = true
      state.error = ''
    } else {
      state.error = message
      state.useNativePreview = false
    }
    clearCanvas()
  } finally {
    if (token === renderToken) {
      state.loading = false
    }
  }
}

function goToPage(page) {
  hideQuickSelection()
  state.currentPage = clampPage(page, state.pageCount || 1)
  void renderPage(state.currentPage)
}

function handleTextSelection() {
  const selection = window.getSelection()
  const selectedText = normalizeSelectedText(selection?.toString() || '')
  if (!selectedText || !textLayerRef.value?.contains(selection?.anchorNode)) {
    hideQuickSelection()
    return
  }

  const range = selection.rangeCount ? selection.getRangeAt(0) : null
  const rect = range?.getBoundingClientRect()
  const hostRect = textLayerRef.value.getBoundingClientRect()
  quickSelection.text = selectedText
  quickSelection.locator = buildPdfSelectionLocator(state.currentPage)
  quickSelection.top = rect ? rect.bottom - hostRect.top + 12 : 16
  quickSelection.left = rect ? Math.max(16, rect.left - hostRect.left) : 16
  quickSelection.visible = true

  emit('selection-highlight', {
    selectedText,
    locator: quickSelection.locator,
  })
}

function triggerSelectionAction(tool) {
  if (!quickSelection.text) {
    return
  }

  emit('selection-action', {
    tool,
    selectedText: quickSelection.text,
    locator: quickSelection.locator,
  })
  hideQuickSelection()
}

watch(
  () => props.page,
  (page) => {
    if (Number.isInteger(page) && page > 0) {
      goToPage(page)
    }
  }
)

watch(
  () => props.citation?.quote,
  () => {
    applyCitationHighlight()
  }
)

watch(
  () => props.previewUrl,
  () => {
    hideQuickSelection()
    state.currentPage = clampPage(props.page || 1, 1)
    if (props.forceNative) {
      state.useNativePreview = true
      state.loading = false
      state.error = ''
      state.pageCount = 0
      return
    }
    void renderPage(state.currentPage)
  },
  { immediate: true }
)

onMounted(() => {
  if (window.ResizeObserver) {
    resizeObserver = new ResizeObserver((entries) => {
      if (!entries.length) return
      const newWidth = entries[0].contentRect.width
      if (!state.lastWidth) {
        state.lastWidth = newWidth
        return
      }
      if (Math.abs(state.lastWidth - newWidth) > 30 && pdfDocument) {
        state.lastWidth = newWidth
        clearTimeout(resizeTimer)
        resizeTimer = setTimeout(() => {
          if (!state.loading) void renderPage(state.currentPage)
        }, 300)
      }
    })
    if (viewportRef.value) {
      resizeObserver.observe(viewportRef.value)
    }
  }
})

onBeforeUnmount(() => {
  renderToken += 1
  clearTimeout(resizeTimer)
  if (resizeObserver) {
    resizeObserver.disconnect()
  }
  clearCanvas()
  void destroyDocument()
})
</script>

<template>
  <div class="pdf-preview-panel">
    <div class="pdf-preview-toolbar">
      <div class="nui-badge">
        PDF.js preview
      </div>
      <div class="pdf-preview-toolbar__controls">
        <button class="nui-btn nui-btn-white" :disabled="!canGoPrev || state.loading" @click="goToPage(state.currentPage - 1)">
          Prev
        </button>
        <span class="text-xs" style="color: var(--nui-text-muted); min-width: 4.5rem; text-align: center;">
          Page {{ state.currentPage }} / {{ state.pageCount || '--' }}
        </span>
        <button class="nui-btn nui-btn-white" :disabled="!canGoNext || state.loading" @click="goToPage(state.currentPage + 1)">
          Next
        </button>
      </div>
    </div>

    <div v-if="state.error" class="pdf-preview-state">
      {{ state.error }}
    </div>

    <div v-else-if="state.useNativePreview || props.forceNative" class="pdf-preview-viewport">
      <object
        :data="previewUrl"
        type="application/pdf"
        style="width: 100%; height: 100%; min-height: 38rem; border-radius: var(--nui-radius-md); background: white;"
      >
        <iframe
          :src="previewUrl"
          title="PDF preview fallback"
          style="width: 100%; height: 100%; min-height: 38rem; border: 0; border-radius: var(--nui-radius-md); background: white;"
        ></iframe>
      </object>
      <div style="margin-top: 0.75rem; display: flex; justify-content: flex-end;">
        <a class="nui-btn nui-btn-white" :href="previewUrl" target="_blank" rel="noopener noreferrer">Open PDF in new tab</a>
      </div>
    </div>

    <div v-else class="pdf-preview-viewport" ref="viewportRef">
      <div class="pdf-preview-page">
        <canvas ref="canvasRef" class="pdf-preview-canvas"></canvas>
        <div ref="textLayerRef" class="textLayer pdf-preview-text-layer" @mouseup="handleTextSelection"></div>
        <div v-if="state.loading" class="pdf-preview-loading">
          Rendering PDF page...
        </div>
        <div
          v-if="quickSelection.visible && quickSelectionActions.length"
          class="nui-card pdf-preview-quick-actions"
          :style="{
            top: `${quickSelection.top}px`,
            left: `${quickSelection.left}px`,
          }"
        >
          <span class="text-xs" style="color: var(--nui-text-muted); max-width: 10rem;">
            {{ quickSelection.locator }}
          </span>
          <button
            v-for="action in quickSelectionActions"
            :key="action.key"
            class="nui-btn nui-btn-white"
            style="font-size: 0.75rem; padding: 0.35rem 0.6rem;"
            @click="triggerSelectionAction(action.tool)"
          >
            {{ action.label }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.pdf-preview-panel {
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
  min-height: 100%;
}

.pdf-preview-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem;
}

.pdf-preview-toolbar__controls {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.pdf-preview-viewport {
  flex: 1;
  overflow: auto;
  padding: 1rem;
  border-radius: var(--nui-radius-lg);
  background: white;
  box-shadow: var(--nui-shadow-sm);
}

.pdf-preview-page {
  position: relative;
  width: fit-content;
  margin: 0 auto;
}

.pdf-preview-canvas {
  display: block;
  border-radius: var(--nui-radius-md);
}

.pdf-preview-loading,
.pdf-preview-state {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 8rem;
  padding: 1rem;
  border-radius: var(--nui-radius-md);
  color: var(--nui-text-muted);
  background: var(--nui-bg-subtle);
}

.pdf-preview-loading {
  position: absolute;
  inset: 1rem;
  backdrop-filter: blur(2px);
  background: rgba(248, 250, 252, 0.82);
}

.pdf-preview-quick-actions {
  position: absolute;
  display: flex;
  align-items: center;
  gap: 0.5rem;
  flex-wrap: wrap;
  padding: 0.75rem;
  z-index: 4;
}

:deep(.pdf-preview-text-layer.textLayer) {
  position: absolute;
  inset: 0;
}

:deep(.pdf-preview-text-layer .highlight) {
  background: rgba(245, 158, 11, 0.28);
  border-radius: 0.2rem;
}

:deep(.pdf-preview-text-layer .highlight.selected),
:deep(.pdf-preview-text-layer .highlight.begin),
:deep(.pdf-preview-text-layer .highlight.middle),
:deep(.pdf-preview-text-layer .highlight.end) {
  background: rgba(245, 158, 11, 0.36);
}
</style>
