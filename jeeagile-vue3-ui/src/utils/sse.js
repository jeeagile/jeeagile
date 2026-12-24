import { getUserToken } from '@/utils/cookie'
import { handleAuthFailure, handleForbidden } from '@/utils/aiRequest'

// AI 平台（Python FastAPI）接口前缀
const baseURL = import.meta.env.VITE_APP_AI_API || '/dev-ai-api'

/**
 * 解析单个 SSE 事件块（event: xxx\ndata: yyy）
 */
function parseEventBlock(block) {
  let event = 'message'
  const dataLines = []
  block.split('\n').forEach((line) => {
    if (!line || line.startsWith(':')) return
    if (line.startsWith('event:')) {
      event = line.slice(6).trim()
    } else if (line.startsWith('data:')) {
      const value = line.slice(5)
      dataLines.push(value.startsWith(' ') ? value.slice(1) : value)
    }
  })
  if (!dataLines.length) return null
  const raw = dataLines.join('\n')
  let data
  try {
    data = JSON.parse(raw)
  } catch (e) {
    data = raw
  }
  return { event, data }
}

/**
 * 创建 AI 平台 SSE 连接（POST fetch + ReadableStream）
 * @param {Object} options { path, body, onEvent(event, data), onError(err), onDone(), signal? }
 * @returns {{ abort: Function }}
 */
export function createAiSse({ path, body, onEvent, onError, onDone, signal }) {
  const controller = new AbortController()
  let externalAbortHandler = null
  if (signal) {
    if (signal.aborted) {
      controller.abort()
    } else {
      externalAbortHandler = () => controller.abort()
      signal.addEventListener('abort', externalAbortHandler, { once: true })
    }
  }
  let finished = false
  const finish = () => {
    if (finished) return
    finished = true
    if (signal && externalAbortHandler) {
      signal.removeEventListener('abort', externalAbortHandler)
    }
    if (typeof onDone === 'function') onDone()
  }
  const emit = (event, data) => {
    if (typeof onEvent === 'function') onEvent(event, data)
  }
  const run = async () => {
    try {
      const headers = { Accept: 'text/event-stream' }
      const token = getUserToken()
      if (token) {
        headers.AGILE_TOKEN = token
      }
      if (body !== undefined) {
        headers['Content-Type'] = 'application/json'
      }
      const response = await fetch(`${baseURL}${path}`, {
        method: 'POST',
        headers,
        body: body === undefined ? undefined : JSON.stringify(body),
        signal: controller.signal
      })
      const contentType = response.headers.get('content-type') || ''
      if (!response.ok || contentType.indexOf('text/event-stream') === -1) {
        let errData = null
        try {
          errData = await response.json()
        } catch (e) {
          errData = null
        }
        const err = new Error((errData && errData.message) || 'AI服务暂不可用')
        err.code = errData ? errData.code : 'NETWORK'
        err.data = errData ? errData.data : undefined
        if (err.code === 401) {
          handleAuthFailure()
        } else if (err.code === 403) {
          handleForbidden(err.message)
        }
        if (typeof onError === 'function') onError(err)
        return
      }
      const reader = response.body.getReader()
      const decoder = new TextDecoder('utf-8')
      let buffer = ''
      // eslint-disable-next-line no-constant-condition
      while (true) {
        const { value, done } = await reader.read()
        if (finished) break
        if (done) break
        buffer += decoder.decode(value, { stream: true }).replace(/\r\n/g, '\n')
        let index = buffer.indexOf('\n\n')
        while (index !== -1) {
          const block = buffer.slice(0, index)
          buffer = buffer.slice(index + 2)
          const parsed = parseEventBlock(block)
          if (parsed) emit(parsed.event, parsed.data)
          index = buffer.indexOf('\n\n')
        }
      }
      if (!finished) {
        buffer += decoder.decode().replace(/\r\n/g, '\n')
        if (buffer.trim()) {
          const parsed = parseEventBlock(buffer)
          if (parsed) emit(parsed.event, parsed.data)
        }
      }
    } catch (err) {
      if (!controller.signal.aborted) {
        const error = new Error('AI服务暂不可用')
        error.code = 'NETWORK'
        error.cause = err
        if (typeof onError === 'function') onError(error)
      }
    } finally {
      finish()
    }
  }
  run()
  return {
    abort() {
      if (finished) return
      controller.abort()
      finish()
    }
  }
}
