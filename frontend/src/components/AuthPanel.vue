<script setup>
import { computed, reactive, ref } from 'vue'
import {
  AUTH_COPY,
  AUTH_FIELD_CONFIG,
  AUTH_ICON_PATHS,
} from '../utils/authContent'

const emit = defineEmits(['login', 'register'])

const activeMode = ref('login')
const resetHintVisible = ref(false)
const loginForm = reactive({ identifier: '', password: '' })
const registerForm = reactive({ username: '', email: '', displayName: '', password: '' })

const currentCopy = computed(() => AUTH_COPY[activeMode.value])
const currentFields = computed(() => AUTH_FIELD_CONFIG[activeMode.value])

function iconPaths(icon) {
  return AUTH_ICON_PATHS[icon] || []
}

function switchMode(mode) {
  activeMode.value = mode
  resetHintVisible.value = false
}

function getFieldValue(fieldKey) {
  return activeMode.value === 'login' ? loginForm[fieldKey] : registerForm[fieldKey]
}

function setFieldValue(fieldKey, value) {
  if (activeMode.value === 'login') {
    loginForm[fieldKey] = value
    return
  }
  registerForm[fieldKey] = value
}

function submitLogin() {
  emit('login', { ...loginForm })
}

function submitRegister() {
  emit('register', { ...registerForm })
}

function submitActiveForm() {
  if (activeMode.value === 'login') {
    submitLogin()
    return
  }
  submitRegister()
}

function handleLeftLink() {
  if (activeMode.value === 'register') {
    switchMode('login')
    return
  }
  resetHintVisible.value = true
}

function handleRightLink() {
  switchMode(activeMode.value === 'login' ? 'register' : 'login')
}
</script>

<template>
  <div class="auth-container">
    <div class="auth-left">
      <div class="auth-left-bg"></div>
      <div class="auth-brand">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" class="auth-brand-icon">
          <path d="M15 6v12a3 3 0 1 0 3-3H6a3 3 0 1 0 3 3V6a3 3 0 1 0-3 3h12a3 3 0 1 0-3-3" />
        </svg>
        ResearchOS
      </div>
      
      <div class="auth-testimonial">
        <blockquote class="auth-quote">
          <p class="auth-quote-text">
            “让科研协作像操作系统一样清晰、有序并且可追踪。在一个统一工作台里管理文献、项目、团队讨论与 AI 解释，把复杂研究流程压缩为更可读的每日协作节奏。”
          </p>
          <footer class="auth-quote-author">ResearchOS Team</footer>
        </blockquote>
      </div>
    </div>
    
    <div class="auth-right">
      <div class="auth-form-wrapper">
        <div class="auth-form-header">
          <h1 class="auth-title">{{ currentCopy.title }}</h1>
          <p class="auth-description">{{ currentCopy.description }}</p>
        </div>

        <transition name="fade-slide" mode="out-in">
          <form :key="activeMode" class="auth-form" @submit.prevent="submitActiveForm">
            <div :class="['auth-fields', activeMode === 'register' && 'is-register']">
              <div
                v-for="field in currentFields"
                :key="field.key"
                :class="['auth-field', activeMode === 'register' && (field.key === 'username' || field.key === 'displayName') && 'auth-field--half']"
              >
                <label :for="field.key" class="auth-label">{{ field.label }}</label>
                <div class="auth-input-wrapper">
                  <span class="auth-input-icon" aria-hidden="true">
                    <svg viewBox="0 0 24 24" fill="none">
                      <path v-for="(path, index) in iconPaths(field.icon)" :key="`${field.icon}-${index}`" :d="path" />
                    </svg>
                  </span>
                  <input
                    :id="field.key"
                    :type="field.type"
                    class="auth-input"
                    :placeholder="field.placeholder"
                    :value="getFieldValue(field.key)"
                    :minlength="field.key === 'password' && activeMode === 'register' ? 8 : undefined"
                    @input="setFieldValue(field.key, $event.target.value)"
                    required
                  >
                </div>
              </div>
            </div>

            <p v-if="resetHintVisible" class="auth-reset-hint">
              当前还未接入自助找回密码流程，请联系管理员或使用注册邮箱重新创建账号。
            </p>

            <button type="submit" class="auth-submit-btn">
              {{ currentCopy.primaryAction }}
            </button>
          </form>
        </transition>

        <p class="auth-footer-text">
          <span>{{ currentCopy.rightPrefix }}</span>
          <button type="button" class="auth-link" @click="handleRightLink">
            {{ currentCopy.rightAction }}
          </button>
        </p>

        <p v-if="activeMode === 'login'" style="margin-top: 1rem; text-align: center;">
             <button type="button" class="auth-link auth-link-muted" @click="handleLeftLink">
                {{ currentCopy.leftLink }}
             </button>
        </p>
      </div>
    </div>
  </div>
</template>

<style scoped>
.auth-container {
  display: grid;
  grid-template-columns: 1fr;
  min-height: 100vh;
  width: 100%;
}

@media (min-width: 1024px) {
  .auth-container {
    grid-template-columns: 1fr 1fr;
  }
}

