# Aliyun BT One-Click Deployment Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a single Bash deployment script that pulls the repository on the server, builds the Vue frontend and Spring Boot backend, installs a systemd service, and restarts the application behind BaoTa/Nginx.

**Architecture:** Keep deployment logic outside the application code in a root-level Bash script. The script will source a server-side env file, update the Git checkout, build the frontend into the backend static resources, package the jar, install or refresh a systemd unit, and leave BaoTa to proxy HTTP traffic to localhost:8080. The app itself stays unchanged except for deployment-friendly documentation and environment templates.

**Tech Stack:** Bash, Git, Node.js/npm, Maven, Java 17, systemd, Spring Boot 3, Vue 3, BaoTa/Nginx

---

### Task 1: Add the deployment script

**Files:**
- Create: `deploy.sh`

- [ ] **Step 1: Write the deployment script with explicit server defaults**

The script should:
- run with `set -Eeuo pipefail`
- accept `REPO_URL` as the first argument for first-time clone, while supporting reruns from an existing checkout
- default `APP_DIR` to `/www/wwwroot/researchos`
- default `BRANCH` to `main`
- default `SERVICE_NAME` to `researchos`
- source a server env file such as `${APP_DIR}/.deploy.env` when present
- fail fast with a readable message if required tools are missing

- [ ] **Step 2: Implement the build and deploy flow**

The script should:
- clone the repo if `${APP_DIR}` does not exist
- `git pull --ff-only` when the repo already exists
- run `npm ci` and `npm run build` in `frontend/`
- copy `frontend/dist/*` into `src/main/resources/static/`
- run `mvn -DskipTests clean package`
- locate the built Spring Boot jar dynamically from `target/*.jar`
- write or refresh a systemd unit that runs the jar with `EnvironmentFile=${APP_DIR}/.deploy.env`
- `systemctl daemon-reload`
- `systemctl enable --now ${SERVICE_NAME}`
- restart the service after a successful rebuild

- [ ] **Step 3: Add an operator-friendly usage banner**

The script should print:
- the exact command format for first-time deploy
- the service name
- the app directory
- the port to proxy in BaoTa
- a reminder that database, AI key, JWT secret, and storage root come from the env file

### Task 2: Add the server environment template

**Files:**
- Create: `deploy.env.example`

- [ ] **Step 1: Write a minimal production env template**

Include these keys with safe placeholder values:
- `APP_DB_URL`
- `APP_DB_USERNAME`
- `APP_DB_PASSWORD`
- `APP_DB_DRIVER`
- `APP_AI_API_KEY`
- `APP_AI_BASE_URL`
- `APP_AI_MODEL_NAME`
- `APP_AI_REQUEST_TIMEOUT_SECONDS`
- `APP_AI_USE_SYSTEM_PROXY`
- `APP_AI_PROXY_HOST`
- `APP_AI_PROXY_PORT`
- `APP_JWT_SECRET`
- `APP_JWT_EXPIRATION_HOURS`
- `APP_STORAGE_ROOT`
- `JAVA_OPTS`

- [ ] **Step 2: Add operator notes in the template comments**

Explain:
- the file should be copied to `${APP_DIR}/.deploy.env`
- the file should not be committed with real secrets
- the storage directory must exist and be writable
- the BaoTa panel only needs to proxy to `127.0.0.1:8080`

### Task 3: Add deployment documentation

**Files:**
- Create: `docs/deployment-aliyun-bt.md`

- [ ] **Step 1: Document the end-to-end server steps**

Describe:
- prepare the server with Git, Java 17, Node.js, npm, and Maven
- clone or update the repo
- copy `deploy.env.example` to `.deploy.env`
- fill the DB, AI, JWT, and storage settings
- run `bash deploy.sh <repo-url>`
- configure BaoTa Nginx to reverse proxy the domain to `127.0.0.1:8080`

- [ ] **Step 2: Add rollback and verification notes**

Document:
- how to check the service with `systemctl status researchos`
- how to read logs with `journalctl -u researchos -f`
- how to rebuild after pulling new commits
- how to stop the app cleanly before maintenance

### Task 4: Verify the script locally

**Files:**
- Verify only

- [ ] **Step 1: Run a shell syntax check**

Run:
```bash
bash -n deploy.sh
```

Expected: PASS with no syntax output.

- [ ] **Step 2: Print the help text**

Run:
```bash
bash deploy.sh --help
```

Expected: show the usage banner and deployment summary without touching the server.

- [ ] **Step 3: Review the generated documentation**

Confirm the docs explain the BaoTa reverse proxy target and the required environment variables without claiming that the server setup is fully automatic.
