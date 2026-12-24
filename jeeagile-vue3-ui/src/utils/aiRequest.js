import store from '@/store'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getUserToken } from '@/utils/cookie'

// AI 平台（Python FastAPI）接口前缀
const baseURL = import.meta.env.VITE_APP_AI_API || '/dev-ai-api'

// 超时常量（毫秒），与后端超时表对齐（默认 short=20000）
export const AI_TIMEOUTS = {
  short: 20000,
  chatSync: 930000,
  llmTest: 300000,
  toolTest: 130000,
  knowledgeSearch: 60000
}

/**
 * 组合超时信号与外部取消信号。
 * 内部使用 AbortController + setTimeout 自行实现，不依赖 AbortSignal.timeout / AbortSignal.any（兼容 es2015 构建目标）。
 * @returns {{ signal: AbortSignal, cleanup: Function, didTimeout: Function }}
 */
export function composeSignal(timeoutMs, externalSignal) {
  const controller = new AbortController()
  let timer = null
  let timedOut = false
  const onExternalAbort = () => controller.abort()
  if (externalSignal) {
    if (externalSignal.aborted) {
      controller.abort()
    } else {
      externalSignal.addEventListener('abort', onExternalAbort, { once: true })
    }
  }
  if (timeoutMs > 0) {
    timer = setTimeout(() => {
      timedOut = true
      controller.abort()
    }, timeoutMs)
  }
  const cleanup = () => {
    if (timer) {
      clearTimeout(timer)
      timer = null
    }
    if (externalSignal) {
      externalSignal.removeEventListener('abort', onExternalAbort)
    }
  }
  return {
    signal: controller.signal,
    cleanup,
    didTimeout: () => timedOut
  }
}

/**
 * 登录失效处理（与 utils/axios.js 行为一致）
 */
export function handleAuthFailure() {
  ElMessageBox.confirm('用户登录状态已过期，您可以继续留在该页面，或重新登录', '系统提示', {
    confirmButtonText: '重新登录',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    store.dispatch('auth/fedLogOut').then(() => {
      window.location.href = '/'
    })
  }).catch(() => {
    // 用户选择留在当前页面
  })
}

/**
 * 权限不足处理（与 utils/axios.js 行为一致）
 */
export function handleForbidden(message) {
  ElMessage.error(message || '权限不足!')
  window.location.href = '/401'
}

function buildQuery(params) {
  if (!params || typeof params !== 'object') return ''
  const search = new URLSearchParams()
  Object.keys(params).forEach((key) => {
    const value = params[key]
    if (value === undefined || value === null || value === '') return
    search.append(key, value)
  })
  const query = search.toString()
  return query ? `?${query}` : ''
}

function rejectWith(code, message, data) {
  const error = new Error(message || 'AI服务请求失败')
  error.code = code
  error.data = data
  return Promise.reject(error)
}

/**
 * 调用 AI 平台（Python）接口
 * @param {String} path 接口路径（以 / 开头，不含 /api/v1）
 * @param {Object} options { method='GET', body, params, timeoutMs=20000, signal }
 */
export async function aiFetch(path, { method = 'GET', body, params, timeoutMs = AI_TIMEOUTS.short, signal } = {}) {
  const url = `${baseURL}${path}${buildQuery(params)}`
  const headers = {}
  const token = getUserToken()
  if (token) {
    headers.AGILE_TOKEN = token
  }
  const isFormData = typeof FormData !== 'undefined' && body instanceof FormData
  if (!isFormData && body !== undefined) {
    headers['Content-Type'] = 'application/json'
  }
  const composed = composeSignal(timeoutMs, signal)
  let response
  try {
    response = await fetch(url, {
      method,
      headers,
      body: body === undefined ? undefined : (isFormData ? body : JSON.stringify(body)),
      signal: composed.signal
    })
  } catch (err) {
    composed.cleanup()
    if (signal && signal.aborted) {
      const aborted = new Error('请求已取消')
      aborted.code = 'ABORTED'
      aborted.aborted = true
      return Promise.reject(aborted)
    }
    ElMessage.error('AI服务暂不可用')
    const error = new Error('AI服务暂不可用')
    error.code = 'NETWORK'
    error.cause = err
    return Promise.reject(error)
  }
  let res = null
  try {
    res = await response.json()
  } catch (e) {
    res = null
  } finally {
    composed.cleanup()
  }
  if (!res || typeof res !== 'object' || res.code === undefined) {
    ElMessage.error('AI服务暂不可用')
    return rejectWith('NETWORK', 'AI服务暂不可用')
  }
  if (res.code === 200) {
    return res.data
  }
  if (res.code === 401) {
    handleAuthFailure()
    return rejectWith(401, res.message || '登录状态已过期', res.data)
  }
  if (res.code === 403) {
    handleForbidden(res.message)
    return rejectWith(403, res.message || '权限不足', res.data)
  }
  const message = res.message || 'AI服务请求失败'
  ElMessage.error(message)
  return rejectWith(res.code, message, res.data)
}

/**
 * AI 平台 GET 请求
 */
export const aiGet = (path, params, options = {}) => aiFetch(path, { ...options, method: 'GET', params })

/**
 * AI 平台 POST 请求
 */
export const aiPost = (path, body, options = {}) => aiFetch(path, { ...options, method: 'POST', body })
