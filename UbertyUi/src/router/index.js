import { createRouter, createWebHistory } from 'vue-router';
import Index from '@/views/index/index.vue';
import Strains from '@/views/strains/index.vue';
import AdvancedSearch from '@/views/strains/advanced-search.vue';
import IsolationSourceSearch from '@/views/strains/isolation-source-search.vue';
import Team from '@/views/team/index.vue';
import Contact from '@/views/contact/index.vue';
import Statistics from '@/views/statistics/index.vue';
import Registry from '@/views/registry/index.vue';
import RestApi from '@/views/restapi/index.vue';
import Layout from '@/views/layout/index.vue';

const routes = [
  { path: '/', 
    component: Layout,
    redirect: '/index',
    children: [
      { path: '/index', component: Index },
      { path: '/strains', component: Strains },
      { path: '/strains/advanced-search', component: AdvancedSearch },
      { path: '/strains/isolation-source-search', component: IsolationSourceSearch },
      { path: '/restapi', component: RestApi },
      { path: '/registry', component: Registry },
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