export const AUTH_COPY = {
  login: {
    title: '欢迎来到ResearchOS',
    description: '发现、阅读并利用 AI 实现更深度的科创工作',
    primaryAction: '登录工作台',
    leftLink: '忘记密码？',
    rightPrefix: '还没有账号？',
    rightAction: '注册新账号',
  },
  register: {
    title: '创建你的 ResearchOS 账号',
    description: '连接团队、整理文献并让 AI 助手成为你的研究协作伙伴',
    primaryAction: '创建账号并进入工作台',
    leftLink: '返回登录',
    rightPrefix: '已经有账号？',
    rightAction: '立即登录',
  },
}

export const AUTH_VISUAL_CARDS = [
  { title: '文献图谱', value: '128 篇', detail: '已建立语义引用链路', icon: 'network' },
  { title: '实验进度', value: '84%', detail: '项目里程碑正在推进', icon: 'flask' },
  { title: 'AI 协作流', value: '24 条', detail: '最近 7 天的智能建议', icon: 'sparkles' },
]

export const AUTH_FIELD_CONFIG = {
  login: [
    { key: 'identifier', label: '账户 / 邮箱', type: 'text', placeholder: '请输入用户名或邮箱', icon: 'user' },
    { key: 'password', label: '密码', type: 'password', placeholder: '请输入登录密码', icon: 'key' },
  ],
  register: [
    { key: 'username', label: '登录名', type: 'text', placeholder: '设置登录用户名', icon: 'user' },
    { key: 'displayName', label: '显示名', type: 'text', placeholder: '输入对外展示名称', icon: 'sparkles' },
    { key: 'email', label: '邮箱', type: 'email', placeholder: 'name@researchos.ai', icon: 'mail' },
    { key: 'password', label: '密码', type: 'password', placeholder: '至少 8 位字符', icon: 'key' },
  ],
}

export const AUTH_ICON_PATHS = {
  brand: [
    'M12 4.25a2.25 2.25 0 1 0 0 4.5a2.25 2.25 0 0 0 0-4.5Z',
    'M6 9.75a1.75 1.75 0 1 0 0 3.5a1.75 1.75 0 0 0 0-3.5Z',
    'M18 9.75a1.75 1.75 0 1 0 0 3.5a1.75 1.75 0 0 0 0-3.5Z',
    'M9.75 15.5a2 2 0 1 0 0 4a2 2 0 0 0 0-4Z',
    'M14.25 15.5a2 2 0 1 0 0 4a2 2 0 0 0 0-4Z',
    'M7.5 11.5h3',
    'M13.5 11.5h3',
    'M12 8.75v4',
    'M10.75 16.25 8.8 12.95',
    'M13.25 16.25 15.2 12.95',
  ],
  network: [
    'M5 6.5a1.75 1.75 0 1 0 0 3.5a1.75 1.75 0 0 0 0-3.5Z',
    'M19 5a2 2 0 1 0 0 4a2 2 0 0 0 0-4Z',
    'M8 17a2 2 0 1 0 0 4a2 2 0 0 0 0-4Z',
    'M16 16.5a1.75 1.75 0 1 0 0 3.5a1.75 1.75 0 0 0 0-3.5Z',
    'M6.65 9.75 9 17',
    'M7 8.25h10',
    'M17.55 9 16.8 16.75',
    'M9.65 18.55h4.7',
  ],
  flask: [
    'M10 3.75v4.5l-4.45 7.55A2.5 2.5 0 0 0 7.7 19.5h8.6a2.5 2.5 0 0 0 2.15-3.7L14 8.25v-4.5',
    'M9 8.25h6',
    'M8.5 14.5h7',
  ],
  sparkles: [
    'M12 4.5l1.35 4.05 4.05 1.35-4.05 1.35L12 15.3l-1.35-4.05-4.05-1.35 4.05-1.35Z',
    'M18.5 4v2',
    'M19.5 5h-2',
    'M5 16.5v2',
    'M6 17.5H4',
  ],
  user: [
    'M12 12a3.25 3.25 0 1 0 0-6.5a3.25 3.25 0 0 0 0 6.5Z',
    'M5.5 19.5a6.5 6.5 0 0 1 13 0',
  ],
  key: [
    'M9.25 12.25a3.25 3.25 0 1 1 6.5 0a3.25 3.25 0 0 1-6.5 0Z',
    'M15.75 12.25h3.75',
    'M17.75 12.25v2',
    'M19.5 12.25v1.25',
  ],
  mail: [
    'M4.5 7.5h15v9h-15Z',
    'M5.25 8.25 12 13.25l6.75-5',
  ],
  shield: [
    'M12 3.75 6.75 5.85v4.95c0 3.65 2.1 7 5.25 8.55c3.15-1.55 5.25-4.9 5.25-8.55V5.85Z',
    'M9.75 11.75 11.25 13.25 14.75 9.75',
  ],
}
