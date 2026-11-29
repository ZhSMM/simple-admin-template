/**
 * 【文件职责】
 * 商品管理接口（对应后端 /api/demo/products）。
 *
 * 【在架构中的位置】
 * 被 views/demo/product/index.vue 调用。
 *
 * 【⭐ 这是整个项目的"功能模板"】
 * 新增一个业务模块（例如"订单管理"）时，前端需要改的地方一共 3 处：
 *   1. 复制本文件 → api/order.ts，把 product 换成 order，接口地址换成 /demo/orders；
 *   2. 复制 views/demo/product/index.vue → views/demo/order/index.vue；
 *   3. 在 router/index.ts 里加一条路由，并给它写上 meta.perm（例如 'demo:order:list'）。
 * 后端还要改 3 处（controller / service / mapper / entity 共 4 个文件）。
 * 具体步骤见 docs/04-功能模板.md。
 *
 * 【初学者先看这里】
 * 下面每个函数都是"一行请求 + 一句人话"，
 * 页面里调用它们时拿到的是已经被拆好包的业务数据，例如：
 *   const page = await fetchProductList({ pageNum: 1, pageSize: 10 })
 *   page.records  // 当前页的数组
 *   page.total    // 总条数
 */

import http from './request'
import type { PageResult, Product, ProductForm, ProductQuery } from './types'

/**
 * 分页查询商品
 * @param params 查询条件：页码、每页条数、名称（模糊）、分类（精确）、状态
 */
export function fetchProductList(params: ProductQuery) {
  return http.get<PageResult<Product>>('/demo/products', { params })
}

/**
 * 查询商品详情
 * @param id 商品 id
 */
export function fetchProductDetail(id: number) {
  return http.get<Product>(`/demo/products/${id}`)
}

/**
 * 新增商品
 * @param data 商品表单数据
 */
export function createProduct(data: ProductForm) {
  return http.post<Product>('/demo/products', data)
}

/**
 * 修改商品
 * @param id 商品 id
 * @param data 商品表单数据
 */
export function updateProduct(id: number, data: ProductForm) {
  return http.put<Product>(`/demo/products/${id}`, data)
}

/**
 * 删除商品（逻辑删除）
 * @param id 商品 id
 */
export function deleteProduct(id: number) {
  return http.delete<null>(`/demo/products/${id}`)
}

/**
 * 批量删除商品
 * @param ids 要删除的商品 id 数组
 */
export function batchDeleteProducts(ids: number[]) {
  // 后端约定 ids 用逗号分隔：?ids=1,2,3
  return http.delete<null>('/demo/products/batch', { params: { ids: ids.join(',') } })
}
