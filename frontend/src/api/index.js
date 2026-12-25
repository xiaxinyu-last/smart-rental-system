import request from '../utils/request'

// 认证
export const login = (data) => request.post('/auth/login', data)
export const register = (data) => request.post('/auth/register', data)

// 车辆
export const carPage = (params) => request.get('/car/page', { params })
export const carList = (onlyAvailable = false) => request.get('/car/list', { params: { onlyAvailable } })
export const carGet = (id) => request.get(`/car/${id}`)
export const carSave = (data) => request.post('/car', data)
export const carUpdate = (data) => request.put('/car', data)
export const carDelete = (id) => request.delete(`/car/${id}`)

// 分类
export const categoryList = () => request.get('/category/list')
export const categorySave = (data) => request.post('/category', data)
export const categoryUpdate = (data) => request.put('/category', data)
export const categoryDelete = (id) => request.delete(`/category/${id}`)

// 门店
export const storeList = () => request.get('/store/list')
export const storeSave = (data) => request.post('/store', data)
export const storeUpdate = (data) => request.put('/store', data)
export const storeDelete = (id) => request.delete(`/store/${id}`)

// 订单
export const orderPage = (params) => request.get('/order/page', { params })
export const orderCreate = (data) => request.post('/order', data)
export const orderStatus = (id, status) => request.put(`/order/${id}/status/${status}`)
export const orderCancel = (id) => request.put(`/order/${id}/cancel`)
export const orderDelete = (id) => request.delete(`/order/${id}`)

// 合同
export const contractPage = (params) => request.get('/contract/page', { params })
export const contractGenerate = (orderId) => request.post(`/contract/generate/${orderId}`)
export const contractRegenerate = (id) => request.post(`/contract/${id}/regenerate`)
export const contractDelete = (id) => request.delete(`/contract/${id}`)

// 评价
export const reviewPage = (params) => request.get('/review/page', { params })
export const reviewAvg = (carId) => request.get(`/review/avg/${carId}`)
export const reviewSave = (data) => request.post('/review', data)
export const reviewDelete = (id) => request.delete(`/review/${id}`)

// 用户管理
export const userPage = (params) => request.get('/user/page', { params })
export const userSave = (data) => request.post('/user', data)
export const userUpdate = (data) => request.put('/user', data)
export const userDelete = (id) => request.delete(`/user/${id}`)

// 统计
export const statsOverview = () => request.get('/stats/overview')

// AI 客服
export const aiChat = (data) => request.post('/ai/chat', data)
export const aiSessions = () => request.get('/ai/sessions')
export const aiMessages = (sessionId) => request.get(`/ai/messages/${sessionId}`)
export const kbList = () => request.get('/ai/kb/list')
export const kbSave = (data) => request.post('/ai/kb', data)
export const kbUpdate = (data) => request.put('/ai/kb', data)
export const kbDelete = (id) => request.delete(`/ai/kb/${id}`)

// 备份
export const backupDo = () => request.post('/backup')
export const backupList = () => request.get('/backup/list')
