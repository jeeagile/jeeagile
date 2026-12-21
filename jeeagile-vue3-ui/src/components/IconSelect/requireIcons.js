// 收集 src/assets/icons/svg 下的图标名
// 只需要文件名，无需真正加载 svg 内容（图标由 vite-plugin-svg-icons 生成雪碧图）
const modules = import.meta.glob('../../assets/icons/svg/*.svg')
const re = /\/([^/]+)\.svg$/

const icons = Object.keys(modules).map(path => path.match(re)[1])

export default icons
