<template>
  <div class="page-container">
    <div class="page-title">知识库管理（AI RAG 数据源）</div>
    <div class="toolbar">
      <el-button type="success" :icon="Plus" @click="openDialog()">新增条目</el-button>
      <el-tag type="info">知识库用于智能客服的检索增强生成（RAG）</el-tag>
    </div>

    <el-table :data="records" border stripe>
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="category" label="类别" width="110" />
      <el-table-column prop="question" label="问题" min-width="200" />
      <el-table-column prop="keywords" label="关键词" min-width="160" />
      <el-table-column prop="answer" label="答案" min-width="240" show-overflow-tooltip />
      <el-table-column label="操作" width="160">
        <template #default="{ row }">
          <el-button size="small" type="primary" @click="openDialog(row)">编辑</el-button>
          <el-button size="small" type="danger" plain @click="del(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialog" :title="form.id ? '编辑条目' : '新增条目'" width="600px">
      <el-form label-width="70px">
        <el-form-item label="类别">
          <el-select v-model="form.category" style="width: 100%">
            <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="问题"><el-input v-model="form.question" /></el-form-item>
        <el-form-item label="关键词"><el-input v-model="form.keywords" placeholder="用逗号分隔，如：押金,押金金额" /></el-form-item>
        <el-form-item label="答案"><el-input v-model="form.answer" type="textarea" :rows="5" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { kbList, kbSave, kbUpdate, kbDelete } from '../../api'

const records = ref([])
const dialog = ref(false)
const form = ref({})
const categories = ['车型推荐', '证件', '价格', '流程', '其他']

async function load() {
  records.value = (await kbList()).data
}

function openDialog(row) {
  form.value = row ? { ...row } : { category: '其他' }
  dialog.value = true
}

async function save() {
  if (form.value.id) {
    await kbUpdate(form.value)
  } else {
    await kbSave(form.value)
  }
  ElMessage.success('保存成功')
  dialog.value = false
  load()
}

async function del(row) {
  await ElMessageBox.confirm('确认删除该知识库条目吗？', '提示', { type: 'warning' })
  await kbDelete(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>
