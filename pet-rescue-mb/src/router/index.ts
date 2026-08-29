import { createRouter, createWebHistory } from 'vue-router';
import { setupRouterGuard } from './guard';

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      component: () => import('@/layouts/DefaultLayout.vue'),
      children: [
        {
          path: '',
          name: 'home',
          component: () => import('@/views/home/index.vue'),
          meta: { requiresAuth: false, keepAlive: true }
        },
        {
          path: 'my',
          name: 'my',
          component: () => import('@/views/my/index.vue'),
          meta: { requiresAuth: true }
        },
        {
          path: 'community',
          name: 'community',
          component: () => import('@/views/community/index.vue'),
          meta: { requiresAuth: false }
        },
        {
          path: 'message',
          name: 'message',
          component: () => import('@/views/message/index.vue'),
          meta: { requiresAuth: true }
        }
      ]
    },
    {
      path: '/animals/:id',
      name: 'animalDetail',
      component: () => import('@/views/animal/detail/index.vue'),
      meta: { requiresAuth: false }
    },
    {
      path: '/organizations/:id',
      name: 'organizationDetail',
      component: () => import('@/views/organizations/detail.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/message/:sessionId',
      name: 'chatDetail',
      component: () => import('@/views/message/detail.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/events/:id',
      name: 'eventDetail',
      component: () => import('@/views/events/detail.vue'),
      meta: { requiresAuth: false }
    },
    {
      path: '/community/checkins/:id',
      name: 'communityCheckinDetail',
      component: () => import('@/views/community/checkin-detail.vue'),
      meta: { requiresAuth: false }
    },
    {
      path: '/donations/:id',
      name: 'donationDetail',
      component: () => import('@/views/donations/detail.vue'),
      meta: { requiresAuth: false }
    },
    {
      path: '/my/profile',
      name: 'profileEdit',
      component: () => import('@/views/my/profile/index.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/my/settings',
      name: 'settings',
      component: () => import('@/views/my/settings/index.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/my/adoption',
      name: 'myAdoption',
      component: () => import('@/views/my/adoption/index.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/my/adoption/:id',
      name: 'myAdoptionDetail',
      component: () => import('@/views/my/adoption/detail.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/my/volunteer',
      name: 'myVolunteer',
      component: () => import('@/views/my/volunteer/index.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/my/organization-application',
      name: 'myOrganizationApplication',
      component: () => import('@/views/my/organization-application/index.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/my/donation',
      name: 'myDonation',
      component: () => import('@/views/my/donation/index.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/my/events',
      name: 'myEvents',
      component: () => import('@/views/my/events/index.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/my/favorites',
      name: 'myFavorites',
      component: () => import('@/views/my/favorites/index.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/support',
      name: 'support',
      component: () => import('@/views/support/index.vue'),
      meta: { requiresAuth: false }
    },
    {
      path: '/login',
      name: 'login',
      component: () => import('@/views/login/index.vue'),
      meta: { requiresAuth: false }
    },
    {
      path: '/403',
      name: '403',
      component: () => import('@/views/error/403.vue')
    }
  ],
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) {
      return new Promise((resolve) => {
        setTimeout(() => resolve(savedPosition), 250);
      });
    }
    return { top: 0 };
  }
});

setupRouterGuard(router);

export default router;
