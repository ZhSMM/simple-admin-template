<!--
  【文件职责】
  根组件。整个应用只有这一个"根"，真正的页面由它内部的 <router-view /> 渲染。

  【在架构中的位置】
  main.ts 里 createApp(App) 用的就是这个组件。
  它被 app.mount('#app') 挂到 index.html 的 <div id="app"> 上。

  【初学者先看这里】
  为什么根组件里只有一个 router-view？
  因为路由分两层：
    - 有子路由的（比如 '/' → layouts/BasicLayout.vue），
      根组件渲染的是"布局外壳"（侧边栏 + 顶栏）；
    - 没有子路由的（比如 '/login'），根组件直接渲染那个页面。
  换成更直白的话：<router-view /> 就是"当前网址对应的页面应该出现的位置"。
-->
<template>
  <router-view />
</template>

<script setup lang="ts">
/**
 * 根组件不需要写任何逻辑。
 * <script setup> 块保留在这里是为了让后续想加全局初始化逻辑时有地方写，
 * 现在它是空的，也完全可以整个删掉（Vue 单文件组件允许只有 template）。
 */
</script>

<style>
/* 根组件的样式作用于整个应用，这里保持为空，公共样式统一写在 styles/index.scss */
</style>