.auth-left {
  position: relative;
  display: none;
  flex-direction: column;
  justify-content: space-between;
  padding: 2.5rem;
  background-color: #09090b;
  color: #fafafa;
  overflow: hidden;
}

@media (min-width: 1024px) {
  .auth-left {
    display: flex;
  }
}

.auth-left-bg {
  position: absolute;
  inset: 0;
  background-image: url('/auth-bg.png');
  background-size: cover;
  background-position: center;
  z-index: 0;
}

.auth-left-bg::after {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(to bottom, rgba(9, 9, 11, 0.1) 0%, rgba(9, 9, 11, 0.6) 100%);
  z-index: 1;
}

.auth-brand {
  position: relative;
  z-index: 2;
  display: flex;
  align-items: center;
  gap: 0.5rem;
  font-size: 1.25rem;
  font-weight: 600;
  letter-spacing: -0.025em;
  color: #fdfbf7;
  text-shadow: 0 0 12px rgba(255, 255, 255, 0.15);
}

.auth-brand-icon {
  width: 1.5rem;
  height: 1.5rem;
}

.auth-testimonial {
  position: relative;
  z-index: 2;
  margin-bottom: 2rem;
  padding: 1.5rem;
  background: rgba(0, 0, 0, 0.25);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border-radius: 12px;
  border: 1px solid rgba(255, 255, 255, 0.1);
}

.auth-quote-text {
  font-size: 1.125rem;
  line-height: 1.75;
  color: #fdfbf7;
  text-shadow: 0 1px 2px rgba(0, 0, 0, 0.5);
  margin-bottom: 1rem;
}

.auth-quote-author {
  font-size: 0.875rem;
  color: #d4d4d8;
  text-shadow: 0 1px 2px rgba(0, 0, 0, 0.5);
}

.auth-right {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 2rem;
  background-color: #ffffff;
}

.auth-form-wrapper {
  width: 100%;
  max-width: 350px;
  display: flex;
  flex-direction: column;
}

.auth-form-header {
  text-align: center;
  margin-bottom: 2rem;
}

.auth-title {
  font-size: 1.5rem;
  font-weight: 600;
  letter-spacing: -0.025em;
  color: #09090b;
  margin-bottom: 0.5rem;
}

.auth-description {
  font-size: 0.875rem;
  color: #71717a;
}

.auth-fields {
  display: grid;
  gap: 1rem;
}

.auth-fields.is-register {
  grid-template-columns: 1fr 1fr;
}

.auth-field {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}

.auth-field:not(.auth-field--half) {
  grid-column: 1 / -1;
}

.auth-label {
  font-size: 0.875rem;
  font-weight: 500;
  color: #09090b;
}

.auth-input-wrapper {
  position: relative;
}

.auth-input-icon {
  position: absolute;
  top: 50%;
  left: 0.75rem;
  transform: translateY(-50%);
  color: #71717a;
  pointer-events: none;
  display: flex;
}

.auth-input-icon svg {
  width: 1rem;
  height: 1rem;
  stroke: currentColor;
  stroke-width: 1.5;
  fill: none;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.auth-input {
  width: 100%;
  height: 2.25rem;
  padding: 0.5rem 0.75rem 0.5rem 2.25rem;
  border: 1px solid #e4e4e7;
  border-radius: 0.375rem;
  background-color: #ffffff;
  font-size: 0.875rem;
  color: #09090b;
  transition: border-color 0.15s, box-shadow 0.15s;
  box-sizing: border-box;
}

.auth-input:focus {
  outline: none;
  border-color: #09090b;
  box-shadow: 0 0 0 1px #09090b;
}

.auth-input::placeholder {
  color: #a1a1aa;
}

.auth-reset-hint {
  margin-top: 1rem;
  padding: 0.75rem;
  background-color: #f4f4f5;
  border-radius: 0.375rem;
  font-size: 0.875rem;
  color: #3f3f46;
  line-height: 1.5;
}

.auth-submit-btn {
  width: 100%;
  height: 2.25rem;
  margin-top: 1.5rem;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 0.375rem;
  background-color: #09090b;
  color: #ffffff;
  font-size: 0.875rem;
  font-weight: 500;
  border: none;
  cursor: pointer;
  transition: background-color 0.15s;
}

.auth-submit-btn:hover {
  background-color: #27272a;
}

.auth-footer-text {
  margin-top: 1.5rem;
  text-align: center;
  font-size: 0.875rem;
  color: #71717a;
}

.auth-link {
  background: none;
  border: none;
  padding: 0;
  font-weight: 500;
  color: #09090b;
  cursor: pointer;
  text-decoration: underline;
  text-underline-offset: 4px;
}

.auth-link:hover {
  color: #27272a;
}

.auth-link-muted {
  color: #71717a;
  text-decoration: none;
}

.auth-link-muted:hover {
  text-decoration: underline;
}

.fade-slide-enter-active,
.fade-slide-leave-active {
  transition: opacity 0.2s ease, transform 0.2s ease;
}

.fade-slide-enter-from,
.fade-slide-leave-to {
  opacity: 0;
  transform: translateY(4px);
}
</style>
