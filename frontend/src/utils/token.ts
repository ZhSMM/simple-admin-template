/**
 * 【文件职责】
 * 负责 Token 的"存取删"——把后端发给我的登录凭证存在浏览器本地。
 *
 * 【在架构中的位置】
 * 它是整个前端的"底层小工具"，被两个地方调用：
 *   1. api/request.ts —— 每次发请求前从这里取 Token，注入 Authorization 请求头；
 *   2. stores/user.ts —— 登录成功时写 Token，退出登录时删 Token。
 *
 * 【初学者先看这里】
 * - Token 是什么？后端登录成功后返回一串字符串（JWT），它相当于"临时工牌"。
 *   之后每次请求带上它，后端就知道"你是谁"。
 * - 为什么存 localStorage 而不是内存变量？
 *   因为内存变量在"刷新页面"后就没了，用户会被迫重新登录。
 *   localStorage 跟着浏览器走，刷新/关标签页再打开都还在。
 * - localStorage 的代价：它是明文存储（同域下的任何脚本都能读到），
 *   所以真实生产环境要配合 HttpOnly Cookie 等方案，本教学项目为了直观不做加密。
 */

/** localStorage 里的键名。统一放在最前面，改名字只需要改这一处。 */
const TOKEN_KEY = 'simple_admin_token'

/**
 * 读取 Token
 * @returns 登录凭证字符串；没有登录过返回空字符串 ''（不是 null，方便判断）
 */
export function getToken(): string {
  // ?? 是"空值合并运算符"：左边是 null / undefined 时才用右边的值。
  // 这里 localStorage.getItem 可能返回 null，所以用 ?? '' 兜底成空字符串。
  return localStorage.getItem(TOKEN_KEY) ?? ''
}

/**
 * 保存 Token
 * @param token 后端登录接口返回的 token
 */
export function setToken(token: string): void {
  localStorage.setItem(TOKEN_KEY, token)
}

/**
 * 删除 Token（退出登录、或收到 401 时使用）
 */
export function removeToken(): void {
  localStorage.removeItem(TOKEN_KEY)
}
