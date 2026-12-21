import vueCron from './index.vue'

export let cron = vueCron

export default {
  install(app) {
    app.component(vueCron.name, vueCron)
  }
}
