import { createApp } from 'vue'
import App from './App.vue'
import router from './router'

const app = createApp(App)

app.config.errorHandler = (err, instance, info) => {
  console.error('【Vue 全局错误捕获】')
  console.error('错误类型:', info)
  console.error('错误详情:', err)
  console.error('组件实例:', instance)
  
  if (typeof window !== 'undefined') {
    window.dispatchEvent(new CustomEvent('app-error', {
      detail: {
        error: err,
        info,
        timestamp: Date.now()
      }
    }))
  }
}

app.config.warnHandler = (msg, instance, trace) => {
  console.warn('【Vue 警告】', msg)
  console.warn('组件:', instance)
  console.warn('调用栈:', trace)
}

app.use(router)

router.onError((err) => {
  console.error('【路由错误】', err)
})

router.beforeEach((to, from, next) => {
  try {
    next()
  } catch (err) {
    console.error('路由守卫异常:', err)
    next(false)
  }
})

app.mount('#app')

window.addEventListener('unhandledrejection', (event) => {
  console.error('【未处理的 Promise 异常】', event.reason)
  event.preventDefault()
})

window.addEventListener('error', (event) => {
  console.error('【全局错误】', event.message, event.filename, event.lineno)
})
