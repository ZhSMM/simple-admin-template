/**
 * 【文件职责】
 * 全局指令 v-perm：没有权限就把元素从页面上删掉。
 *
 * 【在架构中的位置】
 * 在 main.ts 里通过 app.directive('perm', permDirective) 全局注册，
 * 之后所有页面都能直接写 v-perm，不用再 import。
 *
 * 【用法】
 *   <el-button v-perm="'system:user:add'">新增</el-button>
 *   <el-button v-perm="['system:user:add', 'system:user:edit']">编辑</el-button>
 *
 * 单引号里的内容是"权限码"，数组表示"拥有其中任意一个就显示"。
 *
 * 【⚠️ 重要提醒：前端隐藏 ≠ 安全】
 * 这个指令只是"用户体验优化"：没权限的人看不到按钮，不会点到会报错的接口。
 * 但任何人都可以打开开发者工具，把按钮改回来、或者直接用 curl 调接口。
 * 真正的权限防线在后端：每个接口都有 @RequiresPermission("xxx") 注解，
 * 后端会检查当前用户的权限码，没有就直接拒绝。
 * 所以"前端隐藏 + 后端校验"两个都要做，缺一不可。
 */

import type { Directive } from 'vue'
import { useUserStore } from '@/stores/user'

export const permDirective: Directive<HTMLElement, string | string[]> = {
  /**
   * mounted：元素被挂载到页面之后触发（此时已经能拿到用户权限了）
   *
   * @param el       当前元素（就是带 v-perm 的那个标签）
   * @param binding  指令的绑定信息，binding.value 就是你写的权限码
   */
  mounted(el, binding) {
    const store = useUserStore()

    // 没有权限 → 把这个元素从页面上彻底删掉
    if (!store.hasPerm(binding.value)) {
      // parentNode 可能为 null（比如元素已经被删过了），所以用 ?. 保护一下
      el.parentNode?.removeChild(el)
    }
  }
}

export default permDirective
