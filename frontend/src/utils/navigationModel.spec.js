import { describe, expect, it } from 'vitest'
import { buildNavigationGroups, buildViewMeta } from './navigationModel'

describe('navigationModel', () => {
  it('groups overview and library under workspace navigation', () => {
    expect(buildNavigationGroups('library')[0]).toEqual({
      label: '工作空间',
      items: [
        { key: 'dashboard', label: '总览', active: false },
        { key: 'library', label: '文献库', active: true },
      ],
    })
  })

  it('keeps ai chat in its own collaboration section', () => {
    expect(buildNavigationGroups('chat')[1]).toEqual({
      label: '智能协作',
      items: [
        { key: 'chat', label: 'AI 助手', active: true },
      ],
    })
  })

  it('returns header copy for each view', () => {
    expect(buildViewMeta('dashboard')).toEqual({
      title: '科研工作台',
      description: '以一张连续画布聚合项目进度、近期文献动态与知识图谱发现。',
    })
  })
})
