import { createApp } from 'vue'
import ElButton from 'element-plus/es/components/button/index.mjs'
import ElIcon from 'element-plus/es/components/icon/index.mjs'
import ElInput from 'element-plus/es/components/input/index.mjs'
import ElScrollbar from 'element-plus/es/components/scrollbar/index.mjs'
import 'element-plus/es/components/button/style/css'
import 'element-plus/es/components/icon/style/css'
import 'element-plus/es/components/input/style/css'
import 'element-plus/es/components/message/style/css'
import 'element-plus/es/components/scrollbar/style/css'
import App from './App.vue'
import './style.css'

const app = createApp(App)

app.component(ElButton.name, ElButton)
app.component(ElIcon.name, ElIcon)
app.component(ElInput.name, ElInput)
app.component(ElScrollbar.name, ElScrollbar)

app.mount('#app')