import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'
import PageHeader from './components/PageHeader.vue'
import './style.css'

const app = createApp(App)
const pinia = createPinia()

app.component('PageHeader', PageHeader)
app.use(pinia)
app.use(router)

app.mount('#app')
