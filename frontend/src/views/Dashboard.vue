<template>
  <div class="page-container">
    <div class="welcome">
      <h2>👋 欢迎，{{ userStore.nickname }}</h2>
      <p>智慧租车系统 —— 基于 SpringBoot + Vue + AI 的智能租车管理平台</p>
    </div>

    <el-alert :title="roleTip" type="success" :closable="false" show-icon style="margin-bottom: 16px" />

    <el-row :gutter="16" class="cards">
      <el-col v-for="c in cards" :key="c.label" :span="4">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-icon" :style="{ background: c.color }">
            <el-icon :size="22"><component :is="c.icon" /></el-icon>
          </div>
          <div>
            <div class="stat-num">{{ c.value }}</div>
            <div class="stat-label">{{ c.label }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>订单状态分布</template>
          <div ref="orderChart" style="height: 320px"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>车辆状态分布</template>
          <div ref="carChart" style="height: 320px"></div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import * as echarts from 'echarts'
import { statsOverview } from '../api'
import { useUserStore } from '../store/user'

const userStore = useUserStore()
const orderChart = ref()
const carChart = ref()
const cards = ref([])

onMounted(async () => {
  const res = await statsOverview()
  const d = res.data
  cards.value = [
    { label: '车辆总数', value: d.carCount, icon: 'Van', color: '#1f6feb' },
    { label: '订单总数', value: d.orderCount, icon: 'Tickets', color: '#67c23a' },
    { label: '注册用户', value: d.userCount, icon: 'User', color: '#e6a23c' },
    { label: '评价数量', value: d.reviewCount, icon: 'Star', color: '#f56c6c' },
    { label: '门店数量', value: d.storeCount, icon: 'Shop', color: '#909399' },
    { label: '知识库条目', value: d.kbCount, icon: 'Collection', color: '#7b6cf6' }
  ]
  renderPie(orderChart.value, d.orderStatus, '订单状态')
  renderPie(carChart.value, d.carStatus, '车辆状态')
})

const roleTip = computed(() => {
  switch (userStore.role) {
    case 'ADMIN':
      return '管理员：负责系统级管理 —— 用户管理、车辆管理、订单管理、合同管理、知识库管理、数据备份。'
    case 'SERVICE':
      return '客服：负责订单确认与状态流转（确认 / 开始用车 / 完成 / 取消）、查看合同与知识库维护；车辆维护、订单删除、数据备份由管理员负责。'
    default:
      return '普通用户：浏览车辆、在线预订、查看我的订单、生成并查看我的合同、发表评价，以及使用智能客服。'
  }
})

function renderPie(el, data, name) {
  const chart = echarts.init(el)
  chart.setOption({
    tooltip: { trigger: 'item' },
    legend: { bottom: 0 },
    series: [{
      name,
      type: 'pie',
      radius: ['40%', '65%'],
      itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
      label: { formatter: '{b}: {c}' },
      data: Object.entries(data).map(([k, v]) => ({ name: k, value: v }))
    }]
  })
  window.addEventListener('resize', () => chart.resize())
}
</script>

<style scoped>
.welcome { margin-bottom: 20px; }
.welcome h2 { color: #303133; margin-bottom: 6px; }
.welcome p { color: #909399; font-size: 14px; }
.cards { margin-bottom: 16px; }
.stat-card { display: flex; }
.stat-card :deep(.el-card__body) { display: flex; align-items: center; gap: 14px; width: 100%; }
.stat-icon {
  width: 48px; height: 48px; border-radius: 10px;
  display: flex; align-items: center; justify-content: center; color: #fff;
}
.stat-num { font-size: 22px; font-weight: 700; color: #303133; }
.stat-label { font-size: 13px; color: #909399; }
</style>
