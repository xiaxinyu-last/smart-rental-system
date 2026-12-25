<template>
  <div class="page-container">
    <div class="toolbar">
      <el-input v-model="query.keyword" placeholder="搜索车辆名称/品牌/车牌" clearable style="width: 240px" @keyup.enter="load" />
      <el-select v-model="query.categoryId" placeholder="车辆分类" clearable style="width: 160px" @change="load">
        <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <el-select v-model="query.status" placeholder="状态" clearable style="width: 140px" @change="load">
        <el-option label="可租" value="可租" />
        <el-option label="维修中" value="维修中" />
        <el-option label="已下架" value="已下架" />
      </el-select>
      <el-button type="primary" :icon="Search" @click="load">查询</el-button>
      <el-button :icon="Refresh" @click="reset">重置</el-button>
    </div>

    <div v-if="records.length === 0" class="empty">
      <el-empty description="暂无车辆" />
    </div>

    <el-row :gutter="16">
      <el-col v-for="car in records" :key="car.id" :span="6" style="margin-bottom: 16px">
        <el-card shadow="hover" class="car-card" @click="goDetail(car.id)">
          <div class="car-cover">
            <el-image v-if="car.image" :src="car.image" fit="cover" class="car-img" lazy>
              <template #error>
                <div class="car-cover-fallback"><el-icon :size="60"><Van /></el-icon></div>
              </template>
            </el-image>
            <div v-else class="car-cover-fallback"><el-icon :size="60"><Van /></el-icon></div>
          </div>
          <div class="car-name">{{ car.name }}</div>
          <div class="car-meta">
            <el-tag size="small">{{ car.categoryName }}</el-tag>
            <el-tag size="small" type="info">{{ car.seats }}座</el-tag>
            <el-tag size="small" :type="car.status === '可租' ? 'success' : 'info'">{{ car.status }}</el-tag>
          </div>
          <div class="car-price">
            <span class="price">¥{{ car.dailyPrice }}</span>
            <span class="unit">/天</span>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-pagination
      v-model:current-page="query.current"
      v-model:page-size="query.size"
      :total="total"
      :page-sizes="[8, 12, 16, 20]"
      layout="total, sizes, prev, pager, next"
      style="justify-content: flex-end"
      @current-change="load"
      @size-change="load"
    />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Search, Refresh } from '@element-plus/icons-vue'
import { carPage, categoryList } from '../api'

const router = useRouter()
const records = ref([])
const categories = ref([])
const total = ref(0)
const query = ref({ current: 1, size: 8, keyword: '', categoryId: null, status: '' })

async function load() {
  const res = await carPage({
    current: query.value.current,
    size: query.value.size,
    keyword: query.value.keyword || undefined,
    categoryId: query.value.categoryId || undefined,
    status: query.value.status || undefined
  })
  records.value = res.data.records
  total.value = res.data.total
}

function reset() {
  query.value = { current: 1, size: 8, keyword: '', categoryId: null, status: '' }
  load()
}

function goDetail(id) {
  router.push(`/car/${id}`)
}

onMounted(async () => {
  load()
  const c = await categoryList()
  categories.value = c.data
})
</script>

<style scoped>
.car-card { cursor: pointer; }
.car-cover {
  height: 140px;
  background: linear-gradient(135deg, #e8f1ff, #d0e4ff);
  border-radius: 8px;
  overflow: hidden;
}
.car-img { width: 100%; height: 100%; display: block; }
.car-cover-fallback {
  width: 100%; height: 100%;
  display: flex; align-items: center; justify-content: center;
  color: #1f6feb;
}
.car-name { font-size: 16px; font-weight: 600; margin: 12px 0 8px; color: #303133; }
.car-meta { display: flex; gap: 6px; }
.car-price { margin-top: 12px; }
.price { font-size: 20px; font-weight: 700; color: #f56c6c; }
.unit { font-size: 12px; color: #909399; }
.empty { padding: 40px 0; }
</style>
