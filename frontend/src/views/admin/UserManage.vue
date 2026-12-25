<template>
  <div class="page-container">
    <div class="page-title">用户管理</div>
    <div class="toolbar">
      <el-input v-model="query.keyword" placeholder="搜索用户名/昵称/手机号" clearable style="width: 240px" @keyup.enter="load" />
      <el-select v-model="query.role" placeholder="角色" clearable style="width: 140px" @change="load">
        <el-option label="管理员" value="ADMIN" />
        <el-option label="客服" value="SERVICE" />
        <el-option label="用户" value="USER" />
      </el-select>
      <el-button type="primary" :icon="Search" @click="load">查询</el-button>
      <el-button type="success" :icon="Plus" @click="openDialog()">新增用户</el-button>
    </div>

    <el-table :data="records" border stripe>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="username" label="用户名" min-width="120" />
      <el-table-column prop="nickname" label="昵称" min-width="120" />
      <el-table-column prop="phone" label="手机号" width="130" />
      <el-table-column label="角色" width="100">
        <template #default="{ row }">
          <el-tag :type="roleType(row.role)">{{ roleText(row.role) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '正常' : '禁用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="160">
        <template #default="{ row }">
          <el-button size="small" type="primary" @click="openDialog(row)">编辑</el-button>
          <el-button size="small" type="danger" plain @click="del(row)">删除</el-button>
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

    <el-dialog v-model="dialog" :title="form.id ? '编辑用户' : '新增用户'" width="460px">
      <el-form label-width="80px">
        <el-form-item label="用户名">
          <el-input v-model="form.username" :disabled="!!form.id" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" show-password :placeholder="form.id ? '留空则不修改' : '请输入密码'" />
        </el-form-item>
        <el-form-item label="昵称">
          <el-input v-model="form.nickname" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="form.phone" />
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="form.role" style="width: 100%">
            <el-option label="管理员" value="ADMIN" />
            <el-option label="客服" value="SERVICE" />
            <el-option label="用户" value="USER" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="正常" inactive-text="禁用" />
        </el-form-item>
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
import { Search, Plus } from '@element-plus/icons-vue'
import { userPage, userSave, userUpdate, userDelete } from '../../api'

const records = ref([])
const total = ref(0)
const query = ref({ current: 1, size: 10, keyword: '', role: '' })
const dialog = ref(false)
const form = ref({})

function roleText(r) { return { ADMIN: '管理员', SERVICE: '客服', USER: '用户' }[r] || r }
function roleType(r) { return { ADMIN: 'danger', SERVICE: 'warning', USER: 'info' }[r] || 'info' }

async function load() {
  const res = await userPage({
    current: query.value.current,
    size: query.value.size,
    keyword: query.value.keyword || undefined,
    role: query.value.role || undefined
  })
  records.value = res.data.records
  total.value = res.data.total
}

function openDialog(row) {
  form.value = row ? { ...row, password: '' } : { role: 'USER', status: 1 }
  dialog.value = true
}

async function save() {
  if (form.value.id) {
    await userUpdate(form.value)
  } else {
    await userSave(form.value)
  }
  ElMessage.success('保存成功')
  dialog.value = false
  load()
}

async function del(row) {
  await ElMessageBox.confirm(`确认删除用户 ${row.username} 吗？`, '提示', { type: 'warning' })
  await userDelete(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>
