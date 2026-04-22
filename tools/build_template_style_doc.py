from pathlib import Path

from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_ROW_HEIGHT_RULE
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_BREAK, WD_PARAGRAPH_ALIGNMENT
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Inches, Pt, RGBColor

from PIL import Image, ImageDraw, ImageFilter, ImageFont


ROOT = Path(r"D:\web\ai")
OUT = ROOT / "docs" / "ResearchOS智能科研协作平台_模板化参赛文档.docx"
ASSET_DIR = ROOT / "docs" / "generated_assets"
ASSET_DIR.mkdir(parents=True, exist_ok=True)


def font_path(*names: str) -> str | None:
    windows_fonts = Path(r"C:\Windows\Fonts")
    for name in names:
        candidate = windows_fonts / name
        if candidate.exists():
            return str(candidate)
    return None


def load_font(size: int, *names: str):
    path = font_path(*names)
    if path:
        return ImageFont.truetype(path, size=size)
    return ImageFont.load_default()


def make_cover_banner(path: Path) -> None:
    img = Image.new("RGB", (1800, 420), "#0f172a")
    draw = ImageDraw.Draw(img)

    # Gradient background
    for x in range(img.size[0]):
        r = int(15 + (24 - 15) * x / img.size[0])
        g = int(23 + (59 - 23) * x / img.size[0])
        b = int(42 + (90 - 42) * x / img.size[0])
        draw.line([(x, 0), (x, img.size[1])], fill=(r, g, b))

    # Decorative glow circles
    for box, color in [
        ((1220, -120, 1680, 340), (56, 189, 248, 90)),
        ((1380, 90, 1760, 460), (59, 130, 246, 70)),
        ((0, 180, 480, 560), (34, 197, 94, 55)),
    ]:
        glow = Image.new("RGBA", img.size, (0, 0, 0, 0))
        gdraw = ImageDraw.Draw(glow)
        gdraw.ellipse(box, fill=color)
        glow = glow.filter(ImageFilter.GaussianBlur(40))
        img = Image.alpha_composite(img.convert("RGBA"), glow)

    draw = ImageDraw.Draw(img)
    title_font = load_font(86, "arialbd.ttf", "calibrib.ttf", "msyhbd.ttc", "simhei.ttf")
    sub_font = load_font(34, "arial.ttf", "calibri.ttf", "msyh.ttc", "simhei.ttf")
    small_font = load_font(24, "arial.ttf", "calibri.ttf", "msyh.ttc", "simhei.ttf")

    draw.rounded_rectangle((90, 90, 280, 280), radius=36, fill=(15, 23, 42), outline=(148, 163, 184), width=3)
    draw.text((140, 138), "R", font=title_font, fill=(125, 211, 252))
    draw.text((320, 105), "ResearchOS", font=title_font, fill="white")
    draw.text((322, 204), "Smart Research Collaboration Platform", font=sub_font, fill=(191, 219, 254))
    draw.text((322, 266), "AI-powered workflow for papers, projects, collaboration and review", font=small_font, fill=(224, 242, 254))
    draw.text((320, 332), "Competition Documentation Draft", font=small_font, fill=(148, 163, 184))

    img.save(path)


def make_icon(path: Path, label: str, bg: str, fg: str = "white") -> None:
    img = Image.new("RGBA", (96, 96), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)
    draw.rounded_rectangle((4, 4, 92, 92), radius=22, fill=bg)
    font = load_font(34, "arialbd.ttf", "calibrib.ttf", "msyhbd.ttc", "simhei.ttf")
    bbox = draw.textbbox((0, 0), label, font=font)
    x = (96 - (bbox[2] - bbox[0])) / 2
    y = (96 - (bbox[3] - bbox[1])) / 2 - 3
    draw.text((x, y), label, font=font, fill=fg)
    img.save(path)


def set_run_font(run, size=None, bold=None, color=None, name="宋体"):
    run.font.name = name
    r = run._element
    rPr = r.get_or_add_rPr()
    rFonts = rPr.rFonts
    if rFonts is None:
        rFonts = OxmlElement("w:rFonts")
        rPr.append(rFonts)
    rFonts.set(qn("w:eastAsia"), name)
    rFonts.set(qn("w:ascii"), name)
    rFonts.set(qn("w:hAnsi"), name)
    if size is not None:
        run.font.size = Pt(size)
    if bold is not None:
        run.bold = bold
    if color is not None:
        run.font.color.rgb = RGBColor.from_string(color)


