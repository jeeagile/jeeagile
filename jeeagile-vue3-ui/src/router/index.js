import { createRouter, createWebHistory } from 'vue-router'

import store from '@/store'

import NProgress from 'nprogress'
import 'nprogress/nprogress.css'

import { ElMessage } from 'element-plus'

import { getUserToken, removeUserToken, getUserTenantId, getUserTenantSign } from '@/utils/cookie'

import Layout from '@/layout/index'

export const agileRouter = [
  {
    path: '/redirect',
    component: Layout,
    hidden: true,
    children: [
      {
        path: '/redirect/:path(.*)',
        component: () => import('@/components/Redirect')
      }
    ]
  },
  {
    path: '/404',
    hidden: true,
    component: () => import('@/components/Error/404')
  },
  {
    path: '/401',
    hidden: true,
    component: () => import('@/components/Error/401')
  },
  {
    path: '/login',
    hidden: true,
    component: () => import('@/views/login')
  },
  {
    path: '',
    component: Layout,
    redirect: '/home',
    children: [
      {
        path: 'home',
        name: '首页',
        meta: { title: '首页', icon: 'dashboard', noCache: true, affix: true },
        component: () => import('@/views/home')
      }
    ]
  },
  {
    path: '/user',
    component: Layout,
    hidden: true,
    redirect: 'noredirect',
    children: [
      {
        path: 'person',
        name: 'Person',
        component: () => import('@/views/system/person/index'),
        meta: { title: '个人中心', icon: 'user' }
      }
    ]
  },
  {
    path: '/dict',
    component: Layout,
    hidden: true,
    children: [
      {
        path: 'type/data/:dictTypeId(.*)',
        component: () => import('@/views/system/dict/data'),
        name: 'Data',
        meta: { title: '字典数据', icon: '' }
      }
    ]
  },
  {
    path: '/tool',
    component: Layout,
    hidden: true,
    children: [
      {
        path: 'form/drawer',
        component: () => import('@/views/tool/form/FormDrawer'),
        name: 'FormDrawer',
        meta: { title: '表单运行', icon: '' },
        params: {}
      }
    ]
  },
  {
    path: '/quartz',
    component: Layout,
    hidden: true,
    children: [
      {
        path: 'logger/:jobCode(.*)',
        component: () => import('@/views/quartz/logger/index'),
        name: 'JobLogger',
        meta: { title: '执行日志' }
      }
    ]
  },
  {
    path: '/generator',
    component: Layout,
    hidden: true,
    children: [
      {
        path: 'edit/:tableId(.*)',
        component: () => import('@/views/tool/generator/editTable'),
        name: 'GenEdit',
        meta: { title: '修改生成配置' }
      }
    ]
  },
  {
    path: '/process',
    component: Layout,
    hidden: true,
    children: [
      {
        path: 'form/designer/:formId(.*)',
        component: () => import('@/views/process/form/designer'),
        name: 'FormDesigner',
        meta: { title: '表单设计' }
      },
      {
        path: 'designer/:processId(.*)',
        component: () => import('@/views/process/designer/designer'),
        name: 'ProcessDesigner',
        meta: { title: '流程设计' }
      },
      {
        path: 'definition/:processId(.*)',
        component: () => import('@/views/process/definition/index'),
        name: 'ProcessDefinition',
        meta: { title: '流程定义' }
      },
      {
        path: 'order/detail/:orderId(.*)',
        component: () => import('@/views/process/order/detail'),
        name: 'DetailOrder',
        meta: { title: '流程工单信息' }
      }
    ]
  },
  {
    path: '/drools',
    component: Layout,
    hidden: true,
    children: [
      {
        path: 'model/field/:modelId(.*)',
        component: () => import('@/views/drools/model/field'),
        name: 'ModelField',
        meta: { title: '数据对象字段' }
      },
      {
        path: 'rule/designer/:ruleId(.*)',
        component: () => import('@/views/drools/rule/designer'),
        name: 'RuleDesigner',
        meta: { title: '规则设计' }
      },
      {
        path: 'scene/execute/:sceneId(.*)',
        component: () => import('@/views/drools/scene/execute'),
        name: 'SceneExecute',
        meta: { title: '规则场景执行' }
      }
    ]
  },
  {
    path: '/ai',
    component: Layout,
    hidden: true,
    children: [
      {
        path: 'knowledge/document/:knowledgeId(.*)',
        component: () => import('@/views/ai/document/index'),
        name: 'AiDocument',
        meta: { title: '文档管理' }
      },
      {
        path: 'workflow/designer/:workflowId(.*)',
        component: () => import('@/views/ai/workflow/designer'),
        name: 'AiWorkflowDesigner',
        meta: { title: '工作流设计' }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: agileRouter
})

export default router

NProgress.configure({ showSpinner: false })
const whiteList = ['/login'] // no Redirect whitelist
let hasRoutesAdded = false // 防止重复添加路由导致重定向循环
router.beforeEach((to, from, next) => {
  NProgress.start()
  if (getUserToken()) {
    if (to.path === '/login') {
      next({ path: '/' })
      NProgress.done()
    } else {
      if (store.getters.userRole.length === 0 && !hasRoutesAdded) {
        store.dispatch('auth/getInfo').then(() => {
          store.dispatch('auth/getRoutes').then(accessRoutes => {
            hasRoutesAdded = true
            const routeList = Array.isArray(accessRoutes) ? accessRoutes : [accessRoutes]
            routeList.forEach(itemRoute => router.addRoute(itemRoute))
            // 重新进入原地址，让新加入的动态路由生效
            next({ path: to.path, query: to.query, hash: to.hash, replace: true })
          }).catch(err => {
            // getRoutes 失败（登录过期等），统一走错误处理
            removeUserToken()
            hasRoutesAdded = true
            next()
            store.dispatch('auth/fedLogOut').then(() => {
              const tenantId = getUserTenantId()
              const tenantSign = getUserTenantSign()
              if (tenantId && tenantSign) {
                router.replace(`/login?tenantId=${tenantId}&tenantSign=${tenantSign}`).catch(() => {})
              } else {
                router.replace('/login').catch(() => {})
              }
            })
          })
        }).catch(err => {
          // 同步清除 token，防止守卫再次检测到 token 导致重定向循环
          removeUserToken()
          hasRoutesAdded = true // 防止重复尝试获取路由
          // 先同步调用 next() 完成当前导航守卫，避免异步 next() 导致 NavigationCancelledError
          next()
          store.dispatch('auth/fedLogOut').then(() => {
            ElMessage.error(err)
            const tenantId = getUserTenantId()
            const tenantSign = getUserTenantSign()
            if (tenantId && tenantSign) {
              router.replace(`/login?tenantId=${tenantId}&tenantSign=${tenantSign}`).catch(() => {})
            } else {
              router.replace('/login').catch(() => {})
            }
          })
        })
      } else {
        next()
      }
    }
  } else {
    // 没有token
    if (whiteList.indexOf(to.path) !== -1) {
      next()
    } else {
      const tenantId = getUserTenantId()
      const tenantSign = getUserTenantSign()
      if (tenantId && tenantSign) {
        next(`/login?tenantId=${tenantId}&tenantSign=${tenantSign}`)
      } else {
        next(`/login?redirect=${to.fullPath}`)
      }
      NProgress.done()
    }
  }
})

router.afterEach(() => {
  NProgress.done()
})

