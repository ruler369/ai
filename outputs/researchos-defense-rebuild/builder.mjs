// Node-oriented editable pro deck builder.
// Run this after editing SLIDES, SOURCES, and layout functions.
// The init script installs a sibling node_modules/@oai/artifact-tool package link
// and package.json with type=module for shell-run eval builders. Run with the
// Node executable from Codex workspace dependencies or the platform-appropriate
// command emitted by the init script.
// Do not use pnpm exec from the repo root or any Node binary whose module
// lookup cannot resolve the builder's sibling node_modules/@oai/artifact-tool.

const fs = await import("node:fs/promises");
const path = await import("node:path");
const { Presentation, PresentationFile } = await import("@oai/artifact-tool");

const W = 1280;
const H = 720;

const DECK_ID = "researchos-defense-rebuild";
const OUT_DIR = "D:\\web\\ai\\outputs\\researchos-defense-rebuild";
const REF_DIR = "D:\\web\\ai\\outputs\\researchos-defense-rebuild\\tmp\\slides\\pro-reference-images";
const SCRATCH_DIR = path.resolve(process.env.PPTX_SCRATCH_DIR || path.join("tmp", "slides", DECK_ID));
const PREVIEW_DIR = path.join(SCRATCH_DIR, "preview");
const VERIFICATION_DIR = path.join(SCRATCH_DIR, "verification");
const INSPECT_PATH = path.join(SCRATCH_DIR, "inspect.ndjson");
const MAX_RENDER_VERIFY_LOOPS = 3;

const INK = "#10263C";
const GRAPHITE = "#526173";
const MUTED = "#738396";
const PAPER = "#F6F8FB";
const PAPER_96 = "#FFFFFFF2";
const WHITE = "#FFFFFF";
const NAVY = "#0E2341";
const NAVY_2 = "#173A63";
const BLUE = "#1F6FEB";
const TEAL = "#1D9E8A";
const GREEN = "#1BAA68";
const ORANGE = "#F39C3D";
const RED = "#E76F51";
const GOLD = "#D7A83D";
const SOFT_BLUE = "#EAF3FF";
const SOFT_TEAL = "#E8FAF6";
const SOFT_GREEN = "#E9F7EF";
const SOFT_ORANGE = "#FFF3E7";
const SOFT_RED = "#FDECEC";
const TRANSPARENT = "#00000000";

const TITLE_FACE = "Microsoft YaHei";
const BODY_FACE = "Microsoft YaHei";
const MONO_FACE = "Consolas";

const FALLBACK_PLATE_DATA_URL =
  "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/p9sAAAAASUVORK5CYII=";

const SOURCES = {
  overview: "D:/web/ai/docs/notebooklm_uploads/01_项目概述与答辩主线.md",
  architecture: "D:/web/ai/docs/notebooklm_uploads/02_系统架构与AI工作流.md",
  schema: "D:/web/ai/src/main/resources/schema.sql",
  interface: "D:/web/ai/docs/notebooklm_uploads/04_界面与核心流程说明.md",
  testing: "D:/web/ai/docs/notebooklm_uploads/05_测试与验证说明.md",
  codebase: "D:/web/ai/src/main/java/org/example/ai",
  frontend: "D:/web/ai/frontend/src",
};

const SLIDES = [
  {
    section: "封面",
    title: "ResearchOS 智能科研协作平台",
    subtitle: "面向科研协作场景的 AI 工作台",
    kicker: "中国大学生计算机设计大赛答辩",
    highlight: "文献管理 · 项目协作 · 流式对话 · 论文智能辅助",
    callouts: ["统一工作台", "上下文可控", "结果可验证"],
    notes: "封面页只建立方向感：强调这是面向科研协作的 AI 工作台，不是通用聊天机器人。",
    sources: ["overview"],
  },
  {
    section: "痛点",
    title: "科研协作的真实痛点",
    subtitle: "ResearchOS 解决的不是单一功能，而是完整工作流的断裂。",
    cards: [
      {
        title: "文献分散",
        body: "检索、下载、整理分散在多个平台\n资料沉淀成本高，重复劳动多。",
        accent: RED,
      },
      {
        title: "上下文断裂",
        body: "讨论脱离原文，结论难追踪\n批注、问答、摘要很难统一承载。",
        accent: ORANGE,
      },
      {
        title: "重复操作",
        body: "摘要、翻译、问答、公式转写\n每次都要重新整理同一份内容。",
        accent: BLUE,
      },
      {
        title: "留痕困难",
        body: "研究过程容易散落在聊天记录里\n后续复盘和协作接手都不方便。",
        accent: TEAL,
      },
    ],
    notes: "痛点页要先讲现象，再落到为什么需要统一工作台。避免一上来堆技术名词。",
    sources: ["overview", "interface"],
  },
  {
    section: "定位",
    title: "项目定位与目标用户",
    subtitle: "不是通用聊天机器人，而是科研协作平台 + AI 助手。",
    users: [
      {
        title: "高校学生",
        body: "用于课程论文、科研入门\n和文献阅读理解。",
        accent: BLUE,
      },
      {
        title: "课题组成员",
        body: "用于团队协作、文献共享\n讨论批注和研究记录。",
        accent: TEAL,
      },
      {
        title: "科研助理",
        body: "用于资料归档、摘要生成\n以及问答辅助。",
        accent: GREEN,
      },
    ],
    compare: [
      ["维度", "通用聊天工具", "ResearchOS"],
      ["输入", "泛化提问", "项目 / 论文上下文"],
      ["输出", "即时回复", "摘要 / 问答 / 留痕"],
      ["验证", "依赖用户手动确认", "可回到原文、评论、测试中校验"],
      ["组织方式", "以会话为中心", "以项目为中心"],
    ],
    notes: "定位页要把边界说清楚：AI 是科研流程中的助手，不是替代人工判断的结论生成器。",
    sources: ["overview", "architecture"],
  },
  {
    section: "架构",
    title: "系统总体架构",
    subtitle: "前端、后端、AI、数据和文件存储共同支撑同一工作流。",
    layers: [
      {
        title: "前端层",
        body: "Vue 3 + Element Plus + ECharts\nMarkdown 渲染、PDF 预览、页面交互。",
        accent: BLUE,
      },
      {
        title: "服务层",
        body: "Spring Boot + Security + JWT\nMyBatis + WebSocket 负责核心业务与协作。",
        accent: TEAL,
      },
      {
        title: "AI 层",
        body: "LangChain4j + OpenAI 兼容模型\n支持 SSE 流式研究对话。",
        accent: ORANGE,
      },
      {
        title: "数据层",
        body: "MySQL 生产库，H2 测试库\n论文文件采用本地存储，数据库保存元信息。",
        accent: GREEN,
      },
    ],
    protocols: ["REST", "multipart 上传", "SSE 流式返回", "WebSocket 协作消息"],
    notes: "架构页强调分层和交互方式，不要只罗列技术名词，要说明它们分别承担什么角色。",
    sources: ["architecture", "codebase", "schema"],
  },
  {
    section: "功能",
    title: "核心功能模块",
    subtitle: "围绕“项目 - 文献 - 讨论 - 看板”构建科研协作闭环。",
    features: [
      {
        title: "认证与权限",
        body: "注册 / 登录 / JWT 鉴权\n受限接口访问控制。",
        accent: RED,
      },
      {
        title: "项目管理",
        body: "创建 / 重命名 / 删除\n成员邀请与协作管理。",
        accent: BLUE,
      },
      {
        title: "文献库",
        body: "上传 / 分类 / 搜索\n重命名 / 删除 / 下载。",
        accent: TEAL,
      },
      {
        title: "论文预览",
        body: "Markdown 直显\nPDF 预览两种方式。",
        accent: ORANGE,
      },
      {
        title: "评论协作",
        body: "普通评论、@AI、阅读留痕\n把讨论和原文连接起来。",
        accent: GREEN,
      },
      {
        title: "仪表盘",
        body: "项目数量、文献数量、活跃度\n趋势和关键词图谱展示。",
        accent: NAVY_2,
      },
    ],
    placeholder: {
      title: "请插入：功能页拼图",
      body: "登录 / 注册页\n工作台首页\n文献库页\n论文预览页\n评论协作页\nAI 对话页",
    },
    notes: "功能页要让评委看到完成度，所以这里预留真实页面拼图，后面由用户手动补截图。",
    sources: ["interface", "overview", "codebase"],
  },
  {
    section: "AI",
    title: "AI 能力矩阵",
    subtitle: "AI 不是装饰功能，而是嵌入论文理解和协作动作。",
    aiCards: [
      {
        title: "流式研究对话",
        body: "围绕项目或论文上下文逐段返回\n边看边判断，避免一次性长输出。",
        accent: BLUE,
      },
      {
        title: "论文摘要",
        body: "从论文内容里提炼核心结论\n帮助快速判断是否值得深入阅读。",
        accent: TEAL,
      },
      {
        title: "基于文献问答",
        body: "结合当前论文内容回答问题\n结果可以回到原文中核对。",
        accent: GREEN,
      },
      {
        title: "翻译与解释",
        body: "支持翻译、解释、润色、关键词\n降低跨语言阅读与整理成本。",
        accent: ORANGE,
      },
      {
        title: "公式转 LaTeX",
        body: "把公式图片或提示转成可编辑表达式\n便于继续写作和复用。",
        accent: RED,
      },
    ],
    notes: "AI 能力页要尽量具体，最好直接对齐代码里实现的 summary / explain / translate / polish / keywords / qa / latex。",
    sources: ["architecture", "codebase", "interface"],
  },
  {
    section: "工作流",
    title: "AI 工作流与可控性",
    subtitle: "AI 不是自由生成器，而是被上下文、流程和人工确认共同约束。",
    steps: [
      {
        title: "用户发起提问",
        body: "在项目页或论文页中提出问题\n输入有明确业务上下文。",
        accent: BLUE,
      },
      {
        title: "系统组装上下文",
        body: "读取项目、论文、选择文本和用户输入\n组装成模型可用提示。",
        accent: TEAL,
      },
      {
        title: "LangChain4j 调用模型",
        body: "使用 OpenAI 兼容模型生成内容\n并通过 SSE 逐段返回。",
        accent: ORANGE,
      },
      {
        title: "用户人工确认",
        body: "用户判断答案是否可用\n必要时回看原文再编辑。",
        accent: GREEN,
      },
      {
        title: "结果留痕",
        body: "沉淀到评论、摘要、问答记录\n方便后续复盘和协作。",
        accent: RED,
      },
    ],
    controls: [
      {
        title: "上下文优先",
        body: "答案围绕当前项目或论文，不做脱离业务的空泛回复。",
      },
      {
        title: "流式呈现",
        body: "边生成边展示，提升交互自然度，也方便及时中断。",
      },
      {
        title: "安全渲染",
        body: "Markdown 先清洗再展示，降低富文本注入风险。",
      },
      {
        title: "可回溯留痕",
        body: "关键结论最终回到原文、评论和测试里验证。",
      },
    ],
    notes: "这页是 AI 讲解重点，要同时讲清楚‘怎么工作’和‘为什么可信’。",
    sources: ["architecture", "codebase", "testing"],
  },
  {
    section: "技术",
    title: "关键技术实现",
    subtitle: "前端体验、服务治理、数据持久化和 AI 接入各自有明确分工。",
    frontend: [
      "Vue 3 + Element Plus：页面搭建与表单交互",
      "ECharts：仪表盘统计和趋势图",
      "Marked + DOMPurify：Markdown 安全渲染",
      "pdfjs-dist：PDF 文件预览",
    ],
    backend: [
      "Spring Boot + Spring Security：服务与安全控制",
      "JWT：登录态与接口授权",
      "MyBatis：数据访问与业务映射",
      "WebSocket：协作消息与在线交互",
      "LangChain4j + SSE：AI 接入与流式输出",
      "MySQL / H2：生产与测试双环境",
    ],
    note: "技术页不需要堆砌名词，而是要把每个技术点对应到一个明确的业务作用。",
    sources: ["architecture", "codebase", "schema", "testing"],
  },
  {
    section: "界面",
    title: "界面展示与截图清单",
    subtitle: "此页预留真实项目截图，请按下面位置补图。",
    placeholders: [
      { title: "登录 / 注册页", body: "左右分栏\n品牌与账号入口" },
      { title: "工作台首页", body: "统计卡片\n趋势图谱" },
      { title: "项目 / 文献库页", body: "项目列表\n上传与搜索" },
      { title: "论文预览页", body: "Markdown\nPDF 预览" },
      { title: "评论与协作页", body: "普通评论\n@AI 留痕" },
      { title: "AI 对话 / 工具页", body: "摘要 / 问答\nLaTeX 转写" },
    ],
    checklist: [
      "优先使用真实页面截图，不要用示意图替代。",
      "尽量保留完整界面，少裁碎图。",
      "如果页面很长，可优先截关键区域。",
      "建议至少补 4 张核心图：首页、文献库、预览、AI 对话。",
    ],
    notes: "这一页就是留图位，确保后续能把真实页面放进来。当前先保留空框，不生成假图。",
    sources: ["interface"],
  },
  {
    section: "总结",
    title: "测试结果、亮点与展望",
    subtitle: "用测试和可落地的技术细节证明系统完成度。",
    tests: [
      "注册登录、项目、论文、评论、AI 功能和仪表盘流程已覆盖。",
      "前端工具测试涵盖聊天流、引用定位、评论内容、图表、预览等。",
      "系统支持 JWT 安全控制、MySQL / H2 切换、20MB 上传和前后端分离部署。",
    ],
    highlights: [
      "AI 被真正嵌入科研协作闭环，而不是只做聊天框。",
      "流式输出让 AI 更像实时助手。",
      "文献、评论、检索和对话联动，减少切换成本。",
      "安全渲染、鉴权和测试保障了系统可用性。",
      "结果具备留痕和验证机制，适合科研场景。",
    ],
    future: ["引用追踪", "语义检索", "协同标注", "知识图谱", "移动端适配"],
    closing: "ResearchOS 的核心价值，是把 AI 从单点能力变成科研流程中的可验证助手。",
    notes: "收尾页要同时讲测试、亮点和后续规划，不要只写一句结束语。",
    sources: ["testing", "overview", "codebase"],
  },
];

