import { getUserInfo, getUserMenu, login, logout } from '@/api/auth'
import { getUserToken, removeUserToken, setUserToken } from '@/utils/cookie'
import { agileRouter } from '@/router'
import Layout from '@/layout/index'
import RouterView from '@/components/RouterView'
import { handleTree } from '@/utils/agile'
import { SysMenuKind } from '@/components/AgileDict/system'
import { OnlinePageType } from '@/components/AgileDict/online'
import personAvatar from '@/assets/images/person.jpg'

// 业务视图组件，按路径动态加载
const viewModules = import.meta.glob('/src/views/**/*.vue')


const state = {
  userId: '',
  userName: '',
  nickName: '',
  userAvatar: '',
  userRole: [],
  userPerm: [],
  userRoute: [],
  userAddRoute: [],
  userToken: getUserToken()
}

const mutations = {
  SET_USER_ID: (state, userId) => {
    state.userId = userId
  },
  SET_USER_NAME: (state, userName) => {
    state.userName = userName
  },
  SET_NICK_NAME: (state, nickName) => {
    state.nickName = nickName
  },
  SET_USER_AVATAR: (state, userAvatar) => {
    state.userAvatar = userAvatar
  },
  SET_USER_ROLE: (state, userRole) => {
    state.userRole = userRole
  },
  SET_USER_ROUTE: (state, routes) => {
    state.userAddRoute = routes
    state.userRoute = agileRouter.concat(routes)
  },
  SET_USER_PERM: (state, userPerm) => {
    state.userPerm = userPerm
  },
  SET_USER_TOKEN: (state, userToken) => {
    state.userToken = userToken
  }
}

const actions = {
  login({ commit }, loginUser) {
    return new Promise((resolve, reject) => {
      login(loginUser).then(response => {
        const { data } = response
        commit('SET_USER_TOKEN', data.userToken)
        setUserToken(data.userToken)
        resolve()
      }).catch(error => {
        reject(error)
      })
    })
  },
  getInfo({ commit, state }) {
    return new Promise((resolve, reject) => {
      getUserInfo(state.userToken).then(response => {
        const userInfo = response.data
        const userAvatar = userInfo.userAvatar === '' ? personAvatar : import.meta.env.VITE_APP_BASE_API + userInfo.userAvatar
        if (userInfo.userPermList && userInfo.userPermList.length > 0) {
          commit('SET_USER_ROLE', userInfo.userRoleList)
          commit('SET_USER_PERM', userInfo.userPermList)
        } else {
          commit('SET_USER_ROLE', ['ROLE_DEFAULT'])
        }
        commit('SET_USER_ID', userInfo.userId)
        commit('SET_USER_NAME', userInfo.userName)
        commit('SET_NICK_NAME', userInfo.nickName)
        commit('SET_USER_AVATAR', userAvatar)
        resolve(userInfo)
      }).catch(error => {
        reject(error)
      })
    })
  },
  getRoutes({ commit }) {
    return new Promise((resolve, reject) => {
      // 向后端请求路由数据
      getUserMenu().then(response => {
        let asyncRoutes = buildUserRoutes(response.data)
        let accessedRoutes = filterAsyncRoutes(asyncRoutes)
        accessedRoutes.push({ path: '/:pathMatch(.*)*', redirect: '/404', hidden: true })
        commit('SET_USER_ROUTE', accessedRoutes)
        resolve(accessedRoutes)
      }).catch(err => {
        reject(err)
      })
    })
  },
  // user logout
  logout({ commit, state, dispatch }) {
    return new Promise((resolve, reject) => {
      logout(state.token).then(() => {
        commit('SET_USER_TOKEN', '')
        commit('SET_USER_ROLE', [])
        commit('SET_USER_PERM', [])
        removeUserToken()
        resolve()
      }).catch(error => {
        reject(error)
      })
    })
  },
  // 前端 登出
  fedLogOut({ commit }) {
    return new Promise(resolve => {
      commit('SET_USER_TOKEN', '')
      removeUserToken()
      resolve()
    })
  },
  // remove token
  resetToken({ commit }) {
    return new Promise(resolve => {
      commit('SET_USER_TOKEN', '')
      commit('SET_USER_ROLE', [])
      commit('SET_USER_PERM', [])
      removeUserToken()
      resolve()
    })
  }
}

/**
 * Filter asynchronous routing tables by recursion
 * @param routes asyncRoutes
 * @param roles
 */
export function filterAsyncRoutes(asyncRoutes) {
  return asyncRoutes.filter(route => {
    if (route.component) {
      // Layout组件特殊处理
      if (route.component === 'Layout') {
        route.component = Layout
      } else if (route.component === 'RouterView') {
        route.component = RouterView
      } else {
        route.component = loadView(route.component)
      }
    }
    if (route.children !== null && route.children && route.children.length) {
      route.children = filterAsyncRoutes(route.children)
    }
    return true
  })
}

function buildUserRoutes(userMenu) {
  const routerList = []
  if (!Array.isArray(userMenu)) return routerList
  const usedNames = new Set()
  userMenu.forEach(menu => {
    let router = {
      id: menu.id,
      parentId: menu.parentId,
      name: menu.menuName,
      component: handleMenuComponent(menu),
      path: handleMenuPath(menu),
      meta: {
        title: menu.menuName,
        icon: menu.menuIcon
      },
      props: {}
    }
    // 同名路由后注册会覆盖先注册的，菜单名重复时不再声明 name
    if (usedNames.has(router.name)) {
      delete router.name
    } else {
      usedNames.add(router.name)
    }
    if (menu.menuKind === SysMenuKind.ONLINE || menu.menuKind === SysMenuKind.ORDER) {
      router.props.pageId = menu.pageId
      router.props.processId = menu.processId
      router.props.pageType = menu.menuKind === SysMenuKind.ONLINE ? OnlinePageType.QUERY : OnlinePageType.ORDER
    }
    routerList.push(router)
  })
  return handleTree(routerList)
}


function handleMenuPath(menu) {
  let routerPath = menu.menuPath
  // 非外链并且是一级目录（类型为目录）
  if (menu.parentId === '0' && 'M' === menu.menuType && menu.menuFrame === '0') {
    routerPath = '/' + menu.menuPath
  } else if (isMenuFrame(menu)) {
    routerPath = '/'
  }
  return routerPath
}

function handleMenuComponent(menu) {
  if (menu.menuKind === SysMenuKind.ONLINE || menu.menuKind === SysMenuKind.ORDER) {
    return 'online/index'
  }
  if (menu.menuComp && !isMenuFrame(menu)) {
    return menu.menuComp
  } else if (!menu.menuComp && isRouteView(menu)) {
    return 'RouterView'
  }
  return 'Layout'
}

function isMenuFrame(menu) {
  return menu.parentId === '0' && 'C' === menu.menuType && menu.menuFrame === '0'
}

function isRouteView(menu) {
  return menu.parentId != '0' && 'M' === menu.menuType
}

export const loadView = (view) => {
  const name = String(view).replace(/^\/+/, '').replace(/\.vue$/, '')
  const keys = [`/src/views/${name}.vue`, `/src/views/${name}/index.vue`]
  const loader = keys.map(key => viewModules[key]).find(item => !!item)
  if (!loader) {
    console.error(`[router] 未找到菜单对应的视图组件: ${keys.join(', ')}`)
    return () => import('@/components/Error/404')
  }
  return loader
}

export default {
  namespaced: true,
  state,
  mutations,
  actions
}
