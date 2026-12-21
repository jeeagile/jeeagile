import hasRole from './permission/hasRole'
import hasPerm from './permission/hasPerm'

const install = function (app) {
  app.directive('hasRole', hasRole)
  app.directive('hasPerm', hasPerm)
}

export default install