const inspectRecords = [];

async function pathExists(filePath) {
  try {
    await fs.access(filePath);
    return true;
  } catch {
    return false;
  }
}

async function readImageBlob(imagePath) {
  const bytes = await fs.readFile(imagePath);
  if (!bytes.byteLength) {
    throw new Error(`Image file is empty: ${imagePath}`);
  }
  return bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength);
}

async function normalizeImageConfig(config) {
  if (!config.path) {
    return config;
  }
  const { path: imagePath, ...rest } = config;
  return {
    ...rest,
    blob: await readImageBlob(imagePath),
  };
}

async function ensureDirs() {
  await fs.mkdir(OUT_DIR, { recursive: true });
  const obsoleteFinalArtifacts = [
    "preview",
    "verification",
    "inspect.ndjson",
    ["presentation", "proto.json"].join("_"),
    ["quality", "report.json"].join("_"),
  ];
  for (const obsolete of obsoleteFinalArtifacts) {
    await fs.rm(path.join(OUT_DIR, obsolete), { recursive: true, force: true });
  }
  await fs.mkdir(SCRATCH_DIR, { recursive: true });
  await fs.mkdir(PREVIEW_DIR, { recursive: true });
  await fs.mkdir(VERIFICATION_DIR, { recursive: true });
}

function lineConfig(fill = TRANSPARENT, width = 0) {
  return { style: "solid", fill, width };
}

function recordShape(slideNo, shape, role, shapeType, x, y, w, h) {
  if (!slideNo) return;
  inspectRecords.push({
    kind: "shape",
    slide: slideNo,
    id: shape?.id || `slide-${slideNo}-${role}-${inspectRecords.length + 1}`,
    role,
    shapeType,
    bbox: [x, y, w, h],
  });
}

function addShape(slide, geometry, x, y, w, h, fill = TRANSPARENT, line = TRANSPARENT, lineWidth = 0, meta = {}) {
  const shape = slide.shapes.add({
    geometry,
    position: { left: x, top: y, width: w, height: h },
    fill,
    line: lineConfig(line, lineWidth),
  });
  recordShape(meta.slideNo, shape, meta.role || geometry, geometry, x, y, w, h);
  return shape;
}

function normalizeText(text) {
  if (Array.isArray(text)) {
    return text.map((item) => String(item ?? "")).join("\n");
  }
  return String(text ?? "");
}

function textLineCount(text) {
  const value = normalizeText(text);
  if (!value.trim()) {
    return 0;
  }
  return Math.max(1, value.split(/\n/).length);
}

function requiredTextHeight(text, fontSize, lineHeight = 1.18, minHeight = 8) {
  const lines = textLineCount(text);
  if (lines === 0) {
    return minHeight;
  }
  return Math.max(minHeight, lines * fontSize * lineHeight);
}

function assertTextFits(text, boxHeight, fontSize, role = "text") {
  const required = requiredTextHeight(text, fontSize);
  const tolerance = Math.max(2, fontSize * 0.08);
  if (normalizeText(text).trim() && boxHeight + tolerance < required) {
    throw new Error(
      `${role} text box is too short: height=${boxHeight.toFixed(1)}, required>=${required.toFixed(1)}, ` +
        `lines=${textLineCount(text)}, fontSize=${fontSize}, text=${JSON.stringify(normalizeText(text).slice(0, 90))}`,
    );
  }
}

