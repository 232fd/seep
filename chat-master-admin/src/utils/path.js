/**
 * 浏览器端 POSIX 路径解析，替代 Node 的 path.resolve（webpack 5 不再自动 polyfill Node 内置模块）
 */
export function resolve(...paths) {
  let resolved = ''
  for (let i = paths.length - 1; i >= 0; i--) {
    const p = paths[i]
    if (!p) continue
    resolved = p + '/' + resolved
    if (p.startsWith('/')) break
  }
  const isAbsolute = resolved.startsWith('/')
  const parts = []
  resolved.split('/').forEach(seg => {
    if (!seg || seg === '.') return
    if (seg === '..') {
      parts.pop()
    } else {
      parts.push(seg)
    }
  })
  return (isAbsolute ? '/' : '') + parts.join('/')
}

export default { resolve }
