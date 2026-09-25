import { createRouter, createWebHistory } from 'vue-router';
import Index from '@/views/index/index.vue';
import Strains from '@/views/strains/index.vue';
import Team from '@/views/team/index.vue';
import Contact from '@/views/contact/index.vue';
import Statistics from '@/views/statistics/index.vue';
import Introduction from '@/views/introduction/index.vue';
import RestApi from '@/views/restapi/index.vue';
import Syncom from '@/views/syncom/index.vue';
import Layout from '@/views/layout/index.vue';

const routes = [
  { path: '/', 
    component: Layout,
    redirect: '/index',
    children: [
      { path: '/index', component: Index },
      { path: '/strains', component: Strains },
      { path: '/strains/advanced-search', component: () => import('@/views/strains/AdvancedSearch.vue') },
      { path: '/strains/isolation-source-search', redirect: '/strains' },
      { path: '/syncom', component: Syncom },
      { path: '/restapi', component: RestApi },
      { path: '/introduction', component: Introduction },
      { path: '/registry', redirect: '/statistics' },
      { path: '/statistics', component: Statistics },
      { path: '/team', component: Team },
      { path: '/contact', component: Contact }
    ]
  }
];

const router = createRouter({
  history: createWebHistory(),
  routes,
});

export default router;
