export const DASHBOARD_SECTIONS = {
  hero: {
    eyebrow: '科研工作台',
    title: '用一张高密度但不拥挤的画布，掌握团队的研究现场。',
    description: '项目进度、文献流转、讨论热度与知识图谱发现被收束到同一视图，让你在进入工作前先完成一次全局校准。',
    icon: 'layout',
  },
  activity: {
    eyebrow: '研究节奏（周视图）',
    title: '过去七天的阅读、讨论与提问趋势',
    icon: 'pulse',
  },
  recentReading: {
    eyebrow: '近期文献动态',
    title: '最新进入工作流的论文与资料',
    icon: 'book-open',
  },
  knowledge: {
    eyebrow: '知识图谱发现',
    title: '从语义聚合中浮现的主题线索',
    icon: 'orbit',
  },
}

export const DASHBOARD_ICON_PATHS = {
  layout: [
    'M3 5.75A2.75 2.75 0 0 1 5.75 3h12.5A2.75 2.75 0 0 1 21 5.75v12.5A2.75 2.75 0 0 1 18.25 21H5.75A2.75 2.75 0 0 1 3 18.25Z',
    'M9 3v18',
    'M9 12h12',
  ],
  folder: [
    'M3.75 7.5A2.25 2.25 0 0 1 6 5.25h3l1.5 1.5h7.5A2.25 2.25 0 0 1 20.25 9v8.25A2.25 2.25 0 0 1 18 19.5H6A2.25 2.25 0 0 1 3.75 17.25Z',
  ],
  'file-text': [
    'M7.5 3.75h6l3 3v11.5A2.25 2.25 0 0 1 14.25 20.5h-6A2.25 2.25 0 0 1 6 18.25V6A2.25 2.25 0 0 1 8.25 3.75Z',
    'M13.5 3.75v3h3',
    'M9 11.25h6',
    'M9 14.25h6',
  ],
  users: [
    'M16.5 19.5v-1.125A3.375 3.375 0 0 0 13.125 15H8.25A3.75 3.75 0 0 0 4.5 18.75V19.5',
    'M10.5 11.25A2.625 2.625 0 1 0 10.5 6a2.625 2.625 0 0 0 0 5.25Z',
    'M17.25 9.75A2.25 2.25 0 1 1 17.25 5.25',
    'M19.5 19.5v-.75A2.625 2.625 0 0 0 17.25 16.125',
  ],
  sparkles: [
    'M12 3.75l1.5 4.5L18 9.75l-4.5 1.5L12 15.75l-1.5-4.5L6 9.75l4.5-1.5Z',
    'M18.75 3.75v2.25',
    'M19.875 4.875h-2.25',
    'M4.5 15.75V18',
    'M5.625 16.875h-2.25',
  ],
  pulse: [
    'M3.75 12h3l2.25-4.5 3.75 9 2.25-4.5h4.5',
  ],
  'book-open': [
    'M5.25 4.5h4.5A3.75 3.75 0 0 1 13.5 8.25v11.25A3.75 3.75 0 0 0 9.75 15.75h-4.5Z',
    'M18.75 4.5h-4.5A3.75 3.75 0 0 0 10.5 8.25v11.25a3.75 3.75 0 0 1 3.75-3.75h4.5Z',
  ],
  orbit: [
    'M12 12m-2.25 0a2.25 2.25 0 1 0 4.5 0a2.25 2.25 0 1 0 -4.5 0',
    'M5.25 15.75c0-3.75 3-6.75 6.75-6.75s6.75 3 6.75 6.75',
    'M7.125 6.75c2.25 1.5 7.5 1.5 9.75 0',
    'M7.125 17.25c2.25-1.5 7.5-1.5 9.75 0',
  ],
  trend: [
    'M4.5 16.5l4.125-4.125 3 3L19.5 7.5',
    'M14.25 7.5h5.25v5.25',
  ],
  circle: [
    'M12 4.5a7.5 7.5 0 1 1 0 15a7.5 7.5 0 0 1 0-15Z',
  ],
}

export function buildDashboardSummaryTiles(dashboard) {
  return [
    {
      label: '活跃项目',
      value: dashboard.projectCount,
      note: '当前正在推进的协作空间',
      icon: 'folder',
    },
    {
      label: '已索引文献',
      value: dashboard.paperCount,
      note: '可搜索、可引用的研究资料',
      icon: 'file-text',
    },
    {
      label: '团队成员',
      value: dashboard.memberCount,
      note: '已加入项目并参与协同的成员',
      icon: 'users',
    },
    {
      label: '讨论深度',
      value: (dashboard.commentCount || 0) + (dashboard.questionCount || 0),
      note: '评论与 AI 提问形成的研究线程',
      icon: 'sparkles',
    },
  ]
}

export function buildDashboardHeroTotals(dashboard) {
  const weeklyActivity = dashboard.weeklyActivity || []
  const sum = (field) => weeklyActivity.reduce((total, point) => total + (point[field] || 0), 0)

  return [
    { label: '本周阅读量', value: sum('readCount'), icon: 'trend' },
    { label: '评论互动', value: sum('commentCount'), icon: 'circle' },
    { label: 'AI 提问', value: sum('questionCount'), icon: 'sparkles' },
  ]
}
