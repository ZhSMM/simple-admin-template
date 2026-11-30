<!--
  【文件职责】
  主布局：左侧菜单 + 顶栏（面包屑、用户下拉）+ 右侧内容区。
  所有业务页面都在这个壳子里显示。

  【在架构中的位置】
  路由表里 path = '/' 的那条路由用的就是它；
  它内部的 <router-view /> 负责渲染子路由对应的页面。

  【初学者先看这里】
  - el-container / el-aside / el-header / el-main 是 Element Plus 的"布局组件"，
    它们会自动按"上下"或"左右"排列，不用自己写 flex。
  - el-menu 加了 router 属性以后，点击菜单项会自动跳转到 index 对应的地址，
    相当于帮我们省掉了手写 router.push 的活。
  - 菜单项要按权限过滤：没有 system:user:list 的用户根本看不到"用户管理"这一项。
-->
<template>
  <el-container class="layout">
    <!-- ============ 左侧：菜单 ============ -->
    <el-aside width="220px" class="layout-aside">
      <div class="layout-logo">
        <el-icon><Platform /></el-icon>
        <span>简单后台管理系统</span>
      </div>

      <!--
        el-menu 的 router 属性：点击菜单项 = 跳转。
        default-active：告诉菜单"当前选中哪一项"，我们跟着当前路由走。
      -->
      <el-menu
        :default-active="route.path"
        router
        background-color="#1f2d3d"
        text-color="#bfcbd9"
        active-text-color="#409eff"
      >
        <!-- 仪表盘：所有登录用户都能看，所以不需要权限判断 -->
        <el-menu-item index="/dashboard">
          <el-icon><Odometer /></el-icon>
          <span>仪表盘</span>
        </el-menu-item>

        <!--
          系统管理（目录）：
          下面三个子菜单里，只要有一个有权限，这个目录才有意义，
          否则会看到一个点进去空空如也的目录。
        -->
        <el-sub-menu v-if="canSeeSystem" index="/system">
          <template #title>
            <el-icon><Setting /></el-icon>
            <span>系统管理</span>
          </template>

          <el-menu-item v-if="userStore.hasPerm('system:user:list')" index="/system/user">
            <el-icon><User /></el-icon>
            <span>用户管理</span>
          </el-menu-item>

          <el-menu-item v-if="userStore.hasPerm('system:role:list')" index="/system/role">
            <el-icon><UserFilled /></el-icon>
            <span>角色管理</span>
          </el-menu-item>

          <el-menu-item v-if="userStore.hasPerm('system:menu:list')" index="/system/menu">
            <el-icon><Menu /></el-icon>
            <span>菜单管理</span>
          </el-menu-item>
        </el-sub-menu>

        <!-- 示例模块（对应后端 sys_menu 里的"示例模块"目录） -->
        <el-sub-menu v-if="canSeeDemo" index="/demo">
          <template #title>
            <el-icon><Grid /></el-icon>
            <span>示例模块</span>
          </template>

          <el-menu-item v-if="userStore.hasPerm('demo:product:list')" index="/demo/product">
            <el-icon><Goods /></el-icon>
            <span>商品管理</span>
          </el-menu-item>
        </el-sub-menu>
      </el-menu>
    </el-aside>

    <!-- ============ 右侧：顶栏 + 内容区 ============ -->
    <el-container class="layout-body">
      <el-header class="layout-header">
        <!-- 面包屑：根据当前路由自动生成 -->
        <el-breadcrumb separator="/">
          <el-breadcrumb-item v-for="(item, index) in breadcrumbs" :key="index">
            {{ item }}
          </el-breadcrumb-item>
        </el-breadcrumb>

        <!-- 用户下拉菜单 -->
        <el-dropdown @command="handleCommand">
          <span class="layout-user">
            <el-avatar :size="30" class="layout-avatar">{{ avatarText }}</el-avatar>
            <span class="layout-user-name">{{ userStore.nickname }}</span>
            <el-icon><ArrowDown /></el-icon>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item disabled>
                账号：{{ userStore.userInfo?.username ?? '-' }}
              </el-dropdown-item>
              <el-dropdown-item disabled>
                角色：{{ roleText }}
              </el-dropdown-item>
              <el-dropdown-item divided command="logout">
                <el-icon><SwitchButton /></el-icon>
                退出登录
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>

      <!-- 内容区：子路由的页面渲染在这里 -->
      <el-main class="layout-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
