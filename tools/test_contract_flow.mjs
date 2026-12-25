// 端到端验证：新用户下单 → 客服确认 → 用户生成合同 → 管理员清理
const API = 'http://localhost:8081'
let pass = 0, fail = 0
const check = (name, cond, detail = '') => {
  if (cond) { pass++; console.log('PASS | ' + name) }
  else { fail++; console.log('FAIL | ' + name + ' | ' + detail) }
}
async function call(method, path, body, token) {
  const headers = {}
  if (token) headers.Authorization = 'Bearer ' + token
  if (body) headers['Content-Type'] = 'application/json'
  const r = await fetch(API + path, { method, headers, body: body ? JSON.stringify(body) : undefined })
  let json = null
  try { json = await r.json() } catch (e) {}
  return { http: r.status, json }
}

const stamp = Date.now().toString().slice(-5)
const uname = 'flowprobe' + stamp
const reg = await call('POST', '/api/auth/register', { username: uname, password: '123456', nickname: '流程验证用户', phone: '13900008888' })
check('注册流程验证用户', reg.json?.code === 200, JSON.stringify(reg.json))

const lu = await call('POST', '/api/auth/login', { username: uname, password: '123456' })
const ut = lu.json?.data?.token
check('新用户登录成功', !!ut)

const sv = await call('POST', '/api/auth/login', { username: 'service', password: '123456' })
const st = sv.json?.data?.token
check('客服登录成功', !!st)

const ad = await call('POST', '/api/auth/login', { username: 'admin', password: '123456' })
const at = ad.json?.data?.token
check('管理员登录成功', !!at)

// 找一个可租车辆
const cars = await call('GET', '/api/car/list?onlyAvailable=true')
const car = (cars.json?.data || []).find((c) => c.status === '可租')
check('存在可租车辆', !!car, JSON.stringify(cars.json).slice(0, 200))

const today = new Date()
const fmt = (d) => d.toISOString().slice(0, 10)
const start = new Date(today.getTime() + 2 * 86400000)
const end = new Date(today.getTime() + 5 * 86400000)
const oc = await call('POST', '/api/order', { carId: car.id, startDate: fmt(start), endDate: fmt(end) }, ut)
check('普通用户在线下单成功', oc.json?.code === 200, JSON.stringify(oc.json).slice(0, 300))
const oid = oc.json?.data?.id

const g0 = await call('POST', '/api/contract/generate/' + oid, null, ut)
check('待确认订单生成合同被拒(400)', g0.json?.code === 400 && /确认/.test(g0.json?.message || ''), JSON.stringify(g0.json))

const conf = await call('PUT', '/api/order/' + oid + '/status/' + encodeURIComponent('已确认'), null, st)
check('客服确认订单成功', conf.json?.code === 200, JSON.stringify(conf.json).slice(0, 200))

const g1 = await call('POST', '/api/contract/generate/' + oid, null, ut)
const content = g1.json?.data?.content || ''
check('用户确认后生成合同成功', g1.json?.code === 200 && g1.json?.data?.contractNo, JSON.stringify(g1.json).slice(0, 200))
check('合同乙方为新用户本人', content.includes('承租方（乙方）：流程验证用户') && !content.includes('系统管理员'), content.slice(0, 200))
check('合同含十项条款', content.includes('第一条 租赁车辆') && content.includes('第十条 其他约定'), '')
check('合同金额大写正确', /大写：/.test(content), '')
const cid = g1.json?.data?.id

const cp = await call('GET', '/api/contract/page?current=1&size=20', null, ut)
check('新用户仅看到自己的 1 份合同', cp.json?.code === 200 && cp.json?.data?.total === 1 && cp.json.data.records[0].nickname === '流程验证用户', JSON.stringify(cp.json).slice(0, 300))

// 清理测试数据（逻辑删除）
if (cid) {
  const dc = await call('DELETE', '/api/contract/' + cid, null, at)
  check('管理员清理测试合同', dc.json?.code === 200, JSON.stringify(dc.json).slice(0, 200))
}
if (oid) {
  const dor = await call('DELETE', '/api/order/' + oid, null, at)
  check('管理员清理测试订单', dor.json?.code === 200, JSON.stringify(dor.json).slice(0, 200))
}

console.log(`==== FLOW RESULT pass=${pass} fail=${fail}`)
process.exit(fail ? 1 : 0)
