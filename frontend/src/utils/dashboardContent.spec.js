import { describe, expect, it } from 'vitest'
import { buildDashboardSummaryTiles, DASHBOARD_SECTIONS } from './dashboardContent'

describe('dashboardContent', () => {
  it('builds localized summary tiles with icon metadata', () => {
    const tiles = buildDashboardSummaryTiles({
      projectCount: 3,
      paperCount: 18,
      memberCount: 6,
      commentCount: 11,
      questionCount: 4,
    })

    expect(tiles).toEqual([
      { label: '活跃项目', value: 3, note: '当前正在推进的协作空间', icon: 'folder' },
      { label: '已索引文献', value: 18, note: '可搜索、可引用的研究资料', icon: 'file-text' },
      { label: '团队成员', value: 6, note: '已加入项目并参与协同的成员', icon: 'users' },
      { label: '讨论深度', value: 15, note: '评论与 AI 提问形成的研究线程', icon: 'sparkles' },
    ])
  })

  it('exposes localized section copy for the dashboard grid', () => {
    expect(DASHBOARD_SECTIONS).toMatchObject({
      hero: {
        eyebrow: '科研工作台',
        title: '用一张高密度但不拥挤的画布，掌握团队的研究现场。',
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
    })
  })
})
