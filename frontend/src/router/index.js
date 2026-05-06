import { createRouter, createWebHistory } from 'vue-router'

import AppShell from '@/layouts/AppShell.vue'
import LibraryView from '@/modules/papers/views/LibraryView.vue'
import PaperDetailView from '@/modules/papers/views/PaperDetailView.vue'
import PaperReaderView from '@/modules/papers/views/PaperReaderView.vue'
import WorkbenchView from '@/modules/workbench/views/WorkbenchView.vue'
import DiscoverView from '@/views/DiscoverView.vue'
import HomeView from '@/views/HomeView.vue'
import TasksView from '@/views/TasksView.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      component: AppShell,
      children: [
        {
          path: '',
          redirect: { name: 'home' },
        },
        {
          path: 'home',
          name: 'home',
          component: HomeView,
        },
        {
          path: 'workbench',
          name: 'workbench',
          component: WorkbenchView,
        },
        {
          path: 'library',
          name: 'library',
          component: LibraryView,
        },
        {
          path: 'library/:paperId',
          name: 'paper-detail',
          component: PaperDetailView,
          props: true,
        },
        {
          path: 'library/:paperId/reader',
          name: 'paper-reader',
          component: PaperReaderView,
          props: true,
        },
        {
          path: 'tasks',
          name: 'tasks',
          component: TasksView,
        },
        {
          path: 'discover',
          name: 'discover',
          component: DiscoverView,
        },
      ],
    },
  ],
})

export default router
