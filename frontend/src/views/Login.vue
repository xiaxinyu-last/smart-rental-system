<template>
  <div class="login-page">
    <div class="login-box">
      <div class="login-left">
        <div class="brand">
          <el-icon :size="42"><Van /></el-icon>
          <h1>智慧租车系统</h1>
          <p>基于 SpringBoot + Vue + AI 的智能租车管理平台</p>
        </div>
        <ul class="features">
          <li>🚗 车辆在线浏览与预订</li>
          <li>🤖 AI 智能客服 · 意图识别 · 知识库问答</li>
          <li>📄 一键生成租车订单与电子合同</li>
          <li>💾 数据库一键备份与恢复</li>
        </ul>
      </div>
      <div class="login-right">
        <h2>欢迎登录</h2>
        <el-form ref="formRef" :model="form" :rules="rules" size="large">
          <el-form-item prop="username">
            <el-input v-model="form.username" placeholder="用户名" :prefix-icon="User" />
          </el-form-item>
          <el-form-item prop="password">
            <el-input v-model="form.password" type="password" placeholder="密码" show-password :prefix-icon="Lock" @keyup.enter="onLogin" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" style="width: 100%" :loading="loading" @click="onLogin">登 录</el-button>
          </el-form-item>
        </el-form>
        <div class="tip">
          还没有账号？<router-link to="/register" class="link">立即注册</router-link>
        </div>
        <el-divider />
        <div class="demo-accounts">
          <p style="color:#909399;font-size:12px;margin-bottom:8px">演示账号（密码均为 123456）：</p>
          <el-button size="small" @click="fill('admin')">管理员 admin</el-button>
          <el-button size="small" @click="fill('service')">客服 service</el-button>
          <el-button size="small" @click="fill('user')">用户 user</el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { login } from '../api'
import { useUserStore } from '../store/user'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref()
const loading = ref(false)
const form = ref({ username: '', password: '' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

function fill(name) {
  form.value.username = name
  form.value.password = '123456'
}

async function onLogin() {
  await formRef.value.validate()
  loading.value = true
  try {
    const res = await login(form.value)
    userStore.setLogin(res.data.token, res.data)
    ElMessage.success('登录成功')
    router.push('/dashboard')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #1f6feb 0%, #0a2540 100%);
}
.login-box {
  width: 820px;
  height: 500px;
  background: #fff;
  border-radius: 12px;
  display: flex;
  overflow: hidden;
  box-shadow: 0 20px 60px rgba(0,0,0,0.3);
}
.login-left {
  flex: 1;
  background: linear-gradient(160deg, #0a2540, #1f6feb);
  color: #fff;
  padding: 60px 40px;
}
.brand h1 { font-size: 28px; margin: 16px 0 8px; }
.brand p { color: #cfe3ff; font-size: 14px; }
.features { list-style: none; margin-top: 40px; }
.features li { padding: 10px 0; font-size: 15px; color: #e6f0ff; }
.login-right {
  flex: 1;
  padding: 60px 48px;
}
.login-right h2 { margin-bottom: 28px; color: #303133; }
.tip { text-align: center; color: #909399; font-size: 14px; margin-bottom: 8px; }
.link { color: #1f6feb; }
.demo-accounts { text-align: center; }
</style>
