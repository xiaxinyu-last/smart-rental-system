<template>
  <div class="page-container">
    <div class="page-title">我的订单</div>
    <div class="toolbar">
      <el-input v-model="query.keyword" placeholder="搜索订单号" clearable style="width: 220px" @keyup.enter="load" />
      <el-select v-model="query.status" placeholder="订单状态" clearable style="width: 160px" @change="load">
        <el-option v-for="s in statuses" :key="s" :label="s" :value="s" />
      </el-select>
      <el-button type="primary" :icon="Search" @click="load">查询</el-button>
    </div>

    <el-alert
      title="订单经客服确认后即可生成电子合同；待确认或已取消的订单不能生成合同。"
      type="info"
      :closable="false"
      show-icon
      style="margin-bottom: 14px"
    />

    <el-table :data="records" border stripe>
      <el-table-column prop="orderNo" label="订单号" min-width="180" />
      <el-table-column prop="carName" label="车辆" min-width="120" />
      <el-table-column prop="startDate" label="取车日期" width="110" />
      <el-table-column prop="endDate" label="还车日期" width="110" />
      <el-table-column prop="days" label="天数" width="70" />
      <el-table-column label="金额" width="110">
        <template #default="{ row }">¥{{ row.totalAmount }}</template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" min-width="180">
        <template #default="{ row }">
          <el-button size="small" type="success" @click="genContract(row)" :disabled="!['已确认','进行中','已完成'].includes(row.status)">生成合同</el-button>
          <el-button size="small" type="danger" plain @click="cancelOrder(row)" :disabled="!['待确认','已确认'].includes(row.status)">取消</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-model:current-page="query.current"
      v-model:page-size="query.size"
      :total="total"
      layout="total, prev, pager, next"
      style="justify-content: flex-end; margin-top: 16px"
      @current-change="load"
    />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { orderPage, orderCancel, contractGenerate } from '../api'

const records = ref([])
const total = ref(0)
const statuses = ['待确认', '已确认', '进行中', '已完成', '已取消']
const query = ref({ current: 1, size: 10, keyword: '', status: '' })

async function load() {
  const res = await orderPage({
    current: query.value.current,
    size: query.value.size,
    keyword: query.value.keyword || undefined,
    status: query.value.status || undefined
  })
  records.value = res.data.records
  total.value = res.data.total
}

function statusType(s) {
  return { 待确认: 'warning', 已确认: 'primary', 进行中: 'primary', 已完成: 'success', 已取消: 'info' }[s] || 'info'
}

async function cancelOrder(row) {
  await ElMessageBox.confirm(`确认取消订单 ${row.orderNo} 吗？`, '提示', { type: 'warning' })
  await orderCancel(row.id)
  ElMessage.success('已取消')
  load()
}

async function genContract(row) {
  const res = await contractGenerate(row.id)
  ElMessage.success('合同已生成：' + res.data.contractNo)
}

onMounted(load)
</script>
