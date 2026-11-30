/**
 * 【文件职责】
 * 所有后端接口的"总入口"：统一配置 axios 实例、统一拼接 Token、统一拆包响应体。
 *
 * 【在架构中的位置】
 * 它是前端和后端之间的"翻译官"，所有 api/xxx.ts 里的接口函数都调用这里的 http 对象。
 * 页面（views/）永远不直接调用 axios —— 页面只知道"我要调用 getUserList()"，
 * 至于 Token 怎么带、响应怎么拆、401 怎么处理，全都在这一层解决。
 *
 * 【初学者先看这里】
 * 后端所有接口都返回同一种结构（见 docs/API接口文档.md）：
 *   { "code": 200, "msg": "success", "data": { ... } }
 *
 * 如果不用拦截器，每个页面都要写：
 *   const res = await axios.get('/api/system/users')
 *   if (res.data.code === 200) { list.value = res.data.data.records }
 *   // 每个接口都要手动加请求头 Authorization: token
 * 十几个接口写十几遍，漏一次就是一个 bug。
 *
 * 用了拦截器以后，页面里只写：
 *   const page = await getUserList({ pageNum: 1, pageSize: 10 })
 *   // page 就是后端 data 里的分页对象，直接用
 */

import axios, { type AxiosError, type AxiosRequestConfig, type AxiosResponse } from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'
import { getToken, removeToken } from '@/utils/token'
import type { ApiResult } from './types'

/**
 * axios 实例
 *
 * - baseURL：所有请求地址的公共前缀。/api/xxx 会变成 /api/xxx（开发时由 vite 代理转发到后端 8080）
 * - timeout：超时时间（毫秒）。超过就报错，避免页面一直转圈。
 */
const service = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 10000
})

/**
 * ============================ 请求拦截器 ============================
 * 作用：请求发出去之前，统一把 Token 塞进请求头。
 *
 * 为什么用拦截器而不是每个接口手动加？
 * 1. 少写代码：接口函数里不用重复写 config.headers.Authorization；
 * 2. 不漏写：新增接口时忘记加 Token 的概率几乎降为 0；
 * 3. 换存储方式（比如以后改成从 Cookie 读）只改这一处。
 */
service.interceptors.request.use(
  (config) => {
    const token = getToken()

    // 没有 token 就不加这个头。
    // 为什么不是"加一个空字符串"？因为后端解析到空的 Authorization 会直接判定为非法请求，
    // 报出来的错更莫名其妙；干脆不带，让后端走"未登录"的正常分支。
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }

    return config
  },
  (error) => {
    // 请求还没发出去就失败了（比如参数不合法），直接交给调用方 catch
    return Promise.reject(error)
  }
)

/**
 * ============================ 响应拦截器 ============================
 * 作用：把后端统一的 {code, msg, data} 拆开，按业务码分别处理。
 */
service.interceptors.response.use(
  (response: AxiosResponse<ApiResult<unknown>>) => {
    // response 是 axios 的"完整响应对象"，response.data 才是后端返回的 JSON
    const body = response.data

    // ① 业务成功：直接把 data 剥出来返回。
    //    这样页面里拿到的就是业务数据本身，不用再写一层 .data。
    if (body.code === 200) {
      // axios 的类型定义要求拦截器返回 AxiosResponse，
      // 但我们实际返回的是业务数据，所以这里用 as unknown as AxiosResponse
      // 告诉 TypeScript"运行时已经换掉了，你不用再检查类型"。
      return body.data as unknown as AxiosResponse
    }

    // ② 401：未登录 / Token 过期或非法。
    //    处理动作：清掉本地 Token + 提示用户 + 跳回登录页。
    if (body.code === 401) {
      // 先记下"请求发出去的时候，本地还有没有 Token"：
      //   如果没有，说明这是用户主动点"退出登录"触发的 401，
      //   就不要再弹"登录状态已失效"，免得用户看到两条互相矛盾的提示。
      const hadToken = getToken() !== ''
      removeToken()
      if (hadToken) {
        ElMessage.warning('登录状态已失效，请重新登录')
      }
      // push 返回一个 Promise，如果跳转失败会变成"未捕获的 Promise 拒绝"，
      // 所以补一个 .catch(() => {}) 把它吞掉，避免控制台报红。
      router.push('/login').catch(() => {})
      return Promise.reject(new Error(body.msg || '登录状态已失效'))
    }

    // ③ 其它业务错误码（400 参数错误 / 403 无权限 / 404 不存在 / 500 服务器异常）：
    //    统一弹后端给的 msg，并 reject，让调用方的 catch 能拿到错误继续往下走。
    ElMessage.error(body.msg || '操作失败')
    return Promise.reject(new Error(body.msg || '操作失败'))
  },
  (error: AxiosError) => {
    // 走到这里说明 HTTP 层面就失败了（网络断了 / 服务器 500 / 超时），根本没拿到 body。
    if (!error.response) {
      // 没有 response = 请求压根没到服务器：后端没启动、Docker 没起来、地址写错了……
      ElMessage.error('网络异常，请检查后端是否启动')
    } else if (error.response.status === 401) {
      // 后端也可能直接用 HTTP 401 返回（而不是 body.code=401），这里一并处理。
      removeToken()
      ElMessage.warning('登录状态已失效，请重新登录')
      router.push('/login').catch(() => {})
    } else {
      // 其它 HTTP 错误：尽量把后端返回的 msg 显示出来
      const body = error.response.data as ApiResult<unknown> | undefined
      ElMessage.error(body?.msg || `请求失败（HTTP ${error.response.status}）`)
    }
    return Promise.reject(error)
  }
)

/**
 * 我们对外暴露的"请求工具"类型。
 *
 * 为什么要自己定义一个接口？
 * 因为 axios 原生的返回类型是 AxiosResponse<any>，
 * 而我们的响应拦截器已经把 data 剥出来了 —— 类型必须跟着 reality 走，
 * 否则页面里写 page.records 就会报"类型上不存在 records"。
 */
export interface HttpClient {
  /** GET 请求，config 里可以用 params 传查询参数 */
  get<T>(url: string, config?: AxiosRequestConfig): Promise<T>
  /** POST 请求，data 是请求体（JSON） */
  post<T>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T>
  /** PUT 请求，data 是请求体（JSON） */
  put<T>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T>
  /** DELETE 请求，config 里可以用 params 传查询参数（例如批量删除的 ids） */
  delete<T>(url: string, config?: AxiosRequestConfig): Promise<T>
}

/**
 * 对外导出的请求对象。
 * service 上已经注册好了两个拦截器，这里只是把它的类型"翻译"成上面那种更顺手的写法。
 */
export const http = service as unknown as HttpClient

export default http
