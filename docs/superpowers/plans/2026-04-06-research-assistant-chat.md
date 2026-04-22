# Research Assistant Chat Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Finish the research assistant application with a production-ready streaming chat frontend, backend verification tests, and MySQL 8 MVP schema documentation.

**Architecture:** Keep the existing Spring Boot + LangChain4j streaming backend, add a testable frontend SSE parser for the Vue client, and provide SQL DDL for the six-table project model. Runtime database persistence remains deferred, but the project should build and test cleanly.

**Tech Stack:** Spring Boot 3, LangChain4j, SSE, Vue 3, Element Plus, Vitest, MySQL 8

---

### Task 1: Document the confirmed design inside the repo

**Files:**
- Create: `docs/superpowers/specs/2026-04-06-research-assistant-design.md`
- Create: `docs/superpowers/plans/2026-04-06-research-assistant-chat.md`

- [ ] **Step 1: Write the design document**

Document the approved architecture, streaming protocol, UI requirements, error handling, and six-table schema scope in the spec file.

- [ ] **Step 2: Write the implementation plan**

Capture the execution steps, file ownership, verification commands, and the decision to defer persistence while still delivering the schema.

### Task 2: Add failing backend tests for the streaming contract

**Files:**
- Create: `src/test/java/org/example/ai/chat/controller/ChatControllerTest.java`
- Modify: `src/test/java/org/example/ai/AiApplicationTests.java`
- Test: `src/test/java/org/example/ai/chat/controller/ChatControllerTest.java`

- [ ] **Step 1: Write the failing controller tests**

Add tests that expect:
- `POST /api/chat/stream` to return `text/event-stream`
- `message` and `done` SSE events to be emitted for a successful stream
- `400` for blank `message`

- [ ] **Step 2: Run the backend tests to verify red**

Run:
```powershell
$env:JAVA_HOME='D:\jdk-17.0.18'; $env:Path='D:\jdk-17.0.18\bin;' + $env:Path; mvn -f 'D:\web\ai\pom.xml' "-Dtest=ChatControllerTest,AiApplicationTests" test
```

Expected: the new tests fail or the generic context test fails because datasource autoconfiguration is not yet handled for test runtime.

- [ ] **Step 3: Implement the minimal backend fixes**

Make the application test-safe without changing the SSE endpoint contract. Keep the fix narrow to test/runtime configuration and controller test support.

- [ ] **Step 4: Run the backend tests to verify green**

Run:
```powershell
$env:JAVA_HOME='D:\jdk-17.0.18'; $env:Path='D:\jdk-17.0.18\bin;' + $env:Path; mvn -f 'D:\web\ai\pom.xml' "-Dtest=ChatControllerTest,AiApplicationTests" test
```

Expected: PASS.

### Task 3: Add failing frontend tests for streaming parsing

**Files:**
- Create: `frontend/src/utils/chatStream.js`
- Create: `frontend/src/utils/chatStream.spec.js`
- Modify: `frontend/package.json`

- [ ] **Step 1: Write the failing frontend tests**

Add tests that expect:
- multiple SSE chunks to merge into one assistant response
- `done` events to stop parsing
- `error` events to raise a readable exception

- [ ] **Step 2: Run the frontend tests to verify red**

Run:
```powershell
npm run test
```

Expected: FAIL because the parser utility is not implemented yet.

- [ ] **Step 3: Implement the minimal stream utility**

Create a small parser/driver that:
- posts the chat request
- decodes stream chunks
- parses SSE events
- invokes callbacks for text, completion, and errors

- [ ] **Step 4: Run the frontend tests to verify green**

Run:
```powershell
npm run test
```

Expected: PASS.

### Task 4: Finish the Vue chat page on top of the tested stream utility

**Files:**
- Modify: `frontend/src/App.vue`
- Modify: `frontend/src/style.css`
- Modify: `frontend/src/main.js`

- [ ] **Step 1: Replace the broken partial page with the final chat UI**

Build the single-page chat experience with:
- hero header
- scrollable message list
- markdown rendering
- loading state
- keyboard submit behavior
- auto-scroll after message updates

- [ ] **Step 2: Run the frontend build**

Run:
```powershell
npm run build
```

Expected: PASS.

### Task 5: Add the MySQL 8 MVP schema artifact

**Files:**
- Create: `db/mysql/mvp_schema.sql`
- Modify: `src/main/resources/application.yml`

- [ ] **Step 1: Write the six-table DDL**

Define tables, foreign keys, indexes, timestamps, membership uniqueness, and chat session/message ordering support.

- [ ] **Step 2: Normalize the backend config file**

Move app configuration into `application.yml`, keep AI properties, and avoid implying that database persistence is already wired.

### Task 6: Final verification

**Files:**
- Verify only

- [ ] **Step 1: Run backend tests**

```powershell
$env:JAVA_HOME='D:\jdk-17.0.18'; $env:Path='D:\jdk-17.0.18\bin;' + $env:Path; mvn -f 'D:\web\ai\pom.xml' test
```

- [ ] **Step 2: Run frontend tests**

```powershell
npm run test
```

- [ ] **Step 3: Run frontend production build**

```powershell
npm run build
```

- [ ] **Step 4: Review outputs and report exact status**

Record which commands passed, which files were added or changed, and any remaining limitations.