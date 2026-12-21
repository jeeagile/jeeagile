import 'virtual:svg-icons-register'
import SvgIcon from '@/components/SvgIcon'

/**
 * svg 图标全局组件注册
 */
export default function installSvgIcon(app) {
  app.component('SvgIcon', SvgIcon)
}