function wrapText(text, widthChars) {
  const words = normalizeText(text).split(/\s+/).filter(Boolean);
  const lines = [];
  let current = "";
  for (const word of words) {
    const next = current ? `${current} ${word}` : word;
    if (next.length > widthChars && current) {
      lines.push(current);
      current = word;
    } else {
      current = next;
    }
  }
  if (current) {
    lines.push(current);
  }
  return lines.join("\n");
}

function recordText(slideNo, shape, role, text, x, y, w, h) {
  const value = normalizeText(text);
  inspectRecords.push({
    kind: "textbox",
    slide: slideNo,
    id: shape?.id || `slide-${slideNo}-${role}-${inspectRecords.length + 1}`,
    role,
    text: value,
    textPreview: value.replace(/\n/g, " | ").slice(0, 180),
    textChars: value.length,
    textLines: textLineCount(value),
    bbox: [x, y, w, h],
  });
}

function recordImage(slideNo, image, role, imagePath, x, y, w, h) {
  inspectRecords.push({
    kind: "image",
    slide: slideNo,
    id: image?.id || `slide-${slideNo}-${role}-${inspectRecords.length + 1}`,
    role,
    path: imagePath,
    bbox: [x, y, w, h],
  });
}

function applyTextStyle(box, text, size, color, bold, face, align, valign, autoFit, listStyle) {
  box.text = text;
  box.text.fontSize = size;
  box.text.color = color;
  box.text.bold = Boolean(bold);
  box.text.alignment = align;
  box.text.verticalAlignment = valign;
  box.text.typeface = face;
  box.text.insets = { left: 0, right: 0, top: 0, bottom: 0 };
  if (autoFit) {
    box.text.autoFit = autoFit;
  }
  if (listStyle) {
    box.text.style = "list";
  }
}

function addText(
  slide,
  slideNo,
  text,
  x,
  y,
  w,
  h,
  {
    size = 22,
    color = INK,
    bold = false,
    face = BODY_FACE,
    align = "left",
    valign = "top",
    fill = TRANSPARENT,
    line = TRANSPARENT,
    lineWidth = 0,
    autoFit = null,
    listStyle = false,
    checkFit = true,
    role = "text",
  } = {},
) {
  if (!checkFit && textLineCount(text) > 1) {
    throw new Error("checkFit=false is only allowed for single-line headers, footers, and captions.");
  }
  if (checkFit) {
    assertTextFits(text, h, size, role);
  }
  const box = addShape(slide, "rect", x, y, w, h, fill, line, lineWidth);
  applyTextStyle(box, text, size, color, bold, face, align, valign, autoFit, listStyle);
  recordText(slideNo, box, role, text, x, y, w, h);
  return box;
}

async function addImage(slide, slideNo, config, position, role, sourcePath = null) {
  const image = slide.images.add(await normalizeImageConfig(config));
  image.position = position;
  recordImage(slideNo, image, role, sourcePath || config.path || config.uri || "inline-data-url", position.left, position.top, position.width, position.height);
  return image;
}

async function addPlate(slide, slideNo, opacityPanel = false) {
  slide.background.fill = PAPER;
  const platePath = path.join(REF_DIR, `slide-${String(slideNo).padStart(2, "0")}.png`);
  if (await pathExists(platePath)) {
    await addImage(
      slide,
      slideNo,
      { path: platePath, fit: "cover", alt: `Text-free art-direction plate for slide ${slideNo}` },
      { left: 0, top: 0, width: W, height: H },
      "art plate",
      platePath,
    );
  } else {
    await addImage(
      slide,
      slideNo,
      { dataUrl: FALLBACK_PLATE_DATA_URL, fit: "cover", alt: `Fallback blank art plate for slide ${slideNo}` },
      { left: 0, top: 0, width: W, height: H },
      "fallback art plate",
      "fallback-data-url",
    );
  }
  if (opacityPanel) {
    addShape(slide, "rect", 0, 0, W, H, "#FFFFFFB8", TRANSPARENT, 0, { slideNo, role: "plate readability overlay" });
  }
}

function addHeader(slide, slideNo, kicker, idx, total) {
  addText(slide, slideNo, String(kicker || "").toUpperCase(), 64, 34, 430, 24, {
    size: 13,
    color: ACCENT_DARK,
    bold: true,
    face: MONO_FACE,
    checkFit: false,
    role: "header",
  });
  addText(slide, slideNo, `${String(idx).padStart(2, "0")} / ${String(total).padStart(2, "0")}`, 1114, 34, 104, 24, {
    size: 13,
    color: ACCENT_DARK,
    bold: true,
    face: MONO_FACE,
    align: "right",
    checkFit: false,
    role: "header",
  });
  addShape(slide, "rect", 64, 64, 1152, 2, INK, TRANSPARENT, 0, { slideNo, role: "header rule" });
  addShape(slide, "ellipse", 57, 57, 16, 16, ACCENT, INK, 2, { slideNo, role: "header marker" });
}

function addTitleBlock(slide, slideNo, title, subtitle = null, x = 64, y = 86, w = 780, dark = false) {
  const titleColor = dark ? PAPER : INK;
  const bodyColor = dark ? PAPER : GRAPHITE;
  addText(slide, slideNo, title, x, y, w, 142, {
    size: 40,
    color: titleColor,
    bold: true,
    face: TITLE_FACE,
    role: "title",
  });
  if (subtitle) {
    addText(slide, slideNo, subtitle, x + 2, y + 148, Math.min(w, 720), 70, {
      size: 19,
      color: bodyColor,
      face: BODY_FACE,
      role: "subtitle",
    });
  }
}

function addIconBadge(slide, slideNo, x, y, accent = ACCENT, kind = "signal") {
  addShape(slide, "ellipse", x, y, 54, 54, PAPER_96, INK, 1.2, { slideNo, role: "icon badge" });
  if (kind === "flow") {
    addShape(slide, "ellipse", x + 13, y + 18, 10, 10, accent, INK, 1, { slideNo, role: "icon glyph" });
    addShape(slide, "ellipse", x + 31, y + 27, 10, 10, accent, INK, 1, { slideNo, role: "icon glyph" });
    addShape(slide, "rect", x + 22, y + 25, 19, 3, INK, TRANSPARENT, 0, { slideNo, role: "icon glyph" });
  } else if (kind === "layers") {
    addShape(slide, "roundRect", x + 13, y + 15, 26, 13, accent, INK, 1, { slideNo, role: "icon glyph" });
    addShape(slide, "roundRect", x + 18, y + 24, 26, 13, GOLD, INK, 1, { slideNo, role: "icon glyph" });
    addShape(slide, "roundRect", x + 23, y + 33, 20, 10, CORAL, INK, 1, { slideNo, role: "icon glyph" });
  } else {
    addShape(slide, "rect", x + 16, y + 29, 6, 12, accent, TRANSPARENT, 0, { slideNo, role: "icon glyph" });
    addShape(slide, "rect", x + 25, y + 21, 6, 20, accent, TRANSPARENT, 0, { slideNo, role: "icon glyph" });
    addShape(slide, "rect", x + 34, y + 14, 6, 27, accent, TRANSPARENT, 0, { slideNo, role: "icon glyph" });
  }
}

function addCard(slide, slideNo, x, y, w, h, label, body, { accent = ACCENT, fill = PAPER_96, line = INK, iconKind = "signal" } = {}) {
  if (h < 156) {
    throw new Error(`Card is too short for editable pro-deck copy: height=${h.toFixed(1)}, minimum=156.`);
  }
  addShape(slide, "roundRect", x, y, w, h, fill, line, 1.2, { slideNo, role: `card panel: ${label}` });
  addShape(slide, "rect", x, y, 8, h, accent, TRANSPARENT, 0, { slideNo, role: `card accent: ${label}` });
  addIconBadge(slide, slideNo, x + 22, y + 24, accent, iconKind);
  addText(slide, slideNo, label, x + 88, y + 22, w - 108, 28, {
    size: 15,
    color: ACCENT_DARK,
    bold: true,
    face: MONO_FACE,
    role: "card label",
  });
  const wrapped = wrapText(body, Math.max(28, Math.floor(w / 13)));
  const bodyY = y + 86;
  const bodyH = h - (bodyY - y) - 22;
  if (bodyH < 54) {
    throw new Error(`Card body area is too short: height=${bodyH.toFixed(1)}, cardHeight=${h.toFixed(1)}, label=${JSON.stringify(label)}.`);
  }
  addText(slide, slideNo, wrapped, x + 24, bodyY, w - 48, bodyH, {
    size: 17,
    color: INK,
    face: BODY_FACE,
    role: `card body: ${label}`,
  });
}

