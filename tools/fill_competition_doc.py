from pathlib import Path

from docx import Document


SOURCE = Path(r"D:\qq_file\4C2026参赛作品提交要求\4C2026参赛作品提交要求\01 软件应用与开发作品提交要求\3 软件应用与开发类作品设计和开发文档模板（2026版）.docx")
OUTPUT = Path(r"D:\web\ai\docs\ResearchOS智能科研协作平台_设计和开发文档_2026版_修正版2.docx")


FIELD_VALUES = {
    6: "待提交时补充",
    7: "ResearchOS 智能科研协作平台",
    8: "V1.0",
    9: "2026-04-20",
}


SECTIONS = {
    49: (
        "本作品面向高校学生、课题组成员和科研助理，重点解决文献分散、协作记录割裂、摘要和问答重复劳动以及公式转写效率低的问题。"
        "当前常见工具如 Zotero、EndNote 更偏向文献管理，Notion 更偏向通用笔记，本作品则把项目、文献、评论、AI 对话和仪表盘放在同一工作台内，"
        "强调“上传即整理、阅读即讨论、讨论即沉淀”。作品核心功能包括账号认证、项目与成员管理、论文上传与检索、Markdown/PDF 预览、评论协作、流式研究对话、摘要/问答/LaTeX 辅助和统计看板。\n\n"
        "在性能与可用性上，系统要求支持 JWT 认证、文件上传、流式响应和浏览器端即时交互，并通过自动化测试保证主流程可回归；AI 生成结果仅作为辅助信息，最终结论仍由用户人工确认。"
    ),
    51: (
        "系统采用前后端分离架构。前端基于 Vue 3、Element Plus、ECharts、Marked、DOMPurify 和 pdfjs-dist，负责登录注册、仪表盘、文献库、论文预览与智能对话界面；"
        "后端基于 Spring Boot 3.0.2，整合 Spring Security、JWT、MyBatis、WebSocket 和 LangChain4j，负责认证、项目/论文/评论接口、流式聊天和 AI 工具调用；"
        "数据层以 MySQL 作为生产库，以 H2 作为测试库，文件内容落地到可配置的本地存储目录。\n\n"
        "模块划分为五个主要层次：认证与用户、项目与成员、论文与文件、评论与协作、AI 助手与仪表盘。前端通过 REST、multipart 上传、SSE 流式响应和 WebSocket 与后端交互，"
        "接口边界清晰，便于后续继续增加引用追踪、向量检索和协同标注。"
    ),
    53: (
        "界面设计围绕“科研工作台”展开。登录注册页采用左右分栏布局，左侧承载品牌和说明，右侧完成账号输入与模式切换；工作台首页以统计卡片、近期文献、"
        "7 天动态趋势和关键词图谱展示核心概览；文献库页面负责项目树、上传、搜索、重命名、删除与批注；论文预览区支持 Markdown 直显和 PDF 预览；"
        "智能对话区支持围绕当前项目或当前论文进行流式问答，右侧工具区提供摘要、问答、评论和 LaTeX 辅助入口。\n\n"
        "数据库设计以现有关系为中心，当前 schema.sql 包含 9 张表：users、projects、project_members、papers、paper_comments、paper_view_events、question_events、"
        "chat_sessions、chat_messages。其中文件和文本信息在 papers 表中适度冗余保存，例如 original_filename、storage_path、media_type、file_size、content_text 和 uploaded_by，"
        "便于直接做预览、搜索与 AI 分析；projects 与 project_members 负责成员协作关系；chat_sessions 与 chat_messages 负责流式对话留痕；"
        "paper_comments、paper_view_events 和 question_events 用于沉淀阅读、讨论和提问记录。"
    ),
    55: (
        "关键技术集中在三处。第一，流式对话采用 SSE/Fetch 增量读取，后端通过 ChatController 和 ChatService 输出逐 token 内容，前端用 ReadableStream 和 TextDecoder 逐段拼接，"
        "实现“先看到结果，再等完整回答”的体验。第二，AI 辅助能力通过 LangChain4j 1.12.2、langchain4j-open-ai 1.12.2 和 langchain4j-http-client-jdk 1.12.2 接入 DashScope 兼容接口，"
        "`app.ai.model-name` 当前配置为 `qwen-vl-plus`，用于研究对话、摘要、问答和 LaTeX 辅助生成；这一部分强调提示词约束和结果可验证，不把模型输出当作最终事实。第三，"
        "前端对 Markdown 渲染结果先经过 DOMPurify 再插入页面，并对 PDF 预览、协同消息和公式图片做独立处理，降低富文本和二进制内容带来的安全风险。\n\n"
        "AI 使用说明：开发和验证过程中使用了大模型接入能力来实现流式研究对话、论文摘要、基于文献问答和公式转 LaTeX；模型和工具链来自项目配置与依赖，不依赖人工伪造数据。"
        "结果验证方式是将 AI 输出与原文片段、评论内容和测试断言交叉比对，确保关键结论、引用和页面行为可追踪。"
    ),
    57: (
        "测试以自动化回归为主。后端集成测试 `PlatformFlowIntegrationTest` 覆盖了注册、登录、项目创建、论文上传、论文获取、评论创建与查询、AI 助手摘要与问答、LaTeX 辅助、"
        "库搜索和仪表盘概览，同时验证了未登录访问项目创建接口会返回 401。`ChatControllerTest` 与 `ChatServiceTest` 负责聊天流接口和消息编排，"
        "`PaperAssistantModelServiceTest` 验证文献助手的模型封装，`CollaborationEventServiceTest` 负责协作事件流转。\n\n"
        "前端侧的 `frontend/src/*.spec.js` 覆盖了认证内容、聊天流解析、引用定位、协同消息、评论内容、仪表盘图表、公式图片解析、文献预览和导航模型等工具函数。"
        "技术指标上，系统支持 JWT 安全控制、MySQL/H2 双环境切换、20MB 文件上传、前后端分离部署以及流式输出的渐进显示，适合持续扩展而不破坏现有主流程。"
    ),
    59: (
        "后端运行环境建议为 JDK 17 + Maven + MySQL 8.0，前端运行环境建议为 Node.js 18+。后端启动前需要准备数据库 `ai_research`，并配置 `APP_DB_URL`、"
        "`APP_DB_USERNAME`、`APP_DB_PASSWORD`、`APP_DB_DRIVER`、`APP_AI_API_KEY`、`APP_AI_BASE_URL`、`APP_AI_MODEL_NAME`、`APP_AI_REQUEST_TIMEOUT_SECONDS`、"
        "`APP_JWT_SECRET`、`APP_JWT_EXPIRATION_HOURS` 和 `APP_STORAGE_ROOT` 等环境变量；测试环境可直接使用 `src/test/resources/application.yml` 中的 H2 配置。\n\n"
        "典型安装流程为：1）初始化数据库并导入 `src/main/resources/schema.sql`；2）启动后端 `mvn spring-boot:run`；3）进入 `frontend` 目录执行 `npm install` 和 `npm run dev`；"
        "4）在浏览器中注册或登录账号，创建项目，上传论文，打开预览和评论，再进入智能对话区完成提问。常见使用路径是“登录 -> 创建项目 -> 上传论文 -> 查看预览 -> 发表评论 -> 调用 AI 工具 -> 在仪表盘查看近期活动”。"
    ),
    61: (
        "本作品的开发过程采用“先搭骨架、再补闭环”的方式推进：先把认证、项目、论文、评论、AI 助手和前端工作台拆成边界清晰的模块，再通过集成测试把它们串成完整流程。"
        "这样做的好处是，每一层都可以独立演进，后续增加引用追踪、向量检索、共享批注和移动端优化时，不必推翻现有结构。\n\n"
        "开发过程中最大的收获是把 AI 能力从“单点问答”整理成“可验证的工作流”。模型负责生成辅助内容，代码负责上下文、权限、预览和留痕，测试负责兜底，"
        "这样系统既保留了 AI 的效率，也避免了输出不可控的问题。后续升级方向包括更细粒度的文献检索、更完整的协同标注、更强的知识图谱分析以及更稳定的多端适配。"
    ),
}