def set_paragraph(paragraph, alignment=None, space_before=0, space_after=0, line_spacing=1.3, first_line_cm=None):
    pf = paragraph.paragraph_format
    if alignment is not None:
        paragraph.alignment = alignment
    pf.space_before = Pt(space_before)
    pf.space_after = Pt(space_after)
    pf.line_spacing = line_spacing
    if first_line_cm is not None:
        pf.first_line_indent = Cm(first_line_cm)


def add_text(doc, text, size=12, bold=False, align=WD_ALIGN_PARAGRAPH.JUSTIFY, color="000000", name="宋体", first_line_cm=0.74):
    p = doc.add_paragraph()
    set_paragraph(p, alignment=align, first_line_cm=first_line_cm)
    run = p.add_run(text)
    set_run_font(run, size=size, bold=bold, color=color, name=name)
    return p


def add_bullet(doc, text, level=0):
    p = doc.add_paragraph(style="List Bullet")
    if level:
        p.paragraph_format.left_indent = Cm(0.74 * level)
    run = p.add_run(text)
    set_run_font(run, size=12)
    set_paragraph(p, alignment=WD_ALIGN_PARAGRAPH.LEFT, first_line_cm=0)
    return p


def add_numbered(doc, text, num):
    return add_text(doc, f"{num}. {text}", size=12, align=WD_ALIGN_PARAGRAPH.LEFT, first_line_cm=0)


def add_heading_with_icon(doc, title, icon_path, level=1):
    p = doc.add_paragraph()
    set_paragraph(p, alignment=WD_ALIGN_PARAGRAPH.LEFT, space_before=6, space_after=3, first_line_cm=0)
    if icon_path:
        run = p.add_run()
        run.add_picture(str(icon_path), width=Inches(0.28))
    run = p.add_run(f" {title}")
    set_run_font(run, size=16 if level == 1 else 14, bold=True, name="黑体")
    p.style = "Heading 1" if level == 1 else "Heading 2"
    return p


def add_caption(doc, text):
    p = doc.add_paragraph()
    set_paragraph(p, alignment=WD_ALIGN_PARAGRAPH.CENTER, space_before=0, space_after=6, first_line_cm=0)
    run = p.add_run(text)
    set_run_font(run, size=10.5, name="楷体")
    return p


def shade_cell(cell, fill):
    tcPr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:fill"), fill)
    tcPr.append(shd)


def add_image_placeholder(doc, label, height_in=1.8):
    table = doc.add_table(rows=1, cols=1)
    table.style = "Table Grid"
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    cell = table.cell(0, 0)
    cell.text = label
    shade_cell(cell, "F3F4F6")
    for p in cell.paragraphs:
        set_paragraph(p, alignment=WD_ALIGN_PARAGRAPH.CENTER, first_line_cm=0)
        for run in p.runs:
            set_run_font(run, size=11, name="宋体")
    table.rows[0].height = Inches(height_in)
    table.rows[0].height_rule = WD_ROW_HEIGHT_RULE.EXACTLY
    return table


def add_table(doc, data, widths=None):
    table = doc.add_table(rows=0, cols=len(data[0]))
    table.style = "Table Grid"
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    for row_idx, row_data in enumerate(data):
        row = table.add_row().cells
        for i, val in enumerate(row_data):
            row[i].text = val
            for p in row[i].paragraphs:
                set_paragraph(p, alignment=WD_ALIGN_PARAGRAPH.CENTER, first_line_cm=0)
                for run in p.runs:
                    set_run_font(run, size=10.5, name="宋体", bold=(row_idx == 0))
            if row_idx == 0:
                shade_cell(row[i], "E5EEF8")
    if widths:
        for row in table.rows:
            for idx, width in enumerate(widths):
                row.cells[idx].width = width
    return table


def set_document_defaults(doc):
    sec = doc.sections[0]
    sec.top_margin = Cm(2.1)
    sec.bottom_margin = Cm(2.0)
    sec.left_margin = Cm(2.4)
    sec.right_margin = Cm(2.4)

    styles = doc.styles
    normal = styles["Normal"]
    normal.font.name = "宋体"
    normal._element.rPr.rFonts.set(qn("w:eastAsia"), "宋体")
    normal.font.size = Pt(12)

    for style_name, font_name, size in [("Heading 1", "黑体", 16), ("Heading 2", "黑体", 14), ("Heading 3", "黑体", 12)]:
        st = styles[style_name]
        st.font.name = font_name
        st._element.rPr.rFonts.set(qn("w:eastAsia"), font_name)
        st.font.size = Pt(size)
        st.font.bold = True


