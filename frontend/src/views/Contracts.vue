<template>
  <div class="page-container">
    <div class="page-title">{{ isUser ? '我的合同' : '合同管理' }}</div>

    <el-alert
      v-if="isUser"
      title="这里只显示您本人订单生成的租赁合同，点击“查看合同”可阅读完整条款。"
      type="info"
      :closable="false"
      show-icon
      style="margin-bottom: 14px"
    />
    <el-alert
      v-else
      title="您可以查看全部合同；如合同为旧版模板，可按最新规范模板重新生成正文（合同编号与签订时间保持不变）。"
      type="info"
      :closable="false"
      show-icon
      style="margin-bottom: 14px"
    />

    <el-table :data="records" border stripe>
      <el-table-column prop="contractNo" label="合同编号" min-width="180" />
      <el-table-column prop="orderNo" label="订单编号" min-width="180" />
      <el-table-column prop="nickname" label="承租方" width="110" />
      <el-table-column prop="carName" label="租赁车辆" min-width="130" />
      <el-table-column prop="status" label="状态" width="90">
        <template #default="{ row }">
          <el-tag type="success">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="signTime" label="签订时间" width="170" />
      <el-table-column label="操作" width="200">
        <template #default="{ row }">
          <el-button size="small" type="primary" @click="showContent(row)">查看合同</el-button>
          <el-button v-if="!isUser" size="small" type="warning" @click="regenerate(row)">重新生成</el-button>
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

    <el-dialog v-model="dialog" title="合同内容" width="760px">
      <pre class="contract-content">{{ current?.content }}</pre>
      <template #footer>
        <el-button type="primary" @click="dialog = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { contractPage, contractRegenerate } from '../api'
import { useUserStore } from '../store/user'

const userStore = useUserStore()
const isUser = computed(() => userStore.role === 'USER')

const records = ref([])
const total = ref(0)
const query = ref({ current: 1, size: 10 })
const dialog = ref(false)
const current = ref(null)

async function load() {
  const res = await contractPage({ current: query.value.current, size: query.value.size })
  records.value = res.data.records
  total.value = res.data.total
}

function showContent(row) {
  current.value = row
  dialog.value = true
}

async function regenerate(row) {
  await ElMessageBox.confirm('按最新模板重新生成该合同正文？合同编号与签订时间保持不变。', '重新生成合同', {
    type: 'warning'
  })
  const res = await contractRegenerate(row.id)
  ElMessage.success('合同正文已更新')
  current.value = res.data
  dialog.value = true
  load()
}

onMounted(load)
</script>

<style scoped>
.contract-content {
  white-space: pre-wrap;
  word-break: break-all;
  background: #f8f9fa;
  padding: 16px;
  border-radius: 8px;
  line-height: 1.7;
  font-size: 14px;
  color: #303133;
  font-family: 'Microsoft YaHei', monospace;
  max-height: 560px;
  overflow: auto;
}
</style>
