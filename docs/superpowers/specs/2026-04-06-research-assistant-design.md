# Research Assistant Chat Design

## Context

The Spring Boot backend already exposes a streaming chat endpoint backed by LangChain4j. The remaining work is to turn the partial Vue frontend into a usable chat client, document the MySQL schema for the wider MVP domain model, and make the project verifiable without manual guesswork.

## Scope

This design covers:

- A single-page Vue 3 + Element Plus chat UI
- Streaming response handling over `POST /api/chat/stream`
- Markdown rendering for assistant messages
- Auto-scroll and loading/error states
- MySQL 8 DDL for the six-table MVP schema
- Verification-oriented tests for the backend stream contract and frontend stream parser

This design does not add chat persistence yet. Persistence remains optional and is intentionally deferred because the current backend does not yet include repositories, mappers, or session lifecycle APIs.

## Architecture

The backend remains the system of record for streaming chat. `ChatController` returns `text/event-stream`, `ChatService` delegates to the LangChain4j `TokenStream`, and the frontend reads the response body incrementally with `ReadableStream` and `TextDecoder`.

On the frontend, the UI keeps a flat `messages` array containing `role`, `content`, and `loading`. Sending a user message immediately appends both the user row and a placeholder assistant row. As SSE chunks arrive, the client parses `event:` and `data:` lines, then appends assistant text chunk-by-chunk to produce the typing effect.

## Component Design

### Backend

- Keep `ChatController` as the streaming entrypoint.
- Add focused controller tests for success and validation paths.
- Prevent generic application tests from failing on missing datasource configuration when database persistence is not yet wired into runtime behavior.

### Frontend

- Replace the malformed partial `App.vue` with a stable single-page chat view.
- Extract stream parsing into a small utility module so the protocol can be tested without mounting the whole UI.
- Sanitize Markdown-rendered HTML before injecting it into the DOM.
- Keep the visual direction already started in the repo, but finish mobile layout, composer interactions, and loading feedback.

### Database

- Add one SQL file containing the six-table MVP schema:
  - `users`
  - `projects`
  - `project_members`
  - `papers`
  - `chat_sessions`
  - `chat_messages`
- Use foreign keys, unique constraints, and indexes that support the current relationships without prematurely splitting author tables.

## Data Flow

1. User enters a prompt in the Vue composer.
2. Frontend calls `fetch('/api/chat/stream', { method: 'POST' ... })`.
3. Backend pushes SSE events named `message`, `done`, and `error`.
4. Frontend parses the event stream incrementally.
5. `message` events append text to the active assistant message.
6. `done` finalizes the pending assistant row.
7. `error` turns the pending row into a readable failure message and clears loading state.

## Error Handling

- Empty prompts are blocked in the UI and validated again in the backend DTO.
- Non-OK HTTP responses throw a client-side error before stream parsing begins.
- SSE `error` events surface a human-readable message.
- Partial content already received is preserved if the stream ends unexpectedly.

## Testing

- Backend: controller-level tests for streaming event output and validation failure.
- Frontend: utility tests for multi-chunk SSE parsing and error events.
- Verification: run Maven tests, Vitest, and a production frontend build.