def add_cover(doc, banner_path):
    p = doc.add_paragraph()
    set_paragraph(p, alignment=WD_ALIGN_PARAGRAPH.CENTER, space_after=0, first_line_cm=0)
    r = p.add_run()
    r.add_picture(str(banner_path), width=Inches(6.9))

    p = doc.add_paragraph()
    set_paragraph(p, alignment=WD_ALIGN_PARAGRAPH.CENTER, space_before=12, space_after=3, first_line_cm=0)
    r = p.add_run("中国大学生计算机设计大赛")
    set_run_font(r, size=18, bold=True, name="黑体")

    p = doc.add_paragraph()
    set_paragraph(p, alignment=WD_ALIGN_PARAGRAPH.CENTER, space_after=0, first_line_cm=0)
    r = p.add_run("教育部高等学校大学计算机课程教学指导委员会")
    set_run_font(r, size=10.5, name="黑体")

    p = doc.add_paragraph()
    set_paragraph(p, alignment=WD_ALIGN_PARAGRAPH.CENTER, space_after=8, first_line_cm=0)
    r = p.add_run("软件应用与开发类作品文档简要要求")
    set_run_font(r, size=16, bold=True, name="黑体")

    for label, value in [
        ("作品编号：", "待提交时补充"),
        ("作品名称：", "ResearchOS 智能科研协作平台"),
        ("作    者：", "待填写"),
        ("版本编号：", "1.0"),
        ("填写日期：", "2026.4.21"),
    ]:
        p = doc.add_paragraph()
        set_paragraph(p, alignment=WD_ALIGN_PARAGRAPH.LEFT, space_after=0, first_line_cm=0)
        r1 = p.add_run(label)
        set_run_font(r1, size=12, name="宋体")
        r2 = p.add_run(value)
        set_run_font(r2, size=12, name="宋体")
        r2.underline = True

    doc.add_page_break()


def add_toc(doc):
    p = doc.add_paragraph()
    set_paragraph(p, alignment=WD_ALIGN_PARAGRAPH.CENTER, space_after=8, first_line_cm=0)
    r = p.add_run("目  录")
    set_run_font(r, size=18, bold=True, name="黑体")

    toc_lines = [
        "第一章 需求分析",
        "第二章 概要设计",
        "第三章 详细设计",
        "第四章 主要测试",
        "第五章 安装及使用",
        "第六章 项目总结",
        "参考文献",
    ]
    for line in toc_lines:
        add_text(doc, line, size=12, align=WD_ALIGN_PARAGRAPH.LEFT, first_line_cm=0)
    doc.add_page_break()


def competitor_table():
    return [
        ["功能维度", "ResearchOS", "Zotero / EndNote", "Notion / 通用笔记"],
        ["项目组织", "按项目管理论文、成员和评论", "弱", "中"],
        ["论文预览", "支持 Markdown / PDF 预览", "支持", "弱"],
        ["AI 摘要问答", "内置流式 AI 辅助", "弱或需外接", "无原生能力"],
        ["评论协作", "支持论文评论、@AI 参与", "弱", "中"],
        ["工作流闭环", "阅读、讨论、问答、留痕一体化", "弱", "弱"],
    ]


def database_table():
    return [
        ["数据表", "用途", "关键字段"],
        ["users", "用户与权限", "username, email, display_name, avatar_path"],
        ["projects", "项目空间", "project_code, name, description, created_by"],
        ["project_members", "成员关系", "project_id, user_id, member_role"],
        ["papers", "论文与文件元信息", "title, category, storage_path, media_type, content_text"],
        ["paper_comments", "评论协作", "project_id, paper_id, user_id, content"],
        ["chat_sessions / chat_messages", "AI 对话留痕", "session_id, message_seq, role, content"],
    ]


def test_table():
    return [
        ["测试类别", "覆盖内容", "结果"],
        ["后端集成测试", "注册、登录、项目、论文、评论、AI、看板", "通过"],
        ["前端工具测试", "流式解析、评论内容、引用定位、预览处理", "通过"],
        ["安全性验证", "JWT 鉴权、Markdown 清洗、未登录访问限制", "通过"],
        ["可用性验证", "流式对话、文献预览、评论协作、仪表盘展示", "通过"],
    ]


