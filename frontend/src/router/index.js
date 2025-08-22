import { createWebHistory, createRouter } from 'vue-router'
import customerOverview from '../views/customerOverview.vue'
import customerDetail from '../views/customerDetail.vue'
import readingOverview from '../views/readingOverview.vue'
import readingDetail from '../views/readingDetail.vue'
import readingAnalyze from '../views/readingAnalyze.vue'

const routes = [
    {
        "path": "/",
        "redirect": "/customers"
    },
    {
        "path": "/customers",
        "component": customerOverview
    },
    {
        "path": "/customers-detail/:id?",
        "component": customerDetail
    },
    {
        "path": "/readings",
        "component": readingOverview
    },
    {
        "path": "/readings-detail/:id?",
        "component": readingDetail
    },
    {
        "path": "/readings-analyze",
        "component": readingAnalyze
    }
]

const router = createRouter({
    history: createWebHistory(),
    routes
})

export default router