function addMetricCard(slide, slideNo, x, y, w, h, metric, label, note = null, accent = ACCENT) {
  if (h < 132) {
    throw new Error(`Metric card is too short for editable pro-deck copy: height=${h.toFixed(1)}, minimum=132.`);
  }
  addShape(slide, "roundRect", x, y, w, h, PAPER_96, INK, 1.2, { slideNo, role: `metric panel: ${label}` });
  addShape(slide, "rect", x, y, w, 7, accent, TRANSPARENT, 0, { slideNo, role: `metric accent: ${label}` });
  addText(slide, slideNo, metric, x + 22, y + 24, w - 44, 54, {
    size: 34,
    color: INK,
    bold: true,
    face: TITLE_FACE,
    role: "metric value",
  });
  addText(slide, slideNo, label, x + 24, y + 82, w - 48, 38, {
    size: 16,
    color: GRAPHITE,
    face: BODY_FACE,
    role: "metric label",
  });
  if (note) {
    addText(slide, slideNo, note, x + 24, y + h - 42, w - 48, 22, {
      size: 10,
      color: MUTED,
      face: BODY_FACE,
      role: "metric note",
    });
  }
}

function addNotes(slide, body, sourceKeys) {
  const sourceLines = (sourceKeys || []).map((key) => `- ${SOURCES[key] || key}`).join("\n");
  slide.speakerNotes.setText(`${body || ""}\n\n[Sources]\n${sourceLines}`);
}

function addReferenceCaption(slide, slideNo) {
  addText(
    slide,
    slideNo,
    "Generated art plate is used as visual direction; all meaningful copy and structure are editable PowerPoint objects.",
    64,
    674,
    980,
    22,
    {
      size: 10,
      color: MUTED,
      face: BODY_FACE,
      checkFit: false,
      role: "caption",
    },
  );
}

function addProPanel(slide, slideNo, x, y, w, h, fill = WHITE, line = "#D8E2ED", accent = BLUE, role = "panel") {
  const panel = addShape(slide, "roundRect", x, y, w, h, fill, line, 1.2, { slideNo, role });
  addShape(slide, "rect", x, y, w, 7, accent, TRANSPARENT, 0, { slideNo, role: `${role} accent` });
  return panel;
}

function addSectionChrome(slide, slideNo, section, title, subtitle, accent) {
  slide.background.fill = PAPER;
  addShape(slide, "rect", 0, 0, W, 12, accent, TRANSPARENT, 0, { slideNo, role: "top stripe" });
  addShape(slide, "ellipse", -110, -60, 280, 280, `${accent}1A`, TRANSPARENT, 0, { slideNo, role: "decor blob" });
  addShape(slide, "ellipse", 1040, -120, 340, 340, "#1F6FEB12", TRANSPARENT, 0, { slideNo, role: "decor blob" });
  addShape(slide, "ellipse", 1020, 530, 320, 320, "#1D9E8A10", TRANSPARENT, 0, { slideNo, role: "decor blob" });
  addShape(slide, "roundRect", 64, 30, 128, 34, WHITE, accent, 1.2, { slideNo, role: "section pill" });
  addText(slide, slideNo, section, 78, 35, 100, 22, {
    size: 13,
    color: accent,
    bold: true,
    face: MONO_FACE,
    checkFit: false,
    role: "section label",
  });
  addText(slide, slideNo, `${String(slideNo).padStart(2, "0")} / 10`, 1120, 34, 96, 24, {
    size: 13,
    color: MUTED,
    bold: true,
    face: MONO_FACE,
    align: "right",
    checkFit: false,
    role: "slide number",
  });
  addText(slide, slideNo, title, 64, 78, 760, 64, {
    size: 34,
    color: INK,
    bold: true,
    face: TITLE_FACE,
    role: "title",
  });
  addText(slide, slideNo, subtitle, 66, 136, 860, 46, {
    size: 18,
    color: GRAPHITE,
    face: BODY_FACE,
    role: "subtitle",
  });
  addShape(slide, "rect", 64, 190, 1152, 1, "#D7E1EA", TRANSPARENT, 0, { slideNo, role: "header rule" });
}

function addProBadge(slide, slideNo, x, y, size, text, fill, textColor = WHITE, role = "badge") {
  addShape(slide, "ellipse", x, y, size, size, fill, TRANSPARENT, 0, { slideNo, role });
  addText(slide, slideNo, text, x, y + 1, size, size - 2, {
    size: Math.max(12, Math.round(size * 0.4)),
    color: textColor,
    bold: true,
    face: MONO_FACE,
    align: "center",
    valign: "middle",
    checkFit: false,
    role: `${role} text`,
  });
}

function textArray(value) {
  if (Array.isArray(value)) return value;
  return String(value ?? "").split(/\n/);
}

function addCardBlock(
  slide,
  slideNo,
  x,
  y,
  w,
  h,
  title,
  body,
  accent,
  {
    badge = null,
    fill = WHITE,
    bodySize = 15,
    titleSize = 17,
    titleColor = INK,
    bodyColor = GRAPHITE,
    bodyAlign = "left",
    bodyValign = "top",
    role = "card",
  } = {},
) {
  addShape(slide, "roundRect", x, y, w, h, fill, "#D9E3EC", 1.15, { slideNo, role: `${role} panel` });
  addShape(slide, "rect", x, y, w, 7, accent, TRANSPARENT, 0, { slideNo, role: `${role} accent` });
  if (badge !== null && badge !== undefined && badge !== "") {
    addProBadge(slide, slideNo, x + 18, y + 16, 30, String(badge), accent, WHITE, `${role} badge`);
  }
  const titleX = badge !== null && badge !== undefined && badge !== "" ? x + 60 : x + 18;
  addText(slide, slideNo, title, titleX, y + 18, w - (titleX - x) - 18, 28, {
    size: titleSize,
    color: titleColor,
    bold: true,
    face: TITLE_FACE,
    role: `${role} title`,
  });
  addText(slide, slideNo, textArray(body), x + 18, y + 56, w - 36, h - 72, {
    size: bodySize,
    color: bodyColor,
    face: BODY_FACE,
    align: bodyAlign,
    valign: bodyValign,
    autoFit: "shrinkText",
    role: `${role} body`,
  });
}

function addPlaceholderFrame(slide, slideNo, x, y, w, h, title, body, accent = BLUE) {
  addShape(slide, "roundRect", x, y, w, h, "#FFFFFF", "#D5DDE7", 1.1, { slideNo, role: `placeholder: ${title}` });
  addShape(slide, "rect", x, y, w, 7, accent, TRANSPARENT, 0, { slideNo, role: `placeholder accent: ${title}` });
  addShape(slide, "roundRect", x + 16, y + 18, Math.min(150, w - 32), 28, `${accent}14`, accent, 1, {
    slideNo,
    role: `placeholder label: ${title}`,
  });
  addText(slide, slideNo, title, x + 28, y + 23, Math.min(126, w - 48), 16, {
    size: 13,
    color: accent,
    bold: true,
    face: BODY_FACE,
    checkFit: false,
    role: `placeholder title: ${title}`,
  });
  addText(slide, slideNo, textArray(body), x + 18, y + 64, w - 36, h - 86, {
    size: 13,
    color: MUTED,
    face: BODY_FACE,
    autoFit: "shrinkText",
    role: `placeholder body: ${title}`,
  });
}

function addSmallCallout(slide, slideNo, x, y, w, h, title, body, accent) {
  addShape(slide, "roundRect", x, y, w, h, `${accent}0F`, accent, 1.1, { slideNo, role: `callout: ${title}` });
  addShape(slide, "rect", x, y, 7, h, accent, TRANSPARENT, 0, { slideNo, role: `callout accent: ${title}` });
  addText(slide, slideNo, title, x + 18, y + 14, w - 28, 24, {
    size: 16,
    color: INK,
    bold: true,
    face: TITLE_FACE,
    role: `callout title: ${title}`,
  });
  addText(slide, slideNo, textArray(body), x + 18, y + 44, w - 28, h - 56, {
    size: 14,
    color: GRAPHITE,
    face: BODY_FACE,
    autoFit: "shrinkText",
    role: `callout body: ${title}`,
  });
}

function addFlowSequence(slide, slideNo, x, y, w, h, steps) {
  const count = steps.length;
  const gap = 18;
  const arrowW = 24;
  const stepW = Math.floor((w - (count - 1) * (gap + arrowW)) / count);
  let cursor = x;
  steps.forEach((step, index) => {
    addCardBlock(slide, slideNo, cursor, y, stepW, h, step.title, step.body, step.accent, {
      badge: index + 1,
      bodySize: 13,
      titleSize: 15,
      role: `flow step ${index + 1}`,
    });
    cursor += stepW;
    if (index < count - 1) {
      const arrowX = cursor + gap / 2;
      addShape(slide, "rightArrow", arrowX, y + h / 2 - 11, arrowW, 22, step.accent, TRANSPARENT, 0, {
        slideNo,
        role: `flow arrow ${index + 1}`,
      });
      cursor += gap + arrowW;
    }
  });
}

