# Research Platform Expansion Design

## Scope Decomposition

The requested product spans four independent but connected subsystems:

1. Platform foundation: authentication, user profiles, projects, members, papers, dashboard
2. Grounded AI: paper-scoped chat, corpus search, citations, streaming persistence
3. Collaboration: shared annotations, comments, presence, WebSocket synchronization
4. Research toolbox: summaries, translation, polishing, LaTeX conversion, visual analytics

The current codebase only contains a minimal streaming chat backend and a single-page chat frontend. Implementing all four subsystems in one pass would create a shallow, unstable system. This tranche therefore implements the platform foundation end-to-end and keeps the existing streaming chat as an authenticated workspace feature.

## Phase 1 Goals

- JWT-based user registration and login
- Current-user profile endpoint and avatar upload
- Project creation, listing, membership invitation by username
- Paper upload for PDF and Markdown files, plus rename, categorize, search, delete, and preview/download
- Dashboard overview metrics for projects, papers, members, and uploads
- Vue application shell with authentication, dashboard, project library, paper preview, and chat workspace entry point

## Architecture

### Backend

Use Spring Boot + MyBatis + Spring Security + JWT. MySQL remains the runtime database target, while tests use an in-memory H2 datasource. Files are stored on local disk under a configurable storage root; metadata is persisted in relational tables.

The backend API is organized around resources instead of generic CRUD plumbing:
- `auth`: register, login
- `users`: profile, avatar
- `projects`: create, list, detail, invite members
- `papers`: upload, search, update metadata, delete, preview/download
- `dashboard`: aggregate counts and recent uploads

### Frontend

Replace the single-screen chat app with an authenticated workspace shell. The shell contains:
- a left navigation rail
- a dashboard view
- a project and paper management view
- a chat workspace view tied to the selected project and paper

The existing SSE streaming utility remains the transport for chat responses.

## Data Model Adjustments

The earlier six-table schema remains the base, but phase 1 extends the existing tables with the fields needed for real platform workflows:
- `users.avatar_path`
- `papers.category`
- `papers.original_filename`
- `papers.storage_path`
- `papers.media_type`
- `papers.file_size`
- `papers.content_text`
- `papers.uploaded_by`

These additions let the platform support file management and markdown preview now, while leaving room for later AI indexing and citation extraction.

## Constraints and Deferred Items

The following items are intentionally deferred to later phases because they require retrieval pipelines, document parsing, or real-time synchronization layers not present in the current baseline:
- page-level PDF grounding
- paragraph citation tracebacks
- semantic vector retrieval across the library
- WebSocket presence/highlight sync
- AI annotation context menus
- shared comment threads with @AI
- summary/translation/polishing pipelines
- formula OCR to LaTeX
- ECharts-based analytics

## Testing Strategy

Phase 1 verification focuses on the platform contract:
- backend integration test for register -> login -> create project -> upload paper -> dashboard overview
- backend security test for unauthorized project creation rejection
- existing SSE stream tests remain in place
- frontend build and streaming tests remain green after the application shell is introduced