REFERENCE_LINES = [
    "[1] Spring.Spring Boot 官方参考文档[EB/OL].https://docs.spring.io/spring-boot/docs/3.0.2/reference/htmlsingle/,2026-04-20.",
    "[2] Spring.Spring Boot Maven 插件参考指南[EB/OL].https://docs.spring.io/spring-boot/docs/3.0.2/maven-plugin/reference/html/,2026-04-20.",
    "[3] MyBatis.MyBatis Spring Boot Starter 快速开始[EB/OL].https://github.com/mybatis/spring-boot-starter/wiki/Quick-Start,2026-04-20.",
    "[4] Vue.js.Vue 3 官方文档[EB/OL].https://vuejs.org/,2026-04-20.",
    "[5] Element Plus.Element Plus 官方文档[EB/OL].https://element-plus.org/,2026-04-20.",
    "[6] LangChain4j.LangChain4j 官方文档[EB/OL].https://docs.langchain4j.dev/,2026-04-20.",
    "[7] DOMPurify.DOMPurify 官方文档[EB/OL].https://github.com/cure53/DOMPurify,2026-04-20.",
    "[8] Mozilla.pdf.js 官方文档[EB/OL].https://mozilla.github.io/pdf.js/,2026-04-20.",
    "[9] Apache ECharts.ECharts 手册[EB/OL].https://echarts.apache.org/handbook/en/get-started/,2026-04-20.",
    "[10] Oracle.MySQL 8.0 参考手册[EB/OL].https://dev.mysql.com/doc/refman/8.0/en/,2026-04-20.",
]


def main() -> None:
    doc = Document(str(SOURCE))

    for idx, value in FIELD_VALUES.items():
        para = doc.paragraphs[idx]
        if len(para.runs) >= 2:
            para.runs[1].text = value
        else:
            para.text = f"{para.text.split('：', 1)[0]}：{value}"

    for idx, text in SECTIONS.items():
        if idx < len(doc.paragraphs):
            doc.paragraphs[idx].text = text
            continue
        doc.add_paragraph(text)

    if len(doc.paragraphs) > 63:
        reference_anchor = doc.paragraphs[63]
        reference_anchor.text = REFERENCE_LINES[0]
        reference_anchor.alignment = 0
        for line in REFERENCE_LINES[1:]:
            p = doc.add_paragraph(line)
            p.alignment = 0
            p.paragraph_format.left_indent = None
            p.paragraph_format.first_line_indent = None
            p.paragraph_format.space_after = 0
            p.paragraph_format.space_before = 0

    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    doc.save(str(OUTPUT))
    print(OUTPUT)


if __name__ == "__main__":
    main()
