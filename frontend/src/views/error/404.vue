<!--
  【文件职责】
  404 页面不存在：访问了一个路由表里没有的地址时显示。

  【在架构中的位置】
  路由表里 path = '/404' 的那条路由用的就是它；
  另外还有一条兜底路由 '/:pathMatch(.*)*' 会把所有未知地址重定向到这里。

  【初学者先看这里】
  404 和 403 的区别：
    - 403：页面存在，但你没权限看；
    - 404：页面根本不存在（网址写错了，或者菜单配的路由地址不对）。
-->
<template>
  <div class="error-page">
    <el-result icon="info" title="404" sub-title="抱歉，你访问的页面不存在">
      <template #extra>
        <el-button type="primary" @click="goHome">返回首页</el-button>
      </template>
    </el-result>

    <p class="error-tip">
      请检查地址栏里的网址是否正确；如果是从菜单点进来的，可能是菜单配置的路由地址有误。
    </p>
  </div>
</template>

<script setup lang="ts">
/** 回首页 */
import { useRouter } from 'vue-router'

const router = useRouter()

function goHome(): void {
  router.push('/')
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
