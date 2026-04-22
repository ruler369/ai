#!/usr/bin/env bash
set -Eeuo pipefail

usage() {
  cat <<'EOF'
用法:
  sudo bash bootstrap-server.sh

说明:
  1. 这个脚本用于阿里云 Linux 服务器的首次环境准备。
  2. 它会自动安装 Git、Java 17、Node.js、npm、Maven。
  3. 支持 apt / dnf / yum 三类常见包管理器。
  4. 安装完成后，再运行 deploy.sh 完成项目部署。
EOF
}

log() {
  printf '[bootstrap] %s\n' "$*"
}

die() {
  printf '[bootstrap] ERROR: %s\n' "$*" >&2
  exit 1
}

need_root() {
  if [[ ${EUID:-$(id -u)} -ne 0 ]]; then
    die "请使用 root 或 sudo 运行此脚本"
  fi
}

detect_package_manager() {
  if command -v apt-get >/dev/null 2>&1; then
    echo apt
    return
  fi
  if command -v dnf >/dev/null 2>&1; then
    echo dnf
    return
  fi
  if command -v yum >/dev/null 2>&1; then
    echo yum
    return
  fi
  die "未找到 apt-get / dnf / yum，无法自动安装环境"
}

install_common_packages_apt() {
  export DEBIAN_FRONTEND=noninteractive
  apt-get update
  apt-get install -y curl ca-certificates git gnupg lsb-release tar unzip
}

install_common_packages_rpm() {
  local pkg_mgr="$1"
  "$pkg_mgr" install -y curl ca-certificates git tar unzip
}

install_java_and_maven_apt() {
  apt-get install -y openjdk-17-jdk maven
}

install_java_and_maven_rpm() {
  local pkg_mgr="$1"
  "$pkg_mgr" install -y java-17-openjdk-devel maven
}

node_major_version() {
  if ! command -v node >/dev/null 2>&1; then
    echo 0
    return
  fi
  node -p "process.versions.node.split('.')[0]" 2>/dev/null || echo 0
}

install_node_apt() {
  local current_major
  current_major="$(node_major_version)"
  if [[ "${current_major:-0}" -ge 18 ]]; then
    log "Node.js 已满足要求: $(node -v)"
    return
  fi

  log "安装 NodeSource Node.js 20 LTS"
  curl -fsSL https://deb.nodesource.com/setup_20.x | bash -
  apt-get install -y nodejs
}

install_node_rpm() {
  local current_major
  current_major="$(node_major_version)"
  if [[ "${current_major:-0}" -ge 18 ]]; then
    log "Node.js 已满足要求: $(node -v)"
    return
  fi

  log "安装 NodeSource Node.js 20 LTS"
  curl -fsSL https://rpm.nodesource.com/setup_20.x | bash -
  if command -v dnf >/dev/null 2>&1; then
    dnf install -y nodejs
  else
    yum install -y nodejs
  fi
}

main() {
  if [[ "${1:-}" == "-h" || "${1:-}" == "--help" ]]; then
    usage
    exit 0
  fi

  need_root

  local pkg_mgr
  pkg_mgr="$(detect_package_manager)"
  log "检测到包管理器: $pkg_mgr"

  case "$pkg_mgr" in
    apt)
      install_common_packages_apt
      install_java_and_maven_apt
      install_node_apt
      ;;
    dnf|yum)
      install_common_packages_rpm "$pkg_mgr"
      install_java_and_maven_rpm "$pkg_mgr"
      install_node_rpm
      ;;
    *)
      die "不支持的包管理器: $pkg_mgr"
      ;;
  esac

  log "安装完成，当前版本如下:"
  git --version || true
  java -version || true
  node -v || true
  npm -v || true
  mvn -v || true
  log "接下来可以执行: sudo bash deploy.sh <repo-url>"
}

main "$@"
