<template>
  <div class="page-container">
    <div class="page-title">车辆管理</div>
    <div class="toolbar">
      <el-input v-model="query.keyword" placeholder="搜索车辆" clearable style="width: 200px" @keyup.enter="load" />
      <el-button type="primary" :icon="Search" @click="load">查询</el-button>
      <el-button type="success" :icon="Plus" @click="openDialog()">新增车辆</el-button>
    </div>

    <el-table :data="records" border stripe>
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column label="图片" width="90">
        <template #default="{ row }">
          <el-image :src="row.image" fit="cover" style="width: 68px; height: 46px; border-radius: 4px">
            <template #error><div class="img-empty">无图</div></template>
          </el-image>
        </template>
      </el-table-column>
      <el-table-column prop="name" label="车辆名称" min-width="130" />
      <el-table-column prop="brand" label="品牌" width="100" />
      <el-table-column prop="plateNo" label="车牌号" width="110" />
      <el-table-column prop="categoryName" label="分类" width="110" />
      <el-table-column prop="seats" label="座位" width="70" />
      <el-table-column label="日租金" width="90">
        <template #default="{ row }">¥{{ row.dailyPrice }}</template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === '可租' ? 'success' : 'info'">{{ row.status }}</el-tag>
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

    <el-dialog v-model="dialog" :title="form.id ? '编辑车辆' : '新增车辆'" width="560px">
      <el-form label-width="90px">
        <el-form-item label="车辆名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="品牌"><el-input v-model="form.brand" /></el-form-item>
        <el-form-item label="车牌号"><el-input v-model="form.plateNo" /></el-form-item>
        <el-form-item label="分类">
          <el-select v-model="form.categoryId" style="width: 100%">
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="门店">
          <el-select v-model="form.storeId" clearable style="width: 100%">
            <el-option v-for="s in stores" :key="s.id" :label="s.name" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="座位数"><el-input-number v-model="form.seats" :min="2" :max="20" /></el-form-item>
        <el-form-item label="变速箱"><el-input v-model="form.gearbox" placeholder="如 自动" /></el-form-item>
        <el-form-item label="燃料类型"><el-input v-model="form.fuelType" placeholder="如 汽油/新能源" /></el-form-item>
        <el-form-item label="颜色"><el-input v-model="form.color" /></el-form-item>
        <el-form-item label="日租金"><el-input-number v-model="form.dailyPrice" :min="0" :precision="2" :step="10" /></el-form-item>
        <el-form-item label="押金"><el-input-number v-model="form.deposit" :min="0" :precision="2" :step="100" /></el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" style="width: 100%">
            <el-option label="可租" value="可租" />
            <el-option label="维修中" value="维修中" />
            <el-option label="已下架" value="已下架" />
          </el-select>
        </el-form-item>
        <el-form-item label="图片地址"><el-input v-model="form.image" placeholder="如 /cars/car_1.jpg 或图片URL" /></el-form-item>
        <el-form-item label="描述"><el-input v-model="form.description" type="textarea" :rows="2" /></el-form-item>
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
import { carPage, carSave, carUpdate, carDelete, categoryList, storeList } from '../../api'

const records = ref([])
const total = ref(0)
const categories = ref([])
const stores = ref([])
const query = ref({ current: 1, size: 10, keyword: '' })
const dialog = ref(false)
const form = ref({})

async function load() {
  const res = await carPage({ current: query.value.current, size: query.value.size, keyword: query.value.keyword || undefined })
  records.value = res.data.records
  total.value = res.data.total
}

function openDialog(row) {
  form.value = row ? { ...row } : { status: '可租', seats: 5, gearbox: '自动', fuelType: '燃油', color: '白色' }
  dialog.value = true
}

async function save() {
  if (form.value.id) {
    await carUpdate(form.value)
  } else {
    await carSave(form.value)
  }
  ElMessage.success('保存成功')
  dialog.value = false
  load()
}

async function del(row) {
  await ElMessageBox.confirm(`确认删除车辆 ${row.name} 吗？`, '提示', { type: 'warning' })
  await carDelete(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  load()
  categories.value = (await categoryList()).data
  stores.value = (await storeList()).data
})
</script>

<style scoped>
.img-empty {
  width: 68px; height: 46px; display: flex; align-items: center; justify-content: center;
  background: #f5f7fa; color: #c0c4cc; font-size: 12px;
}
</style>
