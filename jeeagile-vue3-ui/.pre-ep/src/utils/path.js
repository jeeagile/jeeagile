/**
 * 浏览器端的路径拼接工具，与 path-browserify 的 resolve 语义一致：
 * 参数不足或全部为相对路径时，回退到根目录 /
 */
export function resolve(...args) {
  let resolvedPath = ''
  let resolvedAbsolute = false
  for (let i = args.length - 1; i >= -1 && !resolvedAbsolute; i--) {
    const next = i >= 0 ? args[i] : '/'
    if (typeof next !== 'string' || next.length === 0) {
      continue
    }
    resolvedPath = resolvedPath ? `${next}/${resolvedPath}` : next
    resolvedAbsolute = next.charAt(0) === '/'
  }
  const isAbsolute = resolvedPath.charAt(0) === '/'
  const segments = []
  resolvedPath.split('/').forEach(segment => {
    if (!segment || segment === '.') {
      return
    }
    if (segment === '..') {
      if (segments.length) {
        segments.pop()
      } else if (!isAbsolute) {
        segments.push('..')
      }
      return
    }
    segments.push(segment)
  })
  let output = segments.join('/')
  if (isAbsolute) {
    return `/${output}`
  }
  return output || '.'
}

export default { resolve }
