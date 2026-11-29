<!--
  【文件职责】
  仪表盘：展示 4 个统计数字 + 当前登录用户的"我有什么权限"。

  【在架构中的位置】
  路由表里 path = '/dashboard' 的那条路由用的就是它。
  数据来自 api/dashboard.ts 的 fetchDashboardStats()。

  【初学者先看这里】
  这个页面有两个作用：
  1. 业务上：一眼看到系统里有多少用户、角色、菜单、商品；
  2. 教学上：把当前用户的角色和权限码全部列出来，
     让你直观看到"权限"到底是什么东西 —— 它就是后端发过来的一串字符串。
-->
<template>
  <div class="page-container">
    <!-- 欢迎语 -->
    <el-card shadow="never" class="welcome-card">
      <div class="welcome">
        <el-avatar :size="48" class="welcome-avatar">{{ avatarText }}</el-avatar>
        <div class="welcome-text">
          <div class="welcome-title">你好，{{ userStore.nickname }}！</div>
          <div class="welcome-sub">
            当前角色：{{ roleText }}
            <span class="welcome-sub-time">（{{ today }}）</span>
          </div>
        </div>
      </div>
    </el-card>

    <!-- 4 个统计卡片 -->
    <el-row :gutter="16" class="stat-row">
      <el-col v-for="item in statCards" :key="item.label" :xs="12" :sm="12" :md="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-card-inner">
            <el-icon class="stat-card-icon" :style="{ color: item.color }">
              <component :is="item.icon" />
            </el-icon>
            <div class="stat-card-body">
              <!-- el-statistic 是 Element Plus 自带的"统计数字"组件 -->
              <el-statistic :title="item.label" :value="item.value" />
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 我的权限 -->
    <el-card shadow="never" class="perm-card">
      <template #header>
        <div class="perm-card-header">
          <span>我的权限码</span>
          <el-tag type="info" size="small">共 {{ userStore.permissions.length }} 个</el-tag>
        </div>
      </template>

      <div v-if="userStore.permissions.length === 0" class="text-muted">
        当前账号没有任何权限码（超级管理员 admin 由后端直接放行，权限码可能为空）。
      </div>
      <div v-else class="perm-list">
        <el-tag v-for="perm in userStore.permissions" :key="perm" class="perm-tag" type="primary" effect="plain">
          {{ perm }}
        </el-tag>
      </div>

      <el-alert type="info" :closable="false" class="perm-tip">
        <template #title>
          权限码格式是「模块:对象:动作」，例如 system:user:list。
          菜单用 meta.perm 判断能不能进，按钮用 v-perm 指令判断要不要显示，
          <strong>而后端每个接口还有一道 @RequiresPermission 校验</strong>。
        </template>
      </el-alert>
    </el-card>
  </div>
</template>

<script setup lang="ts">
/**
 * 【本组件的逻辑】
 * 1. 页面加载时拉一次统计数据；
 * 2. 把统计数据整理成 4 张卡片的配置，模板里循环渲染。
 */
import { computed, onMounted, ref } from 'vue'
import { fetchDashboardStats } from '@/api/dashboard'
import { useUserStore } from '@/stores/user'
import type { DashboardStats } from '@/api/types'

const userStore = useUserStore()

/** 统计数据；初始值全 0，接口返回后再覆盖 */
const stats = ref<DashboardStats>({
  userCount: 0,
  roleCount: 0,
  menuCount: 0,
  productCount: 0
})

/** 今天的日期，只用来显示在欢迎语里 */
const today = new Date().toLocaleDateString('zh-CN')

/** 头像文字：昵称的第一个字 */
const avatarText = computed(() => userStore.nickname.charAt(0))

/** 角色文字：把角色编码拼起来 */
const roleText = computed(() => userStore.roles.join('、') || '未分配角色')

/**
 * 统计卡片的配置
 *
 * 为什么用"配置数组 + v-for"而不是写死 4 个卡片？
 * 因为 4 个卡片长得一模一样，只是标题、图标、数字、颜色不同，
 * 写成一个数组后模板里只要循环一次，以后想加第 5 个统计项也很方便。
 */
const statCards = computed(() => [
  { label: '用户总数', value: stats.value.userCount, icon: 'User', color: '#409eff' },
  { label: '角色总数', value: stats.value.roleCount, icon: 'UserFilled', color: '#67c23a' },
  { label: '菜单总数', value: stats.value.menuCount, icon: 'Menu', color: '#e6a23c' },
  { label: '商品总数', value: stats.value.productCount, icon: 'Goods', color: '#f56c6c' }
])

/**
 * 加载统计数据
 *
 * 放在 onMounted 里：onMounted 表示"组件第一次渲染完成之后"。
 * 接口请求是异步的，一定要在渲染完成后再发，否则可能报错。
 */
async function loadStats(): Promise<void> {
  try {
    // 接口失败时（比如后端没启动），request.ts 的响应拦截器已经弹过提示了，这里只需兜底
    stats.value = await fetchDashboardStats()
  } catch {
    // 保持默认值 0，页面不会崩
  }
}

onMounted(() => {
  loadStats()
})
</script>

<style scoped>
.welcome-card {
  margin-bottom: 16px;
}

.welcome {
  display: flex;
  align-items: center;
  gap: 16px;
}

.welcome-avatar {
  background-color: #409eff;
  font-size: 20px;
}

.welcome-title {
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 6px;
}

.welcome-sub {
  font-size: 13px;
  color: #909399;
}

.stat-row {
  margin-bottom: 16px;
}

.stat-card {
  margin-bottom: 16px;
}

.stat-card-inner {
  display: flex;
  align-items: center;
  gap: 16px;
}

.stat-card-icon {
  font-size: 36px;
}

.perm-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.perm-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.perm-tag {
  margin-right: 0;
}

.perm-tip {
  margin-top: 16px;
}
</style>
