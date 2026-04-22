# Research Platform Foundation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the first tranche of the research platform by adding JWT auth, project and paper management, dashboard APIs, and a new authenticated frontend shell on top of the existing streaming chat utility.

**Architecture:** The backend becomes a resource-oriented API using Spring Security, JWT, MyBatis, and local file storage. The frontend becomes an authenticated workspace shell with separate dashboard, library, and chat views while reusing the existing SSE chat transport.

**Tech Stack:** Spring Boot 3, Spring Security, JWT, MyBatis, MySQL/H2, Vue 3, Element Plus, Vite, Vitest

---

### Task 1: Write failing platform integration tests

**Files:**
- Create: `src/test/java/org/example/ai/platform/PlatformFlowIntegrationTest.java`
- Modify: `src/test/java/org/example/ai/AiApplicationTests.java`
- Test: `src/test/java/org/example/ai/platform/PlatformFlowIntegrationTest.java`

- [ ] **Step 1: Write the failing test for the platform happy path**
- [ ] **Step 2: Run the test and confirm it fails because the APIs do not exist yet**
- [ ] **Step 3: Implement backend auth, projects, papers, and dashboard APIs**
- [ ] **Step 4: Run the test again and confirm it passes**

### Task 2: Build backend foundations

**Files:**
- Modify: `pom.xml`
- Modify: `src/main/resources/application.yml`
- Create: `src/main/resources/schema.sql`
- Create: `src/main/java/org/example/ai/...`

- [ ] **Step 1: Add security, JWT, and H2 test dependencies**
- [ ] **Step 2: Add database schema and MyBatis mappers**
- [ ] **Step 3: Add auth, profile, project, paper, dashboard, and storage services/controllers**
- [ ] **Step 4: Keep the existing chat stream endpoint compatible**

### Task 3: Build frontend foundations

**Files:**
- Modify: `frontend/src/App.vue`
- Create: `frontend/src/api/*.js`
- Create: `frontend/src/components/*.vue`
- Modify: `frontend/src/style.css`

- [ ] **Step 1: Replace the single-purpose chat entry with an authenticated workspace shell**
- [ ] **Step 2: Add login/register UI and token persistence**
- [ ] **Step 3: Add dashboard, project, paper, preview, and avatar workflows**
- [ ] **Step 4: Reattach the existing streaming chat utility inside the workspace**

### Task 4: Verify the tranche

**Files:**
- Verify only

- [ ] **Step 1: Run full backend tests**
- [ ] **Step 2: Run frontend tests**
- [ ] **Step 3: Run frontend production build**
- [ ] **Step 4: Report what phase-2 features remain intentionally deferred**