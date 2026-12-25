<template>
  <div class="page-container">
    <div class="page-title">订单管理</div>

    <el-alert
      :title="isAdmin ? '管理员：可查看全部订单、流转订单状态，并可删除订单；车辆、用户、知识库与数据备份也在您的管理范围内。' : '客服：负责订单确认、开始用车、完成与取消等状态流转，并维护知识库；订单删除仅管理员可操作。'"
      type="info"
      :closable="false"
      show-icon
      style="margin-bottom: 14px"
    />

    <div class="toolbar">
      <el-input v-model="query.keyword" placeholder="搜索订单号" clearable style="width: 220px" @keyup.enter="load" />
      <el-select v-model="query.status" placeholder="订单状态" clearable style="width: 150px" @change="load">
        <el-option v-for="s in statuses" :key="s" :label="s" :value="s" />
      </el-select>
      <el-button type="primary" :icon="Search" @click="load">查询</el-button>
    </div>

    <el-table :data="records" border stripe>
      <el-table-column prop="orderNo" label="订单号" min-width="180" />
      <el-table-column prop="nickname" label="用户" width="110" />
      <el-table-column prop="carName" label="车辆" min-width="120" />
      <el-table-column prop="startDate" label="取车" width="110" />
      <el-table-column prop="endDate" label="还车" width="110" />
      <el-table-column prop="days" label="天数" width="60" />
      <el-table-column label="金额" width="100">
        <template #default="{ row }">¥{{ row.totalAmount }}</template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" min-width="200">
        <template #default="{ row }">
          <el-button v-if="row.status === '待确认'" size="small" type="success" @click="changeStatus(row, '已确认')">确认</el-button>
          <el-button v-if="row.status === '已确认'" size="small" type="primary" @click="changeStatus(row, '进行中')">开始用车</el-button>
          <el-button v-if="row.status === '进行中'" size="small" type="success" @click="changeStatus(row, '已完成')">完成</el-button>
          <el-button v-if="['待确认','已确认'].includes(row.status)" size="small" type="danger" plain @click="changeStatus(row, '已取消')">取消</el-button>
          <el-button v-if="isAdmin" size="small" type="danger" plain @click="del(row)">删除</el-button>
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
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { orderPage, orderStatus, orderDelete } from '../../api'
import { useUserStore } from '../../store/user'

const userStore = useUserStore()
const isAdmin = computed(() => userStore.role === 'ADMIN')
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

async function changeStatus(row, status) {
  await orderStatus(row.id, status)
  ElMessage.success('已更新为：' + status)
  load()
}

async function del(row) {
  await ElMessageBox.confirm(`确认删除订单 ${row.orderNo} 吗？`, '提示', { type: 'warning' })
  await orderDelete(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>
