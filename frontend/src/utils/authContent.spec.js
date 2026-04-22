import { describe, expect, it } from 'vitest'
import { AUTH_COPY, AUTH_VISUAL_CARDS } from './authContent'

describe('authContent', () => {
  it('defines localized login and register copy', () => {
    expect(AUTH_COPY.login).toEqual({
      title: '欢迎来到ResearchOS',
      description: '发现、阅读并利用 AI 实现更深度的科创工作',
      primaryAction: '登录工作台',
      leftLink: '忘记密码？',
      rightPrefix: '还没有账号？',
      rightAction: '注册新账号',
    })

    expect(AUTH_COPY.register).toEqual({
      title: '创建你的 ResearchOS 账号',
      description: '连接团队、整理文献并让 AI 助手成为你的研究协作伙伴',
      primaryAction: '创建账号并进入工作台',
      leftLink: '返回登录',
      rightPrefix: '已经有账号？',
      rightAction: '立即登录',
    })
  })

  it('defines scientific visual cards for the left art panel', () => {
    expect(AUTH_VISUAL_CARDS).toEqual([
      { title: '文献图谱', value: '128 篇', detail: '已建立语义引用链路', icon: 'network' },
      { title: '实验进度', value: '84%', detail: '项目里程碑正在推进', icon: 'flask' },
      { title: 'AI 协作流', value: '24 条', detail: '最近 7 天的智能建议', icon: 'sparkles' },
    ])
  })
})
