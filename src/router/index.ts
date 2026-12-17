import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'Login',
      component: () => import('@/views/Login.vue'),
      meta: { requiresAuth: false }
    },
    {
      path: '/register',
      name: 'Register',
      component: () => import('@/views/Register.vue'),
      meta: { requiresAuth: false }
    },
    {
      path: '/',
      name: 'Home',
      component: () => import('@/views/Home.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/community',
      name: 'Community',
      component: () => import('@/views/Community.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/community/post/:id',
      name: 'CommunityPostDetail',
      component: () => import('@/views/CommunityPostDetail.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/creator',
      name: 'Creator',
      component: () => import('@/views/Creator.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/ai-create',
      name: 'AiCreate',
      component: () => import('@/components/AiCreator.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/market',
      name: 'Market',
      component: () => import('@/views/Market.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/profile',
      name: 'Profile',
      component: () => import('@/views/Profile.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/script/:id',
      name: 'ScriptDetail',
      component: () => import('@/views/ScriptDetail.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/game/play',
      name: 'GamePlay',
      component: () => import('@/views/GamePlay.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/rooms',
      name: 'Rooms',
      component: () => import('@/views/Rooms.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/room/:roomId',
      name: 'RoomDetail',
      component: () => import('@/views/RoomDetail.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/admin/scripts',
      name: 'AdminScripts',
      component: () => import('@/views/admin/ScriptAudit.vue'),
      meta: { requiresAuth: true, requiresAdmin: true }
    },
    {
      path: '/admin/script/:id/detail',
      name: 'AdminScriptDetail',
      component: () => import('@/views/admin/ScriptAuditDetail.vue'),
      meta: { requiresAuth: true, requiresAdmin: true }
    },
    {
      path: '/my-scripts',
      name: 'MyScripts',
      component: () => import('@/views/MyScripts.vue'),
      meta: { requiresAuth: true }
    }
  ]
})

router.beforeEach((to, _from) => {
  const token = localStorage.getItem('token')
  if (to.meta.requiresAuth && !token) {
    return '/login'
  } else if ((to.path === '/login' || to.path === '/register') && token) {
    return '/'
  } else {
    return true
  }
})

export default router