<!--
  【文件职责】
  登录页：输入用户名密码，调用后端登录接口，拿到 Token。

  【在架构中的位置】
  路由表里 path = '/login' 的那条路由用的就是它（不在主布局里面）。

  【初学者先看这里】
  - Token 存在哪？存在浏览器 localStorage 里（见 utils/token.ts）。
    存的是后端发的那一串 JWT 字符串，前端不解析它、只是每次请求时原样带给后端。
  - 为什么刷新页面后还要调一次 /api/auth/me？
    因为 localStorage 里只存了 Token，用户信息、角色、权限码都存在内存里（Pinia），
    刷新页面内存就被清空了。/api/auth/me 就是用来把"我是谁、我有什么权限"重新取回来的。
    具体调用位置在 stores/user.ts 的 fetchUserInfo()，由路由守卫自动触发。
  - 默认账号 admin / 123456 是为了方便初学者直接点登录，不用先去数据库造数据。
-->
<template>
  <div class="login-page">
    <el-card class="login-card" shadow="always">
      <template #header>
        <div class="login-header">
          <h2 class="login-title">简单后台管理系统</h2>
          <p class="login-subtitle">教学演示项目 · Vue3 + TypeScript + Element Plus</p>
        </div>
      </template>

      <!--
        el-form 表单：
        - ref="formRef"  拿到表单组件实例（用它调用 validate() 做校验）
        - :model="form"   告诉表单，数据放在哪个对象里
        - :rules="rules"  校验规则
        - @keyup.enter   回车即提交
      -->
      <el-form ref="formRef" :model="form" :rules="rules" label-width="70px" @keyup.enter="handleSubmit">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="请输入用户名" clearable>
            <template #prefix>
              <el-icon><User /></el-icon>
            </template>
          </el-input>
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" placeholder="请输入密码" show-password clearable>
            <template #prefix>
              <el-icon><Lock /></el-icon>
            </template>
          </el-input>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" class="login-button" :loading="loading" @click="handleSubmit">
            {{ loading ? '登录中...' : '登 录' }}
          </el-button>
        </el-form-item>
      </el-form>

      <!-- 提示信息：把可用的账号直接写出来，方便初学者 -->
      <el-alert type="info" :closable="false" show-icon>
        <template #title>
          <div class="login-tips">
            <div>默认账号：admin / 123456（超级管理员）</div>
            <div>其它账号：editor / 123456、guest / 123456</div>
          </div>
        </template>
      </el-alert>
    </el-card>
  </div>
</template>

<script setup lang="ts">
/**
 * 【本组件的逻辑】
 * 1. 校验表单；
 * 2. 调 store.login()（store 内部会调后端接口并保存 Token 和权限）；
 * 3. 成功后跳到首页，失败时错误提示由响应拦截器统一弹出，这里不重复弹。
 */
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { useUserStore } from '@/stores/user'
import type { LoginForm } from '@/api/types'

/** 表单组件实例，类型用 Element Plus 提供的 FormInstance */
const formRef = ref<FormInstance>()

/** 表单数据。默认填好 admin/123456，方便直接点登录 */
const form = reactive<LoginForm>({
  username: 'admin',
  password: '123456'
})

/** 提交中的 loading 状态，防止用户狂点 */
const loading = ref(false)

const userStore = useUserStore()
const router = useRouter()
const route = useRoute()

/**
 * 表单校验规则
 *
 * 每条规则由三部分组成：
 *   required: true  是否必填
 *   message         校验不通过时显示的提示文字
 *   trigger         什么时候校验：'blur' 失焦时 / 'change' 输入时
 */
const rules = reactive<FormRules<LoginForm>>({
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    // 后端要求密码至少 6 位，前端提前校验，省得白跑一趟请求
    { min: 6, message: '密码长度不能少于 6 位', trigger: 'blur' }
  ]
})

/**
 * 提交登录
 *
 * 为什么用 await + try/catch，而不是 .then()？
 * 因为要按顺序做三件事：校验 → 登录 → 跳转，
 * await 写起来是从上到下的直线流程，对初学者最好读。
 */
async function handleSubmit(): Promise<void> {
  // 表单还没渲染出来时（比如极端情况下）直接返回
  if (!formRef.value) {
    return
  }

  // validate() 返回 Promise：校验通过 resolve(true)，不通过 reject。
  // 这里 catch 掉失败的情况，返回 false 表示"校验没过，别提交"。
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }

  loading.value = true
  try {
    // store.login() 内部：调接口 → 存 Token → 存用户信息/角色/权限码
    await userStore.login({ username: form.username, password: form.password })
    ElMessage.success('登录成功')

    // 如果是被守卫拦下来跳到登录页的，地址栏上会带 redirect 参数，
    // 登录成功后跳回原来想去的页面；没有就回首页。
    const redirect = route.query.redirect
    router.push(typeof redirect === 'string' ? redirect : '/')
  } catch {
    // 失败信息已经由 api/request.ts 的响应拦截器统一弹出了，这里不重复弹。
    // 用 catch {}（不写变量）是因为我们不需要知道具体错在哪。
  } finally {
    // 无论成功失败，都要恢复按钮状态，否则按钮会一直转圈
    loading.value = false
  }
}
</script>

<style scoped>
/* 整页居中：flex + 100% 高度 + place-items: center 是最常见的"水平垂直居中"写法 */
.login-page {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #1f2d3d 0%, #409eff 100%);
}

.login-card {
  width: 420px;
}

.login-header {
  text-align: center;
}

.login-title {
  margin: 0 0 6px;
  font-size: 20px;
}

.login-subtitle {
  margin: 0;
  font-size: 13px;
  color: #909399;
}

.login-button {
  width: 100%;
}

.login-tips {
  font-size: 12px;
  line-height: 1.8;
}
</style>