function addStackCard(slide, slideNo, x, y, w, h, title, bodyLines, accent) {
  addCardBlock(slide, slideNo, x, y, w, h, title, bodyLines, accent, {
    bodySize: 13.5,
    titleSize: 16,
    role: `stack card ${title}`,
  });
}

function addComparisonPanel(slide, slideNo, x, y, w, h, rows) {
  addProPanel(slide, slideNo, x, y, w, h, WHITE, "#D9E3EC", BLUE, "comparison panel");
  addText(slide, slideNo, rows[0][0], x + 18, y + 16, w - 36, 22, {
    size: 16,
    color: INK,
    bold: true,
    face: TITLE_FACE,
    role: "comparison heading",
  });
  const headerY = y + 58;
  const rowH = Math.floor((h - 68) / (rows.length - 1));
  const c1 = 118;
  const c2 = Math.floor((w - 36 - c1) * 0.38);
  const c3 = w - 36 - c1 - c2;
  const headFill = `${BLUE}10`;
  const goodFill = `${TEAL}12`;
  for (let i = 1; i < rows.length; i += 1) {
    const rowY = headerY + (i - 1) * rowH;
    const [label, left, right] = rows[i];
    addShape(slide, "rect", x + 18, rowY, c1, rowH - 6, headFill, "#D7E1EA", 1, { slideNo, role: `comparison label ${label}` });
    addShape(slide, "rect", x + 18 + c1, rowY, c2, rowH - 6, WHITE, "#D7E1EA", 1, { slideNo, role: `comparison left ${label}` });
    addShape(slide, "rect", x + 18 + c1 + c2, rowY, c3, rowH - 6, goodFill, "#D7E1EA", 1, {
      slideNo,
      role: `comparison right ${label}`,
    });
    addText(slide, slideNo, label, x + 28, rowY + 8, c1 - 16, rowH - 12, {
      size: 13,
      color: BLUE,
      bold: true,
      face: BODY_FACE,
      role: `comparison row label ${label}`,
    });
    addText(slide, slideNo, textArray(left), x + 18 + c1 + 12, rowY + 8, c2 - 18, rowH - 12, {
      size: 13,
      color: GRAPHITE,
      face: BODY_FACE,
      autoFit: "shrinkText",
      role: `comparison left value ${label}`,
    });
    addText(slide, slideNo, textArray(right), x + 18 + c1 + c2 + 12, rowY + 8, c3 - 18, rowH - 12, {
      size: 13,
      color: INK,
      face: BODY_FACE,
      autoFit: "shrinkText",
      role: `comparison right value ${label}`,
    });
  }
}

function addBottomClaim(slide, slideNo, text, accent, { fill = `${accent}11`, textColor = INK } = {}) {
  addShape(slide, "roundRect", 64, 654, 1152, 42, fill, accent, 1.1, { slideNo, role: "bottom claim panel" });
  addText(slide, slideNo, text, 84, 664, 1112, 20, {
    size: 15,
    color: textColor,
    bold: true,
    face: BODY_FACE,
    align: "center",
    checkFit: false,
    role: "bottom claim",
  });
}

function addTagRow(slide, slideNo, x, y, tags) {
  let cursor = x;
  tags.forEach((tag, idx) => {
    const width = Math.max(82, tag.length * 11 + 30);
    addShape(slide, "roundRect", cursor, y, width, 28, WHITE, "#D8E2EC", 1, { slideNo, role: `tag ${idx + 1}` });
    addText(slide, slideNo, tag, cursor + 12, y + 6, width - 24, 16, {
      size: 12,
      color: MUTED,
      bold: true,
      face: MONO_FACE,
      checkFit: false,
      role: `tag text ${idx + 1}`,
    });
    cursor += width + 12;
  });
}

async function coverSlide(presentation) {
  const slideNo = 1;
  const slide = presentation.slides.add();
  slide.background.fill = NAVY;
  addShape(slide, "ellipse", -100, 500, 420, 360, "#1D9E8A22", TRANSPARENT, 0, { slideNo, role: "cover decor" });
  addShape(slide, "ellipse", 920, -120, 420, 420, "#1F6FEB2A", TRANSPARENT, 0, { slideNo, role: "cover decor" });
  addShape(slide, "roundRect", 64, 86, 116, 116, "#132B4D", "#A8B9D6", 1.5, { slideNo, role: "cover logo" });
  addText(slide, slideNo, "R", 64, 96, 116, 96, {
    size: 58,
    color: "#78C9FF",
    bold: true,
    face: TITLE_FACE,
    align: "center",
    valign: "middle",
    checkFit: false,
    role: "cover logo letter",
  });
  addText(slide, slideNo, SLIDES[0].kicker, 218, 98, 470, 26, {
    size: 13,
    color: "#B4D0FF",
    bold: true,
    face: MONO_FACE,
    role: "cover kicker",
  });
  addText(slide, slideNo, SLIDES[0].title, 216, 138, 760, 150, {
    size: 48,
    color: WHITE,
    bold: true,
    face: TITLE_FACE,
    role: "cover title",
  });
  addText(slide, slideNo, SLIDES[0].subtitle, 218, 292, 720, 42, {
    size: 22,
    color: "#CFE1FF",
    face: BODY_FACE,
    role: "cover subtitle",
  });
  addShape(slide, "roundRect", 218, 352, 520, 70, "#FFFFFF14", "#76A9FF", 1.2, { slideNo, role: "cover moment" });
  addText(slide, slideNo, SLIDES[0].highlight, 242, 372, 470, 26, {
    size: 18,
    color: WHITE,
    bold: true,
    face: BODY_FACE,
    role: "cover highlight",
  });
  addTagRow(slide, slideNo, 218, 452, SLIDES[0].callouts);
  addCardBlock(
    slide,
    slideNo,
    848,
    116,
    308,
    126,
    "答辩主线",
    ["先讲痛点与定位", "随后讲架构与 AI", "最后用测试和界面收口"],
    BLUE,
    { fill: WHITE, bodySize: 13, titleSize: 16, role: "cover callout 1" },
  );
  addCardBlock(
    slide,
    slideNo,
    848,
    262,
    308,
    126,
    "项目价值",
    ["把 AI 从单点聊天能力", "变成科研流程中的可验证助手"],
    TEAL,
    { fill: WHITE, bodySize: 13, titleSize: 16, role: "cover callout 2" },
  );
  addCardBlock(
    slide,
    slideNo,
    848,
    408,
    308,
    126,
    "展示重点",
    ["文献管理、评论协作、", "SSE 流式对话与 LaTeX 辅助"],
    GREEN,
    { fill: WHITE, bodySize: 13, titleSize: 16, role: "cover callout 3" },
  );
  addBottomClaim(slide, slideNo, "ResearchOS 的核心价值，是把 AI 从单点能力变成科研流程中的可验证助手。", BLUE, {
    fill: "#FFFFFFF0",
    textColor: INK,
  });
  slide.speakerNotes.setText(`${SLIDES[0].notes}\n\n[Sources]\n- ${SOURCES.overview}`);
}

async function painPointsSlide(presentation) {
  const slideNo = 2;
  const slide = presentation.slides.add();
  addSectionChrome(slide, slideNo, SLIDES[1].section, SLIDES[1].title, SLIDES[1].subtitle, RED);
  const cardW = 254;
  const cardH = 126;
  const leftX = 64;
  const leftY = 226;
  const gapX = 18;
  const gapY = 18;
  const cards = SLIDES[1].cards;
  addCardBlock(slide, slideNo, leftX, leftY, cardW, cardH, cards[0].title, cards[0].body, cards[0].accent, {
    badge: "1",
    bodySize: 13.5,
    role: "pain 1",
  });
  addCardBlock(slide, slideNo, leftX + cardW + gapX, leftY, cardW, cardH, cards[1].title, cards[1].body, cards[1].accent, {
    badge: "2",
    bodySize: 13.5,
    role: "pain 2",
  });
  addCardBlock(slide, slideNo, leftX, leftY + cardH + gapY, cardW, cardH, cards[2].title, cards[2].body, cards[2].accent, {
    badge: "3",
    bodySize: 13.5,
    role: "pain 3",
  });
  addCardBlock(slide, slideNo, leftX + cardW + gapX, leftY + cardH + gapY, cardW, cardH, cards[3].title, cards[3].body, cards[3].accent, {
    badge: "4",
    bodySize: 13.5,
    role: "pain 4",
  });
  addProPanel(slide, slideNo, 604, 226, 612, 338, WHITE, "#D8E2EC", BLUE, "workflow panel");
  addText(slide, slideNo, "传统科研流程中的断点", 626, 244, 220, 24, {
    size: 17,
    color: INK,
    bold: true,
    face: TITLE_FACE,
    role: "workflow heading",
  });
  addText(slide, slideNo, "同一条链路中的不同动作，往往被拆散到多个工具里。", 626, 274, 500, 22, {
    size: 13.5,
    color: MUTED,
    face: BODY_FACE,
    role: "workflow subtitle",
  });
  const processRows = [
    { title: "检索", body: "多个平台切换，找资料成本高", accent: RED },
    { title: "阅读", body: "上下文不连续，标注难追踪", accent: ORANGE },
    { title: "讨论", body: "聊天记录分散，结论难沉淀", accent: BLUE },
    { title: "整理", body: "摘要、翻译、问答重复劳动多", accent: TEAL },
    { title: "复盘", body: "难以回看，也难以复用", accent: GREEN },
  ];
  processRows.forEach((row, idx) => {
    const rowY = 310 + idx * 48;
    addShape(slide, "roundRect", 626, rowY, 560, 40, WHITE, "#D8E2EC", 1, {
      slideNo,
      role: `workflow row ${idx + 1}`,
    });
    addShape(slide, "rect", 626, rowY, 7, 40, row.accent, TRANSPARENT, 0, {
      slideNo,
      role: `workflow row accent ${idx + 1}`,
    });
    addProBadge(slide, slideNo, 642, rowY + 7, 26, String(idx + 1), row.accent, WHITE, `workflow badge ${idx + 1}`);
    addText(slide, slideNo, row.title, 676, rowY + 10, 84, 18, {
      size: 14,
      color: INK,
      bold: true,
      face: BODY_FACE,
      role: `workflow row title ${idx + 1}`,
    });
    addText(slide, slideNo, row.body, 768, rowY + 10, 392, 18, {
      size: 13,
      color: GRAPHITE,
      face: BODY_FACE,
      role: `workflow row body ${idx + 1}`,
    });
  });
  addBottomClaim(slide, slideNo, "现有工具多解决单点问题，ResearchOS 关注的是“找文献 - 读文献 - 讨论 - 留痕 - 回写”的完整闭环。", RED);
  slide.speakerNotes.setText(`${SLIDES[1].notes}\n\n[Sources]\n- ${SOURCES.overview}\n- ${SOURCES.interface}`);
}