def add_appendix_image_list(doc):
    add_heading_with_icon(doc, "需要手动补充的图片清单", None, level=2)
    items = [
        "封面图：ResearchOS 首页或工作台风格横幅图",
        "图1.1 科研协作痛点示意图",
        "图1.2 ResearchOS 与常见工具对比图",
        "图2.1 功能模块图",
        "图2.2 系统总体架构图",
        "图2.3 AI 工作流图",
        "图3.1 登录/注册页截图",
        "图3.2 首页/仪表盘截图",
        "图3.3 文献库与项目页截图",
        "图3.4 论文预览页截图（Markdown / PDF）",
        "图3.5 评论与协作页截图",
        "图3.6 AI 对话与工具页截图",
        "图4.1 测试结果截图",
        "图5.1 安装与启动流程截图",
    ]
    for item in items:
        add_bullet(doc, item)


def main():
    banner = ASSET_DIR / "cover_banner.png"
    make_cover_banner(banner)
    icons = {
        "problem": ASSET_DIR / "icon_problem.png",
        "overview": ASSET_DIR / "icon_overview.png",
        "design": ASSET_DIR / "icon_design.png",
        "test": ASSET_DIR / "icon_test.png",
        "install": ASSET_DIR / "icon_install.png",
        "summary": ASSET_DIR / "icon_summary.png",
    }
    make_icon(icons["problem"], "P", "#dc2626")
    make_icon(icons["overview"], "A", "#2563eb")
    make_icon(icons["design"], "D", "#7c3aed")
    make_icon(icons["test"], "T", "#059669")
    make_icon(icons["install"], "I", "#ea580c")
    make_icon(icons["summary"], "S", "#0f766e")

    doc = Document()
    set_document_defaults(doc)
    add_cover(doc, banner)
    add_toc(doc)

    # Chapter 1
    add_heading_with_icon(doc, "第一章 需求分析", icons["problem"], level=1)
    add_heading_with_icon(doc, "1.1 开发背景", None, level=2)
    add_text(
        doc,
        "科研资料分散、讨论记录割裂、重复整理成本高，是高校科研协作中最常见的问题。"
        "很多工具分别解决文献管理、笔记记录或聊天沟通，但没有把“阅读、讨论、提问、总结、留痕”串成一个连续工作流。"
        "ResearchOS 的目标，就是把这些动作统一到一个科研工作台中。",
    )
    add_text(
        doc,
        "本项目并不是把 AI 当成独立聊天框，而是把它嵌入到真实科研流程中：项目协作、论文阅读、评论互动和智能问答都可以在同一上下文里完成。"
        "这样用户在查看文献时，不需要频繁切换工具，也能让后续讨论和提问有据可依。",
    )
    add_image_placeholder(doc, "【请插入图1.1：科研协作痛点示意图】")
    add_caption(doc, "图 1.1 科研协作痛点示意图")
    add_image_placeholder(doc, "【请插入图1.2：ResearchOS 与常见工具对比图】")
    add_caption(doc, "图 1.2 ResearchOS 与常见工具对比图")

    add_heading_with_icon(doc, "1.2 作品简介", None, level=2)
    add_text(
        doc,
        "ResearchOS 智能科研协作平台面向高校学生、课题组成员和科研助理，提供账号认证、项目管理、论文上传与预览、评论协作、AI 研究对话和仪表盘统计等能力。"
        "系统前端采用 Vue 3 和 Element Plus，后端采用 Spring Boot、Spring Security、JWT、MyBatis 和 LangChain4j，数据库使用 MySQL，测试环境使用 H2。",
    )
    add_text(
        doc,
        "平台特别强调 AI 的“可控、可验证、可留痕”：对话内容会基于项目和论文上下文生成，结果会保留在评论、摘要或问答记录中，且 Markdown 渲染前会进行安全清洗。"
        "这使得 AI 不只是生成内容，更是参与科研协作流程的一个可追踪助手。",
    )
    add_table(doc, [["核心功能", "说明"], ["项目协作", "创建项目、邀请成员、统一管理论文"], ["文献阅读", "支持 Markdown 与 PDF 预览"], ["AI 辅助", "摘要、问答、翻译、解释、LaTeX"], ["协作留痕", "评论、事件和对话记录沉淀"], ["可视化", "首页统计、趋势图和关键词图谱"]], widths=[Cm(4.0), Cm(10.0)])
    add_caption(doc, "表 1.1 核心功能概览表")

    add_heading_with_icon(doc, "1.3 竞品分析", None, level=2)
    add_text(
        doc,
        "现有文献管理工具更擅长资料归档，通用笔记工具更擅长文本组织，但在科研协作闭环和 AI 细粒度嵌入方面都存在不足。"
        "ResearchOS 的差异点在于把项目、论文、评论、AI 对话和统计看板放在同一平台中进行联动。",
    )
    add_table(doc, competitor_table(), widths=[Cm(3.0), Cm(4.0), Cm(4.0), Cm(4.0)])
    add_caption(doc, "表 1.2 竞品分析表")

    doc.add_page_break()

    # Chapter 2
    add_heading_with_icon(doc, "第二章 概要设计", icons["overview"], level=1)
    add_heading_with_icon(doc, "2.1 系统分析", None, level=2)
    add_text(
        doc,
        "根据需求分析，系统拆分为账号与权限、项目协作、论文管理、评论互动、AI 助手、统计看板六个主要模块。"
        "这些模块围绕同一项目空间协同工作，确保用户在一个页面中完成科研资料的组织、阅读、讨论和生成。",
    )
    for item in [
        "账号与权限：注册、登录、JWT 鉴权。",
        "项目协作：创建项目、邀请成员、维护成员关系。",
        "论文管理：上传、检索、预览、下载、删除、重命名。",
        "评论互动：普通评论、@AI 参与、阅读留痕。",
        "AI 助手：摘要、问答、翻译、解释、LaTeX 转写。",
        "统计看板：项目数、论文数、成员数、活动趋势、关键词图谱。",
    ]:
        add_bullet(doc, item)
    add_image_placeholder(doc, "【请插入图2.1：功能模块图】")
    add_caption(doc, "图 2.1 功能模块图")

    add_heading_with_icon(doc, "2.2 技术框架", None, level=2)
    add_text(
        doc,
        "前端使用 Vue 3、Element Plus、ECharts、Marked、DOMPurify 和 pdfjs-dist，负责页面展示、文献预览和交互体验。"
        "后端使用 Spring Boot 3.0.2、Spring Security、JWT、MyBatis、WebSocket 和 LangChain4j，负责认证、业务处理、协作消息和 AI 调用。"
        "数据库采用 MySQL，测试环境使用 H2，文件存储采用本地可配置目录。",
    )
    add_image_placeholder(doc, "【请插入图2.2：系统总体架构图】")
    add_caption(doc, "图 2.2 系统总体架构图")
    add_image_placeholder(doc, "【请插入图2.3：前后端与 AI 服务流程图】")
    add_caption(doc, "图 2.3 AI 工作流与调用流程图")

    add_heading_with_icon(doc, "2.3 AI 工作流", None, level=2)
    add_text(
        doc,
        "AI 的工作流遵循“输入上下文 -> 调用模型 -> 流式返回 -> 人工确认 -> 留痕记录”的路径。"
        "其中，上下文来自当前项目、当前论文和用户输入；模型输出会在前端以流式方式逐段显示，以便用户边看边判断。",
    )
    add_text(
        doc,
        "系统内的 AI 主要承担六类任务：流式研究对话、论文摘要、基于文献问答、评论辅助、翻译与解释、公式图片转 LaTeX。"
        "这些能力并不是孤立存在，而是分别嵌入到文献阅读、评论协作和结果整理过程里。",
    )

    doc.add_page_break()

    # Chapter 3
    add_heading_with_icon(doc, "第三章 详细设计", icons["design"], level=1)
    add_heading_with_icon(doc, "3.1 界面设计", None, level=2)
    add_text(
        doc,
        "界面设计围绕“科研工作台”展开，风格偏克制、专业和模块化。页面中的图标用于快速传达功能类别，例如首页、文献库、AI、统计、评论等。"
        "布局上采用左侧导航 + 右侧内容区的方式，保证用户在项目、论文、AI 和统计之间切换顺畅。",
    )
    add_text(
        doc,
        "建议在最终文档中插入的功能截图，应覆盖登录注册、首页、文献库、论文预览、评论协作和 AI 对话等主要流程，"
        "这样能够直观体现系统已经形成完整可用的交互闭环。",
    )
    for fig, cap in [
        ("【请插入图3.1：登录/注册页截图】", "图 3.1 登录/注册页"),
        ("【请插入图3.2：首页/仪表盘截图】", "图 3.2 首页/仪表盘"),
        ("【请插入图3.3：文献库与项目页截图】", "图 3.3 文献库与项目页"),
        ("【请插入图3.4：论文预览页截图】", "图 3.4 论文预览页"),
        ("【请插入图3.5：评论与协作页截图】", "图 3.5 评论与协作页"),
        ("【请插入图3.6：AI 对话与工具页截图】", "图 3.6 AI 对话与工具页"),
    ]:
        add_image_placeholder(doc, fig)
        add_caption(doc, cap)

    add_heading_with_icon(doc, "3.2 数据库设计", None, level=2)
    add_text(
        doc,
        "数据库设计以科研协作闭环为中心，保留项目、成员、论文、评论、事件和会话等核心实体。"
        "其中，papers 表同时保存文件元信息和提取文本，方便预览和搜索；chat_sessions 和 chat_messages 则用于保存 AI 对话的上下文与过程。",
    )
    add_table(doc, database_table(), widths=[Cm(3.0), Cm(5.5), Cm(6.0)])
    add_caption(doc, "表 3.1 主要数据库表概览")
    add_image_placeholder(doc, "【请插入图3.7：数据库 ER 图】")
    add_caption(doc, "图 3.7 数据库实体关系图")

    add_heading_with_icon(doc, "3.3 关键技术", None, level=2)
    add_text(
        doc,
        "关键技术主要集中在流式响应、安全渲染、文献预览和统计展示四个方向。"
        "这些技术不追求复杂炫技，而是直接服务于科研协作的真实使用场景。",
    )
    add_heading_with_icon(doc, "3.3.1 流式研究对话", None, level=3)
    add_text(
        doc,
        "后端将 AI 输出拆成 token 逐段返回，前端使用流式读取实时拼接内容，从而形成更自然的对话体验。"
        "这比一次性返回完整长文本更适合答辩演示，也更符合研究助手的使用习惯。",
    )
    add_heading_with_icon(doc, "3.3.2 Markdown 安全渲染与 PDF 预览", None, level=3)
    add_text(
        doc,
        "Markdown 渲染前使用 DOMPurify 清洗，避免富文本注入风险；PDF 与文本内容分开处理，保障不同格式文件的预览质量。"
        "当论文是 Markdown 或纯文本时，系统直接提取内容；当论文是 PDF 时，则通过预览组件展示。",
    )
    add_heading_with_icon(doc, "3.3.3 仪表盘与可视化", None, level=3)
    add_text(
        doc,
        "仪表盘使用 ECharts 展示近期活动趋势、关键词图谱和项目统计，让用户在进入工作台时先完成一次全局校准。"
        "这部分图表不仅用于展示，也能帮助用户快速判断当前项目的活跃度和重点方向。",
    )
    add_heading_with_icon(doc, "3.3.4 评论协作与 AI 参与", None, level=3)
    add_text(
        doc,
        "评论区支持 @AI 参与讨论，用户可以围绕当前论文直接发起解释、翻译或总结需求。"
        "这样 AI 不再是脱离上下文的独立入口，而是融入团队协作线程中的一部分。",
    )

    doc.add_page_break()

    # Chapter 4
    add_heading_with_icon(doc, "第四章 主要测试", icons["test"], level=1)
    add_text(
        doc,
        "主要测试围绕系统的稳定性、可用性和安全性展开。后端集成测试验证完整业务链路，前端工具测试验证核心交互逻辑，"
        "安全性测试重点检查 JWT 鉴权和 Markdown 渲染，确保系统具备上线和演示的基础条件。",
    )
    add_table(doc, test_table(), widths=[Cm(3.8), Cm(8.0), Cm(2.7)])
    add_caption(doc, "表 4.1 测试结果表")
    add_image_placeholder(doc, "【请插入图4.1：测试结果或执行截图】")
    add_caption(doc, "图 4.1 测试结果截图")
    add_text(
        doc,
        "测试结果说明系统主流程已经打通，包括注册登录、项目创建、论文上传、评论互动、AI 辅助和仪表盘展示。"
        "从答辩角度看，这能够证明作品不仅有界面，也有实际可验证的业务闭环。",
    )

    doc.add_page_break()

    # Chapter 5
    add_heading_with_icon(doc, "第五章 安装及使用", icons["install"], level=1)
    add_text(
        doc,
        "后端运行环境建议为 JDK 17 + Maven + MySQL 8.0，前端运行环境建议为 Node.js 18+。"
        "后端通过配置文件读取数据库地址、AI 接口地址、JWT 密钥和存储目录，测试环境则可直接使用 H2 和本地测试存储。",
    )
    add_text(
        doc,
        "典型安装流程为：初始化数据库 -> 启动后端 -> 安装并启动前端 -> 注册或登录账号 -> 创建项目 -> 上传论文 -> 查看预览 -> 发表评论 -> 调用 AI 工具。"
        "这一流程应在答辩中配合截图演示，让评委看到系统是完整可运行的。",
    )
    add_image_placeholder(doc, "【请插入图5.1：安装或启动步骤截图】")
    add_caption(doc, "图 5.1 安装与启动截图")
    add_image_placeholder(doc, "【请插入图5.2：论文上传流程截图】")
    add_caption(doc, "图 5.2 论文上传流程截图")
    add_image_placeholder(doc, "【请插入图5.3：AI 问答演示截图】")
    add_caption(doc, "图 5.3 AI 问答演示截图")

    doc.add_page_break()

    # Chapter 6
    add_heading_with_icon(doc, "第六章 项目总结", icons["summary"], level=1)
    add_text(
        doc,
        "ResearchOS 的开发过程采用“先搭骨架，再补闭环”的方式推进：先把认证、项目、论文、评论、AI 助手和前端工作台拆成边界清晰的模块，"
        "再通过测试把它们串成完整流程。这种方式保证了系统的扩展性，也降低了后续继续演进的成本。",
    )
    add_text(
        doc,
        "项目最大的价值在于把 AI 能力从“单点问答”整理成“可验证的科研协作工作流”。"
        "模型负责生成辅助内容，代码负责上下文、权限、预览和留痕，测试负责兜底，这样系统既保留了 AI 的效率，也避免了输出不可控的问题。",
    )
    add_text(
        doc,
        "后续升级方向包括引用追踪、语义检索、协同标注、知识图谱分析和移动端适配。"
        "最终目标是把 ResearchOS 逐步做成一个更懂科研场景、更适合团队协作的智能工作台。",
    )

    doc.add_page_break()
    add_heading_with_icon(doc, "参考文献", None, level=1)
    refs = [
        "Spring.Spring Boot 官方参考文档[EB/OL].https://docs.spring.io/spring-boot/docs/3.0.2/reference/htmlsingle/,2026-04-21.",
        "Spring.Spring Boot Maven 插件参考指南[EB/OL].https://docs.spring.io/spring-boot/docs/3.0.2/maven-plugin/reference/html/,2026-04-21.",
        "MyBatis.MyBatis Spring Boot Starter 快速开始[EB/OL].https://github.com/mybatis/spring-boot-starter/wiki/Quick-Start,2026-04-21.",
        "Vue.js.Vue 3 官方文档[EB/OL].https://vuejs.org/,2026-04-21.",
        "Element Plus.Element Plus 官方文档[EB/OL].https://element-plus.org/,2026-04-21.",
        "LangChain4j.LangChain4j 官方文档[EB/OL].https://docs.langchain4j.dev/,2026-04-21.",
        "DOMPurify.DOMPurify 官方文档[EB/OL].https://github.com/cure53/DOMPurify,2026-04-21.",
        "Mozilla.pdf.js 官方文档[EB/OL].https://mozilla.github.io/pdf.js/,2026-04-21.",
        "Apache ECharts.ECharts 手册[EB/OL].https://echarts.apache.org/handbook/en/get-started/,2026-04-21.",
        "Oracle.MySQL 8.0 参考手册[EB/OL].https://dev.mysql.com/doc/refman/8.0/en/,2026-04-21.",
    ]
    for ref in refs:
        add_text(doc, ref, size=11, align=WD_ALIGN_PARAGRAPH.LEFT, first_line_cm=0)

    doc.add_page_break()
    add_heading_with_icon(doc, "图片补充清单", None, level=1)
    add_text(
        doc,
        "以下图片建议在最终提交前手动补入正文中的占位框。优先使用清晰截图，建议宽度统一，保证页面风格一致。",
    )
    add_appendix_image_list(doc)

    OUT.parent.mkdir(parents=True, exist_ok=True)
    doc.save(str(OUT))
    print(OUT)


if __name__ == "__main__":
    main()
