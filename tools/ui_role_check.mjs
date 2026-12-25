// UI 角色与路由守卫验证（Edge headless + CDP）
import { spawn } from 'node:child_process'
import fs from 'node:fs'
import os from 'node:os'
import path from 'node:path'

const EDGE = 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe'
const PORT = 9333
const WEB = 'http://localhost:5173'
const API = 'http://localhost:8081'
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

const profile = fs.mkdtempSync(path.join(os.tmpdir(), 'edge_cdp_'))
const edge = spawn(EDGE, [
  '--headless=new', '--disable-gpu', '--no-first-run', '--no-default-browser-check',
  `--remote-debugging-port=${PORT}`, `--user-data-dir=${profile}`, 'about:blank'
], { stdio: 'ignore' })

let targets = null
for (let i = 0; i < 40; i++) {
  try {
    const r = await fetch(`http://127.0.0.1:${PORT}/json/list`)
    const list = await r.json()
    if (list.some((t) => t.type === 'page')) { targets = list; break }
  } catch (e) { /* retry */ }
  await sleep(500)
}
if (!targets) { console.log('FAIL: Edge CDP not reachable'); edge.kill(); process.exit(1) }

const page = targets.find((t) => t.type === 'page')
const ws = new WebSocket(page.webSocketDebuggerUrl)
await new Promise((res, rej) => {
  ws.addEventListener('open', res, { once: true })
  ws.addEventListener('error', rej, { once: true })
})

let seq = 0
const pending = new Map()
ws.addEventListener('message', (ev) => {
  const m = JSON.parse(ev.data)
  if (m.id && pending.has(m.id)) {
    const p = pending.get(m.id)
    pending.delete(m.id)
    if (m.error) p.reject(new Error(JSON.stringify(m.error)))
    else p.resolve(m)
  }
})
const send = (method, params = {}) => new Promise((resolve, reject) => {
  const id = ++seq
  pending.set(id, { resolve, reject })
  ws.send(JSON.stringify({ id, method, params }))
})
const evaluate = async (expression) => {
  const r = await send('Runtime.evaluate', { expression, returnByValue: true, awaitPromise: true })
  if (r.result?.exceptionDetails) throw new Error('evaluate error: ' + JSON.stringify(r.result.exceptionDetails))
  return r.result?.result?.value
}
const goto = async (url, wait = 2200) => { await send('Page.navigate', { url }); await sleep(wait) }

let pass = 0, fail = 0
const check = (name, cond, detail = '') => {
  if (cond) { pass++; console.log('PASS | ' + name) }
  else { fail++; console.log('FAIL | ' + name + ' | ' + detail) }
}

try {
  await send('Page.enable')
  await send('Runtime.enable')

  const roles = [
    { key: 'user', menus: ['首页', '车辆浏览', '我的订单', '我的合同', '智能客服'], forbidden: ['/admin/users', '/admin/cars', '/admin/orders', '/admin/kb', '/admin/backup'], contractTitle: '我的合同' },
    { key: 'service', menus: ['首页', '车辆浏览', '合同管理', '智能客服', '订单管理', '知识库管理'], forbidden: ['/admin/users', '/admin/cars', '/admin/backup'], contractTitle: '合同管理' },
    { key: 'admin', menus: ['首页', '车辆浏览', '合同管理', '智能客服', '用户管理', '车辆管理', '订单管理', '知识库管理', '数据备份'], forbidden: [], contractTitle: '合同管理' }
  ]

  for (const role of roles) {
    const login = await fetch(`${API}/api/auth/login`, {
      method: 'POST', headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ username: role.key, password: '123456' })
    }).then((r) => r.json())
    const u = login.data
    check(`[${role.key}] 登录接口返回 token`, login.code === 200 && u && u.token, JSON.stringify(login).slice(0, 200))

    await goto(`${WEB}/login`)
    await evaluate(`localStorage.setItem('token', ${JSON.stringify(u.token)}); localStorage.setItem('user', ${JSON.stringify(JSON.stringify(u))}); 'ok'`)
    await goto(`${WEB}/dashboard`, 2600)

    const state = await evaluate(`(() => ({ path: location.pathname, title: document.title, menus: [...document.querySelectorAll('.el-menu-item')].map(e => e.innerText.trim()), body: document.body.innerText.slice(0, 400) }))()`)
    const menusOk = JSON.stringify(state.menus) === JSON.stringify(role.menus)
    check(`[${role.key}] 侧边栏菜单按角色显示`, menusOk, 'actual=' + JSON.stringify(state.menus))
    check(`[${role.key}] 首页显示角色提示`, (state.body || '').includes(role.key === 'user' ? '普通用户：' : role.key === 'service' ? '客服：' : '管理员：'), state.body)

    // 合同页标题
    await goto(`${WEB}/contracts`, 2600)
    const ct = await evaluate(`(() => ({ path: location.pathname, body: document.body.innerText.slice(0, 500) }))()`)
    check(`[${role.key}] 合同页面标题为「${role.contractTitle}」`, ct.path === '/contracts' && ct.body.includes(role.contractTitle), JSON.stringify(ct).slice(0, 300))

    // 越权路由守卫
    for (const url of role.forbidden) {
      await goto(`${WEB}${url}`, 1800)
      const p = await evaluate('location.pathname')
      check(`[${role.key}] 访问 ${url} 被守卫重定向`, p === '/dashboard', 'actual=' + p)
    }

    // 重置
    await evaluate(`localStorage.clear(); 'ok'`)
  }

  console.log(`==== UI RESULT pass=${pass} fail=${fail}`)
} finally {
  try { ws.close() } catch (e) {}
  try { spawn('taskkill', ['/pid', String(edge.pid), '/T', '/F'], { stdio: 'ignore' }) } catch (e) {}
  await sleep(800)
  try { fs.rmSync(profile, { recursive: true, force: true }) } catch (e) {}
  process.exit(fail ? 1 : 0)
}