/**
 * 【本组件的逻辑】
 * 1. 根据当前路由算出面包屑；
 * 2. 根据当前用户的权限码决定侧边栏显示哪些菜单；
 * 3. 处理右上角"退出登录"。
 */
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

/** useRoute() 拿到"当前路由"，useRouter() 拿到"路由实例（用来跳转）" */
const route = useRoute()
const router = useRouter()

/** 用户状态仓库 */
const userStore = useUserStore()

/**
 * 面包屑列表
 *
 * route.matched 是一个数组，记录了"当前 URL 命中了哪几条路由"。
 * 比如地址是 /system/user，matched 里就是 [根布局, 用户管理] 两条。
 * 我们把带 title 的那条取出来，就是面包屑要显示的文字。
 */
const breadcrumbs = computed<string[]>(() =>
  route.matched
    .filter((item) => item.meta.title)
    .map((item) => item.meta.title as string)
)

/** 有没有一个"系统管理"下的权限？没有的话整个目录都不显示 */
const canSeeSystem = computed(() =>
  userStore.hasPerm(['system:user:list', 'system:role:list', 'system:menu:list'])
)

/** 有没有"示例模块"下的权限？ */
const canSeeDemo = computed(() => userStore.hasPerm('demo:product:list'))

/** 顶栏头像里显示的文字：取昵称的第一个字 */
const avatarText = computed(() => userStore.nickname.charAt(0))

/** 顶栏下拉里显示的角色：把角色编码数组拼成一行文字 */
const roleText = computed(() => userStore.roles.join('、') || '-')

/**
 * 处理下拉菜单的点击事件
 * @param command 被点击的菜单项的 command 值（我们在模板里写 command="logout"）
 */
async function handleCommand(command: string): Promise<void> {
  if (command !== 'logout') {
    return
  }

  // store.logout() 会先清空本地状态，再通知后端
  await userStore.logout()
  ElMessage.success('已退出登录')

  // 用 replace 而不是 push：把当前这个受保护页面从"历史记录"里替换掉，
  // 这样用户退出后再点浏览器后退键，不会又回到那个页面被守卫弹回登录页。
  try {
    await router.replace('/login')
  } catch {
    // 极端情况下（比如登录页组件加载失败）路由可能跳不过去，
    // 这里用浏览器原生跳转兜底，保证用户一定能回到登录页。
    window.location.href = '/login'
  }
}
</script>

<style scoped>
/* 整体铺满屏幕：父级高度 100%，这里再撑一下 */
.layout {
  height: 100%;
}

/* 左侧菜单 */
.layout-aside {
  background-color: #1f2d3d;
  overflow-x: hidden;
}

/* 顶部 logo 区域 */
.layout-logo {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #fff;
  font-size: 16px;
  font-weight: 600;
  background-color: #1f2d3d;
}

/* 右侧主体 */
.layout-body {
  /* 顶栏 + 内容区 上下排列时，宽度要撑满 */
  min-width: 0;
}

/* 顶栏 */
.layout-header {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  background-color: #fff;
  border-bottom: 1px solid #e6e6e6;
}

/* 用户下拉的可点击区域 */
.layout-user {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: #303133;
  outline: none;
}

.layout-avatar {
  background-color: #409eff;
}

.layout-user-name {
  font-size: 14px;
}

/* 内容区 */
.layout-main {
  background-color: #f0f2f5;
}
</style>
