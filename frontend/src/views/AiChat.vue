<template>
  <div class="chat-container">
    <div class="chat-sidebar">
      <div class="sidebar-head">
        <span>历史会话</span>
        <el-button size="small" type="primary" text @click="newSession">新会话</el-button>
      </div>
      <div class="session-list">
        <div v-for="s in sessions" :key="s.id"
             class="session-item"
             :class="{ active: s.id === currentSessionId }"
             @click="openSession(s.id)">
          {{ s.title }}
        </div>
        <el-empty v-if="sessions.length === 0" description="暂无会话" :image-size="50" />
      </div>
    </div>

    <div class="chat-main">
      <div class="chat-head">
        <el-icon><ChatDotRound /></el-icon>
        <span>智慧租车智能客服</span>
        <el-tag size="small" type="success">AI 在线</el-tag>
      </div>
      <div class="chat-messages" ref="msgBox">
        <div v-for="(m, i) in messages" :key="i"
             class="msg"
             :class="m.role === 'USER' ? 'msg-user' : 'msg-bot'">
          <div class="bubble">
            <div v-if="m.role === 'ASSISTANT' && m.intent && m.intent !== '闲聊'" class="intent-tag">
              识别意图：{{ m.intent }}
            </div>
            <div class="msg-text">{{ m.content }}</div>
          </div>
        </div>
        <div v-if="messages.length === 0" class="welcome">
          <el-icon :size="48"><ChatDotRound /></el-icon>
          <p>您好！我是智慧租车智能客服 🤖</p>
          <p>可以问我：车型推荐、租金价格、所需证件、租车流程，或直接说"租XX车X天"下单</p>
          <div class="quick-questions">
            <el-button v-for="q in quick" :key="q" size="small" @click="sendQuick(q)">{{ q }}</el-button>
          </div>
        </div>
      </div>
      <div class="chat-input">
        <el-input v-model="input" type="textarea" :rows="2" placeholder="输入您的问题…" @keydown.enter.prevent="send" />
        <el-button type="primary" :loading="loading" @click="send">发送</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { aiChat, aiSessions, aiMessages } from '../api'
import { useUserStore } from '../store/user'

const userStore = useUserStore()
const sessions = ref([])
const messages = ref([])
const currentSessionId = ref(null)
const input = ref('')
const loading = ref(false)
const msgBox = ref()
const quick = ['有什么车型推荐？', '租车需要什么证件？', '租车多少钱一天？', '租本田CR-V 3天']
let socket = null

async function loadSessions() {
  const res = await aiSessions()
  sessions.value = res.data
}

function closeSocket() {
  if (socket) {
    try {
      socket.onclose = null
      socket.onerror = null
      socket.close()
    } catch (e) { /* ignore */ }
    socket = null
  }
}

async function openSession(id) {
  closeSocket()
  loading.value = false
  currentSessionId.value = id
  const res = await aiMessages(id)
  messages.value = res.data
  scrollBottom()
}

function newSession() {
  closeSocket()
  loading.value = false
  currentSessionId.value = null
  messages.value = []
}

async function send() {
  const text = input.value.trim()
  if (!text || loading.value) return
  input.value = ''
  messages.value.push({ role: 'USER', content: text, intent: '' })
  scrollBottom()
  loading.value = true
  streamChat(text)
}

// WebSocket 流式对话：优先走 /api/ws/ai，连接失败时降级为原 REST 接口
function streamChat(text) {
  const token = userStore.token || localStorage.getItem('token') || ''
  if (!token) {
    fallbackChat(text)
    return
  }
  const protocol = location.protocol === 'https:' ? 'wss' : 'ws'
  let aiIndex = -1
  let settled = false
  let failed = false
  let ws
  try {
    ws = new WebSocket(`${protocol}://${location.host}/api/ws/ai?token=${encodeURIComponent(token)}`)
    socket = ws
  } catch (e) {
    fallbackChat(text)
    return
  }

  function handleFailure() {
    if (settled || failed) return
    failed = true
    try { ws.close() } catch (e) { /* ignore */ }
    if (aiIndex >= 0) {
      if (!messages.value[aiIndex].content) {
        messages.value[aiIndex].content = '抱歉，连接中断，请稍后重试。'
      }
      loading.value = false
      scrollBottom()
    } else {
      fallbackChat(text)
    }
  }

  ws.onopen = () => {
    ws.send(JSON.stringify({ sessionId: currentSessionId.value, message: text }))
  }
  ws.onmessage = (ev) => {
    let data
    try {
      data = JSON.parse(ev.data)
    } catch (e) {
      return
    }
    if (data.type === 'meta') {
      currentSessionId.value = data.sessionId
      messages.value.push({ role: 'ASSISTANT', content: '', intent: data.intent || '' })
      aiIndex = messages.value.length - 1
      scrollBottom()
    } else if (data.type === 'chunk') {
      if (aiIndex >= 0) {
        messages.value[aiIndex].content += data.content || ''
        scrollBottom()
      }
    } else if (data.type === 'done') {
      settled = true
      if (aiIndex >= 0) {
        messages.value[aiIndex].content = data.content || messages.value[aiIndex].content
        messages.value[aiIndex].intent = data.intent || messages.value[aiIndex].intent
      }
      loading.value = false
      loadSessions()
      scrollBottom()
      try { ws.close() } catch (e) { /* ignore */ }
    } else if (data.type === 'error') {
      settled = true
      const msg = '抱歉：' + (data.message || '服务异常')
      if (aiIndex >= 0) {
        if (!messages.value[aiIndex].content) messages.value[aiIndex].content = msg
      } else {
        messages.value.push({ role: 'ASSISTANT', content: msg, intent: '' })
      }
      loading.value = false
      scrollBottom()
      try { ws.close() } catch (e) { /* ignore */ }
    }
  }
  ws.onerror = handleFailure
  ws.onclose = handleFailure
}