async function positioningSlide(presentation) {
  const slideNo = 3;
  const slide = presentation.slides.add();
  addSectionChrome(slide, slideNo, SLIDES[2].section, SLIDES[2].title, SLIDES[2].subtitle, TEAL);
  addProPanel(slide, slideNo, 64, 226, 366, 350, WHITE, "#D8E2EC", TEAL, "position panel");
  addText(slide, slideNo, "一句话定位", 84, 248, 180, 22, {
    size: 17,
    color: INK,
    bold: true,
    face: TITLE_FACE,
    role: "position heading",
  });
  addText(slide, slideNo, "ResearchOS 不是通用聊天机器人，而是“科研协作平台 + AI 助手”。", 84, 282, 322, 70, {
    size: 20,
    color: INK,
    bold: true,
    face: BODY_FACE,
    role: "position statement",
  });
  addText(slide, slideNo, "系统以项目为中心，以论文为对象，以 AI 为辅助能力，把阅读、讨论、提问、总结和留痕放进同一个工作台。", 84, 374, 316, 122, {
    size: 15,
    color: GRAPHITE,
    face: BODY_FACE,
    autoFit: "shrinkText",
    role: "position description",
  });
  addText(slide, slideNo, "目标用户", 84, 526, 120, 20, {
    size: 15,
    color: TEAL,
    bold: true,
    face: MONO_FACE,
    role: "position users label",
  });
  addTagRow(slide, slideNo, 84, 552, ["高校学生", "课题组成员", "科研助理"]);

  addCardBlock(slide, slideNo, 456, 226, 224, 132, "高校学生", SLIDES[2].users[0].body, SLIDES[2].users[0].accent, {
    badge: "U1",
    bodySize: 13,
    role: "user 1",
  });
  addCardBlock(slide, slideNo, 696, 226, 224, 132, "课题组成员", SLIDES[2].users[1].body, SLIDES[2].users[1].accent, {
    badge: "U2",
    bodySize: 13,
    role: "user 2",
  });
  addCardBlock(slide, slideNo, 936, 226, 280, 132, "科研助理", SLIDES[2].users[2].body, SLIDES[2].users[2].accent, {
    badge: "U3",
    bodySize: 13,
    role: "user 3",
  });
  addComparisonPanel(slide, slideNo, 456, 388, 760, 188, [
    ["ResearchOS 与通用聊天工具的差异", "", ""],
    ["输入", "泛化提问，常常没有上下文", "项目 / 论文上下文 + 用户选中文本"],
    ["输出", "即时回复为主", "摘要、问答、翻译、LaTeX、评论辅助"],
    ["验证", "依赖用户自行判断", "可以回到原文、评论和测试中核验"],
    ["组织方式", "以会话为中心", "以项目为中心，适合科研协作"],
  ]);
  addBottomClaim(slide, slideNo, "统一承载文献、评论、AI 对话和统计看板，才能真正减少切换成本。", TEAL);
  slide.speakerNotes.setText(`${SLIDES[2].notes}\n\n[Sources]\n- ${SOURCES.overview}\n- ${SOURCES.architecture}`);
}

async function architectureSlide(presentation) {
  const slideNo = 4;
  const slide = presentation.slides.add();
  addSectionChrome(slide, slideNo, SLIDES[3].section, SLIDES[3].title, SLIDES[3].subtitle, BLUE);
  addFlowSequence(slide, slideNo, 64, 238, 1152, 194, SLIDES[3].layers.map((layer, idx) => ({
    title: layer.title,
    body: layer.body,
    accent: layer.accent,
  })));
  addText(slide, slideNo, "系统交互方式", 64, 466, 160, 22, {
    size: 16,
    color: INK,
    bold: true,
    face: TITLE_FACE,
    role: "architecture protocol label",
  });
  addTagRow(slide, slideNo, 64, 502, SLIDES[3].protocols);
  addSmallCallout(
    slide,
    slideNo,
    712,
    462,
    504,
    128,
    "设计原则",
    [
      "业务优先：AI 服务于科研协作闭环。",
      "上下文优先：围绕当前项目和当前论文工作。",
      "可验证优先：结果要能回到原文和测试中确认。",
    ],
    BLUE,
  );
  addBottomClaim(slide, slideNo, "前端、后端、AI、数据和文件存储共同支撑同一条科研协作链路。", BLUE);
  slide.speakerNotes.setText(`${SLIDES[3].notes}\n\n[Sources]\n- ${SOURCES.architecture}\n- ${SOURCES.codebase}\n- ${SOURCES.schema}`);
}

async function functionsSlide(presentation) {
  const slideNo = 5;
  const slide = presentation.slides.add();
  addSectionChrome(slide, slideNo, SLIDES[4].section, SLIDES[4].title, SLIDES[4].subtitle, GREEN);
  const cards = SLIDES[4].features;
  const x1 = 64;
  const y1 = 224;
  const cardW = 292;
  const cardH = 118;
  const gapX = 18;
  const gapY = 18;
  cards.forEach((card, idx) => {
    const col = idx % 2;
    const row = Math.floor(idx / 2);
    const x = x1 + col * (cardW + gapX);
    const y = y1 + row * (cardH + gapY);
    addCardBlock(slide, slideNo, x, y, cardW, cardH, card.title, card.body, card.accent, {
      badge: String(idx + 1).padStart(2, "0"),
      bodySize: 12.8,
      titleSize: 15.5,
      role: `feature ${idx + 1}`,
    });
  });
  addPlaceholderFrame(
    slide,
    slideNo,
    678,
    224,
    538,
    420,
    SLIDES[4].placeholder.title,
    SLIDES[4].placeholder.body,
    GREEN,
  );
  addText(slide, slideNo, "建议图片", 694, 616, 100, 20, {
    size: 12,
    color: GREEN,
    bold: true,
    face: MONO_FACE,
    role: "function screenshot note",
  });
  addText(slide, slideNo, "登录 / 注册页 · 首页 · 文献库页 · 论文预览页 · 评论页 · AI 对话页", 694, 638, 494, 20, {
    size: 12,
    color: MUTED,
    face: BODY_FACE,
    role: "function screenshot list",
  });
  addBottomClaim(slide, slideNo, "这些功能共同把“找文献 - 读文献 - 讨论 - 总结”放进同一个工作台。", GREEN);
  slide.speakerNotes.setText(`${SLIDES[4].notes}\n\n[Sources]\n- ${SOURCES.interface}\n- ${SOURCES.overview}\n- ${SOURCES.codebase}`);
}

