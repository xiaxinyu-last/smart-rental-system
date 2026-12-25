<template>
  <div class="page-container">
    <div class="page-title">数据库备份</div>
    <div class="toolbar">
      <el-button type="primary" :icon="Download" :loading="backing" @click="doBackup">立即备份</el-button>
      <el-button :icon="Refresh" @click="load">刷新列表</el-button>
      <el-tag type="warning">备份文件为 MySQL .sql 格式（mysqldump 导出），存放于服务器 backup 目录</el-tag>
    </div>

    <el-alert v-if="lastBackup" type="success" :closable="false" style="margin-bottom: 16px">
      备份成功！文件：{{ lastBackup.fileName }}（{{ (lastBackup.sizeBytes / 1024).toFixed(1) }} KB）
    </el-alert>

    <el-table :data="records" border stripe>
      <el-table-column prop="fileName" label="备份文件" min-width="260" />
      <el-table-column label="大小" width="140">
        <template #default="{ row }">{{ (row.sizeBytes / 1024).toFixed(1) }} KB</template>
      </el-table-column>
      <el-table-column prop="modified" label="修改时间" min-width="200" />
    </el-table>
    <el-empty v-if="records.length === 0" description="暂无备份文件" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Download, Refresh } from '@element-plus/icons-vue'
import { backupDo, backupList } from '../../api'

const records = ref([])
const backing = ref(false)
const lastBackup = ref(null)

async function load() {
  records.value = (await backupList()).data
}

async function doBackup() {
  backing.value = true
  try {
    const res = await backupDo()
    lastBackup.value = res.data
    ElMessage.success('备份成功')
    load()
  } finally {
    backing.value = false
  }
}

onMounted(load)
</script>
