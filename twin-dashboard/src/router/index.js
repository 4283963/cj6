import { createRouter, createWebHashHistory } from 'vue-router'

const routes = [
  {
    path: '/',
    redirect: '/twin/factory'
  },
  {
    path: '/twin/factory',
    name: 'FactoryTwin',
    component: () => import('../views/FactoryTwin.vue')
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

export default router