async function fallbackChat(text) {
  try {
    const res = await aiChat({ sessionId: currentSessionId.value, message: text })
    currentSessionId.value = res.data.sessionId
    messages.value.push({ role: 'ASSISTANT', content: res.data.reply, intent: res.data.intent })
    loadSessions()
    scrollBottom()
  } catch (e) {
    messages.value.push({ role: 'ASSISTANT', content: '抱歉，智能客服暂时不可用，请稍后重试。', intent: '' })
    scrollBottom()
  } finally {
    loading.value = false
  }
}

function sendQuick(q) {
  if (loading.value) return
  input.value = q
  send()
}

function scrollBottom() {
  nextTick(() => {
    if (msgBox.value) msgBox.value.scrollTop = msgBox.value.scrollHeight
  })
}

onMounted(loadSessions)
onBeforeUnmount(closeSocket)
</script>

<style scoped>
.chat-container {
  display: flex;
  height: calc(100vh - 120px);
  background: #fff;
  border-radius: 10px;
  overflow: hidden;
  box-shadow: 0 2px 12px rgba(0,0,0,0.06);
}
.chat-sidebar {
  width: 240px;
  border-right: 1px solid #eee;
  display: flex;
  flex-direction: column;
}
.sidebar-head {
  display: flex; justify-content: space-between; align-items: center;
  padding: 14px; border-bottom: 1px solid #eee; font-weight: 600;
}
.session-list { flex: 1; overflow-y: auto; }
.session-item {
  padding: 12px 14px; cursor: pointer; color: #606266;
  border-bottom: 1px solid #f5f5f5; font-size: 13px;
  white-space: nowrap; overflow: hidden; text-overflow: ellipsis;
}
.session-item:hover { background: #f5f7fa; }
.session-item.active { background: #ecf5ff; color: #1f6feb; }
.chat-main { flex: 1; display: flex; flex-direction: column; }
.chat-head {
  display: flex; align-items: center; gap: 8px;
  padding: 14px; border-bottom: 1px solid #eee; font-weight: 600;
}
.chat-messages { flex: 1; overflow-y: auto; padding: 16px; background: #f5f7fa; }
.msg { display: flex; margin-bottom: 14px; }
.msg-user { justify-content: flex-end; }
.msg-bot { justify-content: flex-start; }
.bubble { max-width: 70%; }
.msg-user .bubble {
  background: #1f6feb; color: #fff; padding: 10px 14px; border-radius: 12px 12px 2px 12px;
}
.msg-bot .bubble {
  background: #fff; color: #303133; padding: 10px 14px; border-radius: 12px 12px 12px 2px;
  box-shadow: 0 1px 4px rgba(0,0,0,0.08);
}
.msg-text { white-space: pre-wrap; line-height: 1.6; font-size: 14px; }
.intent-tag {
  display: inline-block; font-size: 11px; color: #1f6feb;
  background: #ecf5ff; border-radius: 4px; padding: 2px 6px; margin-bottom: 6px;
}
.welcome { text-align: center; color: #909399; padding: 60px 0; }
.welcome p { margin: 8px 0; }
.quick-questions { margin-top: 20px; display: flex; gap: 8px; justify-content: center; flex-wrap: wrap; }
.chat-input {
  display: flex; gap: 10px; align-items: flex-end;
  padding: 14px; border-top: 1px solid #eee; background: #fff;
}
.chat-input .el-button { height: 56px; width: 90px; }
</style>