async function aiCapabilitiesSlide(presentation) {
  const slideNo = 6;
  const slide = presentation.slides.add();
  addSectionChrome(slide, slideNo, SLIDES[5].section, SLIDES[5].title, SLIDES[5].subtitle, ORANGE);
  const cards = SLIDES[5].aiCards;
  const topY = 224;
  const leftX = 64;
  const cardW = 344;
  const cardH = 118;
  const gapX = 18;
  const gapY = 18;
  addCardBlock(slide, slideNo, leftX, topY, cardW, cardH, cards[0].title, cards[0].body, cards[0].accent, {
    badge: "A1",
    bodySize: 13,
    role: "ai 1",
  });
  addCardBlock(slide, slideNo, leftX + cardW + gapX, topY, cardW, cardH, cards[1].title, cards[1].body, cards[1].accent, {
    badge: "A2",
    bodySize: 13,
    role: "ai 2",
  });
  addCardBlock(slide, slideNo, leftX + 2 * (cardW + gapX), topY, cardW, cardH, cards[2].title, cards[2].body, cards[2].accent, {
    badge: "A3",
    bodySize: 13,
    role: "ai 3",
  });
  addCardBlock(slide, slideNo, 224, 360, 332, 118, cards[3].title, cards[3].body, cards[3].accent, {
    badge: "A4",
    bodySize: 13,
    role: "ai 4",
  });
  addCardBlock(slide, slideNo, 548, 360, 332, 118, cards[4].title, cards[4].body, cards[4].accent, {
    badge: "A5",
    bodySize: 13,
    role: "ai 5",
  });
  addSmallCallout(
    slide,
    slideNo,
    900,
    360,
    276,
    118,
    "当前实现范围",
    ["summary / explain / translate", "polish / keywords / qa / latex"],
    ORANGE,
  );
  addSmallCallout(
    slide,
    slideNo,
    900,
    500,
    276,
    120,
    "统一特点",
    ["围绕项目 / 论文上下文工作", "结果可回到原文、评论和测试中验证"],
    TEAL,
  );
  addBottomClaim(slide, slideNo, "AI 不是单独按钮，而是分布在研究阅读、讨论和写作动作中的辅助能力。", ORANGE);
  slide.speakerNotes.setText(`${SLIDES[5].notes}\n\n[Sources]\n- ${SOURCES.architecture}\n- ${SOURCES.codebase}`);
}

async function aiWorkflowSlide(presentation) {
  const slideNo = 7;
  const slide = presentation.slides.add();
  addSectionChrome(slide, slideNo, SLIDES[6].section, SLIDES[6].title, SLIDES[6].subtitle, TEAL);
  addFlowSequence(slide, slideNo, 64, 226, 1152, 112, SLIDES[6].steps);
  addText(slide, slideNo, "可控性设计", 64, 370, 160, 22, {
    size: 16,
    color: INK,
    bold: true,
    face: TITLE_FACE,
    role: "control label",
  });
  const controlCards = SLIDES[6].controls;
  const cW = 266;
  const cH = 104;
  const gapX = 22;
  const gapY = 18;
  addCardBlock(slide, slideNo, 64, 404, cW, cH, controlCards[0].title, controlCards[0].body, BLUE, {
    badge: "1",
    bodySize: 12.5,
    titleSize: 15,
    role: "control 1",
  });
  addCardBlock(slide, slideNo, 64 + cW + gapX, 404, cW, cH, controlCards[1].title, controlCards[1].body, TEAL, {
    badge: "2",
    bodySize: 12.5,
    titleSize: 15,
    role: "control 2",
  });
  addCardBlock(slide, slideNo, 64 + 2 * (cW + gapX), 404, cW, cH, controlCards[2].title, controlCards[2].body, ORANGE, {
    badge: "3",
    bodySize: 12.5,
    titleSize: 15,
    role: "control 3",
  });
  addCardBlock(slide, slideNo, 64 + 3 * (cW + gapX), 404, cW, cH, controlCards[3].title, controlCards[3].body, GREEN, {
    badge: "4",
    bodySize: 12.5,
    titleSize: 15,
    role: "control 4",
  });
  addSmallCallout(
    slide,
    slideNo,
    64,
    534,
    1152,
    86,
    "验证闭环",
    ["所有关键结论都可以回到原文、评论和测试里确认，AI 输出不直接替代人工判断。"],
    BLUE,
  );
  addBottomClaim(slide, slideNo, "AI 结果先流式展示，再由用户人工确认并沉淀到评论、摘要或问答记录中。", TEAL);
  slide.speakerNotes.setText(`${SLIDES[6].notes}\n\n[Sources]\n- ${SOURCES.architecture}\n- ${SOURCES.codebase}\n- ${SOURCES.testing}`);
}

async function techSlide(presentation) {
  const slideNo = 8;
  const slide = presentation.slides.add();
  addSectionChrome(slide, slideNo, SLIDES[7].section, SLIDES[7].title, SLIDES[7].subtitle, BLUE);
  addStackCard(slide, slideNo, 64, 224, 522, 230, "前端技术", SLIDES[7].frontend, BLUE);
  addStackCard(slide, slideNo, 634, 224, 582, 230, "后端技术", SLIDES[7].backend, TEAL);
  addSmallCallout(
    slide,
    slideNo,
    64,
    482,
    1152,
    128,
    "技术与业务的对应关系",
    [
      "Vue 3 / Element Plus：承担页面与交互。",
      "Marked / DOMPurify / pdfjs-dist：承担阅读体验和安全渲染。",
      "JWT / Spring Security / MyBatis / WebSocket / SSE / LangChain4j：承担认证、协作和 AI 流式输出。",
      "MySQL / H2：承担生产与测试双环境。",
    ],
    TEAL,
  );
  addTagRow(slide, slideNo, 64, 630, ["20MB 上传", "前后端分离", "Markdown 安全清洗", "PDF 预览", "流式响应"]);
  slide.speakerNotes.setText(`${SLIDES[7].note}\n\n[Sources]\n- ${SOURCES.architecture}\n- ${SOURCES.codebase}\n- ${SOURCES.schema}\n- ${SOURCES.testing}`);
}

async function interfaceSlide(presentation) {
  const slideNo = 9;
  const slide = presentation.slides.add();
  addSectionChrome(slide, slideNo, SLIDES[8].section, SLIDES[8].title, SLIDES[8].subtitle, GREEN);
  const leftX = 64;
  const leftY = 226;
  const frameW = 336;
  const frameH = 118;
  const gapX = 18;
  const gapY = 14;
  SLIDES[8].placeholders.forEach((box, idx) => {
    const col = idx % 2;
    const row = Math.floor(idx / 2);
    const x = leftX + col * (frameW + gapX);
    const y = leftY + row * (frameH + gapY);
    addPlaceholderFrame(slide, slideNo, x, y, frameW, frameH, box.title, box.body, GREEN);
  });
  addProPanel(slide, slideNo, 784, 226, 432, 420, WHITE, "#D8E2EC", GREEN, "screenshot guide");
  addText(slide, slideNo, "请补充的真实截图", 802, 246, 210, 22, {
    size: 17,
    color: INK,
    bold: true,
    face: TITLE_FACE,
    role: "screenshot heading",
  });
  addText(slide, slideNo, "这一页建议把真正的项目界面补齐。优先使用完整页面截图，少用碎片局部图。", 802, 278, 380, 48, {
    size: 14,
    color: GRAPHITE,
    face: BODY_FACE,
    autoFit: "shrinkText",
    role: "screenshot intro",
  });
  addText(slide, slideNo, "图片清单", 802, 338, 120, 20, {
    size: 14,
    color: GREEN,
    bold: true,
    face: MONO_FACE,
    role: "screenshot list label",
  });
  addText(slide, slideNo, textArray(SLIDES[8].checklist.map((item, idx) => `${idx + 1}. ${item}`)), 802, 366, 386, 200, {
    size: 14,
    color: INK,
    face: BODY_FACE,
    autoFit: "shrinkText",
    role: "screenshot checklist",
  });
  addSmallCallout(
    slide,
    slideNo,
    802,
    572,
    382,
    74,
    "推荐优先级",
    ["首页 > 文献库 > 论文预览 > AI 对话 > 评论页 > 登录页"],
    TEAL,
  );
  slide.speakerNotes.setText(`${SLIDES[8].notes}\n\n[Sources]\n- ${SOURCES.interface}`);
}

async function testingSlide(presentation) {
  const slideNo = 10;
  const slide = presentation.slides.add();
  addSectionChrome(slide, slideNo, SLIDES[9].section, SLIDES[9].title, SLIDES[9].subtitle, BLUE);
  addCardBlock(slide, slideNo, 64, 224, 344, 170, "测试覆盖", SLIDES[9].tests, BLUE, {
    badge: "T1",
    bodySize: 13,
    titleSize: 16,
    role: "testing coverage",
  });
  addCardBlock(slide, slideNo, 426, 224, 344, 170, "技术指标", [
    "前后端分离部署",
    "MySQL / H2 双环境切换",
    "20MB 文件上传",
    "SSE 流式响应展示",
    "WebSocket 协作消息",
  ], TEAL, {
    badge: "T2",
    bodySize: 13,
    titleSize: 16,
    role: "testing metrics",
  });
  addCardBlock(slide, slideNo, 788, 224, 428, 170, "项目亮点", SLIDES[9].highlights, GREEN, {
    badge: "T3",
    bodySize: 12.7,
    titleSize: 16,
    role: "testing highlight",
  });
  addCardBlock(slide, slideNo, 64, 418, 784, 150, "未来规划", SLIDES[9].future, ORANGE, {
    badge: "F1",
    bodySize: 13,
    titleSize: 16,
    role: "future roadmap",
  });
  addSmallCallout(
    slide,
    slideNo,
    868,
    418,
    348,
    150,
    "收尾结论",
    [SLIDES[9].closing],
    BLUE,
  );
  addBottomClaim(slide, slideNo, SLIDES[9].closing, BLUE);
  slide.speakerNotes.setText(`${SLIDES[9].notes}\n\n[Sources]\n- ${SOURCES.testing}\n- ${SOURCES.overview}\n- ${SOURCES.codebase}`);
}

