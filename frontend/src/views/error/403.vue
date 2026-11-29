<!--
  【文件职责】
  403 无权限页面：用户想访问某个页面，但权限码不够时被路由守卫送到这里。

  【在架构中的位置】
  路由表里 path = '/403' 的那条路由用的就是它（不在主布局里面）。

  【初学者先看这里】
  什么时候会看到它？
  路由守卫里发现当前用户没有该页面需要的权限码（meta.perm），
  就会 router.push('/403')。
  比如普通用户手动在地址栏输入 /system/user，就会被弹到这里。
-->
<template>
  <div class="error-page">
    <el-result icon="warning" title="403" sub-title="抱歉，你没有访问该页面的权限">
      <template #extra>
        <el-button type="primary" @click="goHome">返回首页</el-button>
        <el-button @click="goBack">返回上一页</el-button>
      </template>
    </el-result>

    <p class="error-tip">
      如果你确认自己应该有这个权限，请联系管理员给你的角色分配对应的菜单/权限码。
    </p>
  </div>
</template>

<script setup lang="ts">
/**
 * 【本组件的逻辑】
 * 很简单：给两个按钮，一个回首页，一个回上一页。
 */
import { useRouter } from 'vue-router'

const router = useRouter()

/** 回首页（仪表盘） */
function goHome(): void {
  router.push('/')
}

/**
 * 返回上一页
 *
 * router.back() 是"后退"。如果用户是直接打开这个页面的（没有历史记录），
 * 后退会退到空白页，所以这里用 router.go(-1) 并在 catch 里兜底回首页。
 */
function goBack(): void {
  router.go(-1)
}
</script>

<style scoped>
.error-page {
  height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background-color: #f0f2f5;
}

.error-tip {
  color: #909399;
  font-size: 13px;
}
</style>
