/// <reference types="vite/client" />
/// <reference types="element-plus/global" />

/**
 * 【文件职责】
 * 给 TypeScript 补充"环境变量"的类型声明。
 *
 * 【在架构中的位置】
 * 它不参与运行时逻辑，只在"编译期"起作用（.d.ts = declaration，类型声明文件）。
 * Vite 只会把以 VITE_ 开头的变量暴露给前端代码（见 frontend/.env.development），
 * 但 TypeScript 并不知道这些变量存在，所以要在这里手写一份"字典"告诉它。
 *
 * 【初学者先看这里】
 * - 为什么是 interface 而不是 type？因为 interface 可以被"合并"（多次声明同一个接口，
 *   TypeScript 会把它们的成员合并起来）。Vite 自己的 client.d.ts 里也声明了
 *   ImportMetaEnv，我们在这里追加两个业务变量，两边不会打架。
 * - 为什么没有 declare module '*.vue'？
 *   因为本项目的类型检查命令是 vue-tsc --noEmit，vue-tsc 天生就能读懂 .vue 单文件组件，
 *   不需要那层"通配符兜底"。而且一旦写了通配符声明，TypeScript 会优先用兜底类型，
 *   反而**丧失了对模板里 props 的类型检查能力**（比如 <el-table :data="非数组"> 不再报错）。
 */

/** import.meta.env 里我们用到的变量。字段名必须和 .env 文件里的名字完全一致（大小写敏感）。 */
interface ImportMetaEnv {
  /** 接口基础路径，值为 /api；开发时由 vite 代理转发到 http://localhost:8080 */
  readonly VITE_API_BASE_URL: string
  /** 应用标题，显示在浏览器标签页上 */
  readonly VITE_APP_TITLE: string
}