async function slideCover(presentation) {
  const slideNo = 1;
  const data = SLIDES[0];
  const slide = presentation.slides.add();
  await addPlate(slide, slideNo);
  addShape(slide, "rect", 0, 0, W, H, "#FFFFFFCC", TRANSPARENT, 0, { slideNo, role: "cover contrast overlay" });
  addShape(slide, "rect", 64, 86, 7, 455, ACCENT, TRANSPARENT, 0, { slideNo, role: "cover accent rule" });
  addText(slide, slideNo, data.kicker, 86, 88, 520, 26, {
    size: 13,
    color: ACCENT_DARK,
    bold: true,
    face: MONO_FACE,
    role: "kicker",
  });
  addText(slide, slideNo, data.title, 82, 130, 785, 184, {
    size: 48,
    color: INK,
    bold: true,
    face: TITLE_FACE,
    role: "cover title",
  });
  addText(slide, slideNo, data.subtitle, 86, 326, 610, 86, {
    size: 20,
    color: GRAPHITE,
    face: BODY_FACE,
    role: "cover subtitle",
  });
  addShape(slide, "roundRect", 86, 456, 390, 92, PAPER_96, INK, 1.2, { slideNo, role: "cover moment panel" });
  addText(slide, slideNo, data.moment || "Replace with core idea", 112, 478, 336, 40, {
    size: 23,
    color: INK,
    bold: true,
    face: TITLE_FACE,
    role: "cover moment",
  });
  addReferenceCaption(slide, slideNo);
  addNotes(slide, data.notes, data.sources);
}

async function slideCards(presentation, idx) {
  const data = SLIDES[idx - 1];
  const slide = presentation.slides.add();
  await addPlate(slide, idx);
  addShape(slide, "rect", 0, 0, W, H, "#FFFFFFB8", TRANSPARENT, 0, { slideNo: idx, role: "content contrast overlay" });
  addHeader(slide, idx, data.kicker, idx, SLIDES.length);
  addTitleBlock(slide, idx, data.title, data.subtitle, 64, 86, 760);
  const cards = data.cards?.length
    ? data.cards
    : [
        ["Replace", "Add a specific, sourced point for this slide."],
        ["Author", "Use native PowerPoint chart objects for charts; use deterministic geometry for cards and callouts."],
        ["Verify", "Render previews, inspect them at readable size, and fix actionable layout issues within 3 total render loops."],
      ];
  const cols = Math.min(3, cards.length);
  const cardW = (1114 - (cols - 1) * 24) / cols;
  const iconKinds = ["signal", "flow", "layers"];
  for (let cardIdx = 0; cardIdx < cols; cardIdx += 1) {
    const [label, body] = cards[cardIdx];
    const x = 84 + cardIdx * (cardW + 24);
    addCard(slide, idx, x, 426, cardW, 176, label, body, { iconKind: iconKinds[cardIdx % iconKinds.length] });
  }
  addReferenceCaption(slide, idx);
  addNotes(slide, data.notes, data.sources);
}

async function slideMetrics(presentation, idx) {
  const data = SLIDES[idx - 1];
  const slide = presentation.slides.add();
  await addPlate(slide, idx);
  addShape(slide, "rect", 0, 0, W, H, "#FFFFFFBD", TRANSPARENT, 0, { slideNo: idx, role: "metrics contrast overlay" });
  addHeader(slide, idx, data.kicker, idx, SLIDES.length);
  addTitleBlock(slide, idx, data.title, data.subtitle, 64, 86, 700);
  const metrics = data.metrics || [
    ["00", "Replace metric", "Source"],
    ["00", "Replace metric", "Source"],
    ["00", "Replace metric", "Source"],
  ];
  const accents = [ACCENT, GOLD, CORAL];
  for (let metricIdx = 0; metricIdx < Math.min(3, metrics.length); metricIdx += 1) {
    const [metric, label, note] = metrics[metricIdx];
    addMetricCard(slide, idx, 92 + metricIdx * 370, 404, 330, 174, metric, label, note, accents[metricIdx % accents.length]);
  }
  addReferenceCaption(slide, idx);
  addNotes(slide, data.notes, data.sources);
}

async function createDeck() {
  await ensureDirs();
  if (!SLIDES.length) {
    throw new Error("SLIDES must contain at least one slide.");
  }
  const presentation = Presentation.create({ slideSize: { width: W, height: H } });
  await coverSlide(presentation);
  await painPointsSlide(presentation);
  await positioningSlide(presentation);
  await architectureSlide(presentation);
  await functionsSlide(presentation);
  await aiCapabilitiesSlide(presentation);
  await aiWorkflowSlide(presentation);
  await techSlide(presentation);
  await interfaceSlide(presentation);
  await testingSlide(presentation);
  return presentation;
}

async function saveBlobToFile(blob, filePath) {
  const bytes = new Uint8Array(await blob.arrayBuffer());
  await fs.writeFile(filePath, bytes);
}

async function writeInspectArtifact(presentation) {
  inspectRecords.unshift({
    kind: "deck",
    id: DECK_ID,
    slideCount: presentation.slides.count,
    slideSize: { width: W, height: H },
  });
  presentation.slides.items.forEach((slide, index) => {
    inspectRecords.splice(index + 1, 0, {
      kind: "slide",
      slide: index + 1,
      id: slide?.id || `slide-${index + 1}`,
    });
  });
  const lines = inspectRecords.map((record) => JSON.stringify(record)).join("\n") + "\n";
  await fs.writeFile(INSPECT_PATH, lines, "utf8");
}

async function currentRenderLoopCount() {
  const logPath = path.join(VERIFICATION_DIR, "render_verify_loops.ndjson");
  if (!(await pathExists(logPath))) return 0;
  const previous = await fs.readFile(logPath, "utf8");
  return previous.split(/\r?\n/).filter((line) => line.trim()).length;
}

async function nextRenderLoopNumber() {
  return (await currentRenderLoopCount()) + 1;
}

async function appendRenderVerifyLoop(presentation, previewPaths, pptxPath) {
  const logPath = path.join(VERIFICATION_DIR, "render_verify_loops.ndjson");
  const priorCount = await currentRenderLoopCount();
  const record = {
    kind: "render_verify_loop",
    deckId: DECK_ID,
    loop: priorCount + 1,
    maxLoops: MAX_RENDER_VERIFY_LOOPS,
    capReached: priorCount + 1 >= MAX_RENDER_VERIFY_LOOPS,
    timestamp: new Date().toISOString(),
    slideCount: presentation.slides.count,
    previewCount: previewPaths.length,
    previewDir: PREVIEW_DIR,
    inspectPath: INSPECT_PATH,
    pptxPath,
  };
  await fs.appendFile(logPath, JSON.stringify(record) + "\n", "utf8");
  return record;
}

async function verifyAndExport(presentation) {
  await ensureDirs();
  const nextLoop = await nextRenderLoopNumber();
  if (nextLoop > MAX_RENDER_VERIFY_LOOPS) {
    throw new Error(
      `Render/verify/fix loop cap reached: ${MAX_RENDER_VERIFY_LOOPS} total renders are allowed. ` +
        "Do not rerender; note any remaining visual issues in the final response.",
    );
  }
  await writeInspectArtifact(presentation);
  const previewPaths = [];
  for (let idx = 0; idx < presentation.slides.items.length; idx += 1) {
    const slide = presentation.slides.items[idx];
    const preview = await presentation.export({ slide, format: "png", scale: 1 });
    const previewPath = path.join(PREVIEW_DIR, `slide-${String(idx + 1).padStart(2, "0")}.png`);
    await saveBlobToFile(preview, previewPath);
    previewPaths.push(previewPath);
  }
  const pptxBlob = await PresentationFile.exportPptx(presentation);
  const pptxPath = path.join(OUT_DIR, "output.pptx");
  await pptxBlob.save(pptxPath);
  const loopRecord = await appendRenderVerifyLoop(presentation, previewPaths, pptxPath);
  return { pptxPath, loopRecord };
}

const presentation = await createDeck();
const result = await verifyAndExport(presentation);
console.log(result.pptxPath);
