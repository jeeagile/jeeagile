export const appHolder = { app: null }

/**
 * 记录主应用实例，供独立挂载场景（如 $dialog 动态弹窗）复用 appContext，
 * 从而继承全局组件、全局属性与插件
 */
export function setAppInstance(app) {
  appHolder.app = app
}

export function getAppContext() {
  return appHolder.app ? appHolder.app._context : null
}
