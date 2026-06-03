import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import HomeView from '@/views/HomeView.vue'
import LoginView from '@/views/LoginView.vue'
import RegisterView from '@/views/RegisterView.vue'
import AdminLayout from '@/layouts/AdminLayout.vue'
import TaxonomyAdminView from '@/views/admin/TaxonomyAdminView.vue'
import UserAdminView from '@/views/admin/UserAdminView.vue'
import ReviewAdminView from '@/views/admin/ReviewAdminView.vue'
import ListingAdminView from '@/views/admin/ListingAdminView.vue'
import DashboardAdminView from '@/views/admin/DashboardAdminView.vue'
import SiteBrandingAdminView from '@/views/admin/SiteBrandingAdminView.vue'
import PublishView from '@/views/PublishView.vue'
import MyListingsView from '@/views/MyListingsView.vue'
import ListingEditView from '@/views/ListingEditView.vue'
import SearchResultsView from '@/views/SearchResultsView.vue'
import ListingPublicDetailView from '@/views/ListingPublicDetailView.vue'
import MyApplicationsView from '@/views/MyApplicationsView.vue'
import ListingApplicationsView from '@/views/ListingApplicationsView.vue'
import MessagesView from '@/views/MessagesView.vue'
import ChatView from '@/views/ChatView.vue'
import ProfileCenterView from '@/views/ProfileCenterView.vue'
import ProfileEditView from '@/views/ProfileEditView.vue'
import { fetchCurrentUser } from '@/api/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      name: 'home',
      component: HomeView,
    },
    {
      path: '/search',
      name: 'search',
      component: SearchResultsView,
    },
    {
      path: '/listings/:id',
      name: 'listing-public-detail',
      component: ListingPublicDetailView,
    },
    {
      path: '/login',
      name: 'login',
      component: LoginView,
    },
    {
      path: '/register',
      name: 'register',
      component: RegisterView,
    },
    {
      path: '/publish',
      name: 'publish',
      component: PublishView,
      meta: { requiresAuth: true },
    },
    {
      path: '/my/listings',
      name: 'my-listings',
      component: MyListingsView,
      meta: { requiresAuth: true },
    },
    {
      path: '/my/applications',
      name: 'my-applications',
      component: MyApplicationsView,
      meta: { requiresAuth: true },
    },
    {
      path: '/my/listings/:id/applications',
      name: 'listing-applications',
      component: ListingApplicationsView,
      meta: { requiresAuth: true },
    },
    {
      path: '/my/listings/:id/edit',
      name: 'listing-edit',
      component: ListingEditView,
      meta: { requiresAuth: true },
    },
    {
      path: '/profile',
      name: 'profile',
      component: ProfileCenterView,
      meta: { requiresAuth: true },
    },
    {
      path: '/profile/edit',
      name: 'profile-edit',
      component: ProfileEditView,
      meta: { requiresAuth: true },
    },
    {
      path: '/messages',
      name: 'messages',
      component: MessagesView,
      meta: { requiresAuth: true },
    },
    {
      path: '/messages/:id',
      name: 'chat',
      component: ChatView,
      meta: { requiresAuth: true },
    },
    {
      path: '/admin',
      component: AdminLayout,
      meta: { requiresAuth: true, requiresAdmin: true },
      redirect: '/admin/dashboard',
      children: [
        {
          path: 'dashboard',
          name: 'admin-dashboard',
          component: DashboardAdminView,
        },
        {
          path: 'taxonomies',
          name: 'admin-taxonomies',
          component: TaxonomyAdminView,
        },
        {
          path: 'users',
          name: 'admin-users',
          component: UserAdminView,
        },
        {
          path: 'reviews',
          name: 'admin-reviews',
          component: ReviewAdminView,
        },
        {
          path: 'listings',
          name: 'admin-listings',
          component: ListingAdminView,
        },
        {
          path: 'settings/site',
          name: 'admin-site-branding',
          component: SiteBrandingAdminView,
        },
      ],
    },
  ],
})

router.beforeEach(async (to) => {
  if (!to.meta.requiresAuth) {
    return true
  }
  try {
    const res = await fetchCurrentUser()
    if (res.code !== 200 || !res.data) {
      return { path: '/login', query: { redirect: to.fullPath } }
    }
    if (to.meta.requiresAdmin && res.data.roleCode !== 'ADMIN') {
      ElMessage.error('需要管理员权限')
      return '/'
    }
    return true
  } catch {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
})

export default router
