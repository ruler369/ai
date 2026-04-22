const VIEW_META = {
  dashboard: {
    title: '科研工作台',
    description: '以一张连续画布聚合项目进度、近期文献动态与知识图谱发现。',
  },
  library: {
    title: '文献库',
    description: '让文档预览始终处于中心画布，项目上下文在左，AI 助手按需展开。',
  },
  chat: {
    title: 'AI 助手',
    description: '围绕当前项目或文献上下文，持续进行流式科研对话与推理。',
  },
}

export function buildNavigationGroups(activeView) {
  return [
    {
      label: '工作空间',
      items: [
        { key: 'dashboard', label: '总览', active: activeView === 'dashboard' },
        { key: 'library', label: '文献库', active: activeView === 'library' },
      ],
    },
    {
      label: '智能协作',
      items: [
        { key: 'chat', label: 'AI 助手', active: activeView === 'chat' },
      ],
    },
  ]
}

export function buildViewMeta(activeView) {
  return VIEW_META[activeView] || VIEW_META.dashboard
}
