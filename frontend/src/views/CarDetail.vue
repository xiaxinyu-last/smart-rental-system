<template>
  <div class="page-container" v-if="car">
    <el-row :gutter="20">
      <el-col :span="14">
        <el-card shadow="never">
          <div class="detail-cover">
            <el-image v-if="car.image" :src="car.image" fit="cover" class="detail-img">
              <template #error>
                <div class="detail-fallback"><el-icon :size="100"><Van /></el-icon></div>
              </template>
            </el-image>
            <div v-else class="detail-fallback"><el-icon :size="100"><Van /></el-icon></div>
          </div>
          <h2 class="car-title">{{ car.name }}</h2>
          <div class="tags">
            <el-tag>{{ car.categoryName }}</el-tag>
            <el-tag type="info">{{ car.brand }}</el-tag>
            <el-tag type="info">{{ car.seats }}座 · {{ car.gearbox }} · {{ car.fuelType }}</el-tag>
            <el-tag :type="car.status === '可租' ? 'success' : 'info'">{{ car.status }}</el-tag>
          </div>
          <el-descriptions :column="2" border style="margin-top: 20px">
            <el-descriptions-item label="车牌号">{{ car.plateNo }}</el-descriptions-item>
            <el-descriptions-item label="颜色">{{ car.color }}</el-descriptions-item>
            <el-descriptions-item label="日租金">¥{{ car.dailyPrice }}</el-descriptions-item>
            <el-descriptions-item label="押金">¥{{ car.deposit }}</el-descriptions-item>
            <el-descriptions-item label="门店">{{ car.storeName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="评价">⭐ {{ avgRating }} 分</el-descriptions-item>
          </el-descriptions>
          <div class="desc">
            <h4>车辆介绍</h4>
            <p>{{ car.description || '暂无介绍' }}</p>
          </div>
        </el-card>
      </el-col>

      <el-col :span="10">
        <el-card shadow="never">
          <template #header>预订车辆</template>
          <el-form v-if="isUser" label-width="90px">
            <el-form-item label="取车日期">
              <el-date-picker v-model="order.startDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" :disabled-date="d => d < today" />
            </el-form-item>
            <el-form-item label="还车日期">
              <el-date-picker v-model="order.endDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" :disabled-date="d => d <= (order.startDate ? new Date(order.startDate) : today)" />
            </el-form-item>
            <el-form-item label="租期">
              <span class="days">{{ days }} 天</span>
            </el-form-item>
            <el-form-item label="租金预估">
              <span class="total">¥{{ total }}</span>
            </el-form-item>
            <el-button type="primary" size="large" style="width: 100%" :disabled="car.status !== '可租'" :loading="loading" @click="submitOrder">
              {{ car.status === '可租' ? '立即预订' : '当前不可租' }}
            </el-button>
          </el-form>
          <el-empty v-else :image-size="70" :description="`当前身份为${roleName}，仅普通租车用户可在线预订与评价`" />
        </el-card>

        <el-card shadow="never" style="margin-top: 16px">
          <template #header>
            <div style="display:flex;justify-content:space-between;align-items:center">
              <span>用户评价</span>
              <el-button v-if="isUser" size="small" type="primary" @click="showReviewDialog">写评价</el-button>
            </div>
          </template>
          <div v-if="reviews.length === 0">
            <el-empty description="暂无评价" :image-size="60" />
          </div>
          <div v-for="r in reviews" :key="r.id" class="review-item">
            <div class="review-head">
              <span class="nick">{{ r.nickname || '用户' }}</span>
              <el-rate :model-value="r.rating" disabled size="small" />
            </div>
            <div class="review-content">{{ r.content }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-dialog v-model="reviewDialog" title="发表评价" width="420px">
      <el-form label-width="60px">
        <el-form-item label="评分">
          <el-rate v-model="reviewForm.rating" />
        </el-form-item>
        <el-form-item label="内容">
          <el-input v-model="reviewForm.content" type="textarea" :rows="3" placeholder="分享您的用车体验" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewDialog = false">取消</el-button>
        <el-button type="primary" @click="submitReview">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { carGet, reviewPage, reviewAvg, reviewSave, orderCreate } from '../api'
import { useUserStore } from '../store/user'

const route = useRoute()
const userStore = useUserStore()
const car = ref(null)
const reviews = ref([])
const avgRating = ref(0)
const loading = ref(false)
const reviewDialog = ref(false)
const reviewForm = ref({ rating: 5, content: '' })
const today = new Date()
const order = ref({ startDate: '', endDate: '' })

const isUser = computed(() => userStore.role === 'USER')
const roleName = computed(() => {
  switch (userStore.role) {
    case 'ADMIN': return '管理员'
    case 'SERVICE': return '客服'
    default: return '用户'
  }
})

const days = computed(() => {
  if (!order.value.startDate || !order.value.endDate) return 0
  const diff = (new Date(order.value.endDate) - new Date(order.value.startDate)) / 86400000
  return diff > 0 ? diff : 0
})

const total = computed(() => {
  if (!car.value) return 0
  return (car.value.dailyPrice * days.value).toFixed(2)
})

async function load() {
  const id = route.params.id
  car.value = (await carGet(id)).data
  const r = await reviewPage({ current: 1, size: 20, carId: id })
  reviews.value = r.data.records
  const a = await reviewAvg(id)
  avgRating.value = a.data
}

async function submitOrder() {
  if (!isUser.value) {
    ElMessage.warning('仅普通租车用户可在线预订车辆')
    return
  }
  if (!order.value.startDate || !order.value.endDate) {
    ElMessage.warning('请选择取车和还车日期')
    return
  }
  if (days.value < 1) {
    ElMessage.warning('还车日期必须晚于取车日期')
    return
  }
  loading.value = true
  try {
    const res = await orderCreate({ carId: car.value.id, startDate: order.value.startDate, endDate: order.value.endDate })
    ElMessage.success('下单成功！订单号：' + res.data.orderNo)
  } finally {
    loading.value = false
  }
}

function showReviewDialog() {
  if (!userStore.isLogin) {
    ElMessage.warning('请先登录')
    return
  }
  if (!isUser.value) {
    ElMessage.warning('仅普通租车用户可发表评价')
    return
  }
  reviewDialog.value = true
}

async function submitReview() {
  if (!isUser.value) {
    ElMessage.warning('仅普通租车用户可发表评价')
    return
  }
  await reviewSave({ carId: car.value.id, rating: reviewForm.value.rating, content: reviewForm.value.content })
  ElMessage.success('评价成功')
  reviewDialog.value = false
  reviewForm.value = { rating: 5, content: '' }
  load()
}

onMounted(load)
</script>

<style scoped>
.detail-cover {
  height: 300px;
  background: linear-gradient(135deg, #e8f1ff, #d0e4ff);
  border-radius: 10px; overflow: hidden;
}
.detail-img { width: 100%; height: 100%; display: block; }
.detail-fallback {
  width: 100%; height: 100%;
  display: flex; align-items: center; justify-content: center;
  color: #1f6feb;
}
.car-title { margin: 16px 0 10px; color: #303133; }
.tags { display: flex; gap: 8px; flex-wrap: wrap; }
.desc { margin-top: 20px; }
.desc h4 { color: #303133; margin-bottom: 8px; }
.desc p { color: #606266; line-height: 1.7; }
.days { font-size: 18px; color: #303133; font-weight: 600; }
.total { font-size: 24px; color: #f56c6c; font-weight: 700; }
.review-item { padding: 12px 0; border-bottom: 1px solid #f0f0f0; }
.review-head { display: flex; justify-content: space-between; align-items: center; }
.nick { font-weight: 600; color: #303133; }
.review-content { color: #606266; font-size: 14px; margin-top: 6px; line-height: 1.6; }
</style>
