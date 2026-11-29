<!--
  ================================================================================
  ⭐⭐⭐ 商品管理页面 —— 整个项目的「功能模板」 ⭐⭐⭐
  ================================================================================

  【文件职责】
  商品的完整增删改查页面：搜索、列表、分页、新增、编辑、单删、批删。

  【在架构中的位置】
  路由：/demo/product      权限码：demo:product:list / add / edit / remove
  接口：api/product.ts     数据表：biz_product

  【⭐ 这个页面是"功能模板"】
  新增一个业务模块（例如"订单管理"），照着下面这 6 处改一遍即可：

    前端（3 处）
    1) 新建 api/order.ts
       —— 复制 api/product.ts，把 product 换成 order、地址换成 /demo/orders，
          类型换成 Order / OrderQuery / OrderForm（放在 api/types.ts 里）。
    2) 新建 views/demo/order/index.vue
       —— 复制本文件，改字段名、改接口调用、改表单字段。
    3) 改 router/index.ts
       —— 在 children 里加一条路由：
          { path: 'demo/order', name: 'DemoOrder',
            component: () => import('@/views/demo/order/index.vue'),
            meta: { title: '订单管理', icon: 'List', perm: 'demo:order:list' } }

    后端（另 3 类文件，Java 侧）
    4) controller：写接口方法（@RequiresPermissions + 分页参数）
    5) service / serviceImpl：写业务逻辑
    6) mapper + entity：写数据库操作和数据实体
       （mapper 通常还要配一个 XML 或注解方法）

  【初学者先看这里】
  一个标准列表页 = ① 搜索区 + ② 工具条 + ③ 表格 + ④ 分页器 + ⑤ 新增/编辑弹窗。
  本文件把这 5 块都写全了，你只要照抄一份改字段名，就能做出自己的模块。
  ================================================================================
-->
<template>
  <div class="page-container">
    <!-- ==================== ① 搜索区 ==================== -->
    <el-card shadow="never" class="search-card">
      <el-form :model="query" inline class="search-form">
        <!-- 商品名称：后端是模糊匹配（LIKE %关键词%） -->
        <el-form-item label="商品名称">
          <el-input
            v-model="query.name"
            placeholder="请输入商品名称"
            clearable
            style="width: 180px"
            @keyup.enter="handleQuery"
          />
        </el-form-item>

        <!-- 分类：后端是精确匹配（= 分类） -->
        <el-form-item label="分类">
          <el-select v-model="query.category" placeholder="全部分类" clearable style="width: 140px">
            <el-option v-for="item in categoryOptions" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>

        <!-- 状态：1 上架 / 0 下架 -->
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 140px">
            <el-option label="上架" :value="1" />
            <el-option label="下架" :value="0" />
          </el-select>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :icon="Search" @click="handleQuery">查询</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <!-- ==================== ② 工具条 ==================== -->
      <div class="toolbar">
        <!-- v-perm：没有 demo:product:add 权限的用户看不到"新增"按钮 -->
        <el-button v-perm="'demo:product:add'" type="primary" :icon="Plus" @click="openDialog()">
          新增商品
        </el-button>

        <!-- 批量删除：必须先勾选行才能点 -->
        <el-button
          v-perm="'demo:product:remove'"
          type="danger"
          :icon="Delete"
          :disabled="selectedIds.length === 0"
          @click="handleBatchDelete"
        >
          批量删除
        </el-button>

        <span v-if="selectedIds.length > 0" class="text-muted">已选择 {{ selectedIds.length }} 项</span>
      </div>

      <!-- ==================== ③ 表格 ==================== -->
      <el-table
        v-loading="loading"
        :data="list"
        border
        stripe
        row-key="id"
        @selection-change="handleSelectionChange"
      >
        <!-- 序号：当前页里的第几条 -->
        <el-table-column label="序号" width="70" align="center">
          <template #default="{ $index }">
            <!-- (页码 - 1) * 每页条数 + 当前行下标 + 1 = 全局序号 -->
            {{ (query.pageNum - 1) * query.pageSize + $index + 1 }}
          </template>
        </el-table-column>

        <el-table-column type="selection" width="50" align="center" />

        <el-table-column prop="name" label="商品名称" min-width="160" show-overflow-tooltip />
        <el-table-column prop="category" label="分类" width="100" align="center" />
        <el-table-column label="价格" width="120" align="right">
          <template #default="{ row }">
            <!-- toFixed(2) 固定保留两位小数：299 -> "299.00" -->
            <span class="price">¥{{ formatPrice(row.price) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="stock" label="库存" width="100" align="center" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '上架' : '下架' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">
            <span>{{ row.remark || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" min-width="160" />
        <el-table-column label="操作" width="160" align="center" fixed="right">
          <!--
            注意这里写的 "row as Product"：
            Element Plus 表格插槽里的 row 类型是它自己的 DefaultRow（一个"键值随便取"的字典），
            TypeScript 不会自动知道它就是我们的 Product。
            用 "as Product" 显式转换一次，调用处理函数时就能拿到完整的类型提示。
          -->
          <template #default="{ row }">
            <el-button v-perm="'demo:product:edit'" type="primary" link @click="openDialog(row as Product)">
              编辑
            </el-button>
            <el-button v-perm="'demo:product:remove'" type="danger" link @click="handleDelete(row as Product)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- ==================== ④ 分页器 ==================== -->
      <div class="table-pagination">
        <el-pagination
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </el-card>

    <!-- ==================== ⑤ 新增 / 编辑弹窗 ==================== -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑商品' : '新增商品'"
      width="600px"
      destroy-on-close
      @closed="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="商品名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入商品名称" maxlength="100" show-word-limit />
        </el-form-item>

        <el-form-item label="分类" prop="category">
          <!-- 演示数据只有这几个分类，写死方便演示；真实项目应该从分类表查 -->
          <el-select v-model="form.category" placeholder="请选择分类" style="width: 100%">
            <el-option v-for="item in categoryOptions" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>

        <el-form-item label="价格" prop="price">
          <!-- el-input-number 只能输入数字，自带加减按钮，:precision="2" 保留两位小数 -->
          <el-input-number v-model="form.price" :min="0" :precision="2" :step="1" style="width: 100%" />
        </el-form-item>

        <el-form-item label="库存" prop="stock">
          <el-input-number v-model="form.stock" :min="0" :step="1" style="width: 100%" />
        </el-form-item>

        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">上架</el-radio>
            <el-radio :value="0">下架</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="3" placeholder="请输入备注" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
/**
 * 【本组件的逻辑】
 * 页面只做三件事：
 *   1. 收集用户输入（查询条件、表单）；
 *   2. 调用 api/product.ts 里的函数；
 *   3. 把返回的数据渲染到表格 / 表单上。
 * 所有"和后端怎么说话"的细节都封在 api/product.ts 里，页面不关心。
 */
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Delete, Plus, Refresh, Search } from '@element-plus/icons-vue'
import {
  batchDeleteProducts,
  createProduct,
  deleteProduct,
  fetchProductList,
  updateProduct
} from '@/api/product'
import type { Product, ProductForm, ProductQuery } from '@/api/types'

/* ============================================================
 * 一、查询条件
 * ============================================================ */

/**
 * 查询条件对象。
 * pageNum 从 1 开始（不是 0），pageSize 默认 10 —— 这两个值和后端约定一致。
 */
const query = reactive<ProductQuery>({
  pageNum: 1,
  pageSize: 10,
  name: '',
  category: '',
  status: ''
})

/** 演示用的固定分类（真实项目这里应该调接口查分类表） */
const categoryOptions = ['外设', '家具', '数码', '图书']

/* ============================================================
 * 二、列表状态
 * ============================================================ */

/** 表格数据 */
const list = ref<Product[]>([])
/** 总条数，分页器要用 */
const total = ref(0)
/** 表格 loading 状态 */
const loading = ref(false)
/** 勾选中的行 id（批量删除用） */
const selectedIds = ref<number[]>([])

/* ============================================================
 * 三、表单状态
 * ============================================================ */

/** 弹窗是否显示 */
const dialogVisible = ref(false)
/** 是否编辑模式 */
const isEdit = ref(false)
/** 表单组件实例（用它调 validate()） */
const formRef = ref<FormInstance>()
/** 提交中状态 */
const submitting = ref(false)

/** 表单数据 */
const form = reactive<ProductForm>({
  name: '',
  category: '',
  price: 0,
  stock: 0,
  status: 1,
  remark: ''
})

/**
 * ============================================================
 * 四、表单校验规则
 * ============================================================
 * 每条规则都写清了"为什么这么定"，这样你照抄到别的模块时才知道该改成什么：
 *
 * - name 必填：商品没有名字就没法在列表里区分，所以必须有；
 * - name 最长 100：和数据库字段长度一致（varchar(100)），
 *   前端先拦一道，可以避免后端抛数据库异常；
 * - category 必填：分类是用来筛选商品的，缺了分类搜索就没意义；
 * - price 必填且 ≥ 0：价格为负数没有业务意义（要退货/优惠请用别的字段表达）；
 * - stock 必填且 ≥ 0：库存同理，不能是负数；
 * - status 必填：状态只有"上架/下架"两种，必须明确选一个。
 */
const rules = reactive<FormRules<ProductForm>>({
  name: [
    { required: true, message: '请输入商品名称', trigger: 'blur' },
    { max: 100, message: '商品名称不能超过 100 个字符', trigger: 'blur' }
  ],
  category: [{ required: true, message: '请选择分类', trigger: 'change' }],
  price: [
    { required: true, message: '请输入价格', trigger: 'blur' },
    {
      // 自定义校验器：参数依次是 (规则对象, 被校验的值, 回调函数)
      // 第一个参数我们用不上，所以写成 _rule（下划线开头表示"故意不用"，TS 不会报错）
      validator: (_rule, value, callback) => {
        if (value === null || value === undefined || value < 0) {
          callback(new Error('价格不能小于 0'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  stock: [
    { required: true, message: '请输入库存', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value === null || value === undefined || value < 0) {
          callback(new Error('库存不能小于 0'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
})

/* ============================================================
 * 五、数据加载
 * ============================================================ */

/**
 * 加载列表数据
 *
 * 后端返回的是分页对象 { records, total, current, size, pages }，
 * 响应拦截器已经帮我们把外层的 {code,msg,data} 剥掉了，
 * 所以这里拿到 page 就直接是分页对象本身。
 */
async function loadData(): Promise<void> {
  loading.value = true
  try {
    const page = await fetchProductList(query)
    list.value = page.records
    total.value = page.total
  } catch {
    // 失败提示已经由 api/request.ts 的响应拦截器统一弹出，这里不用重复弹
  } finally {
    // 无论成功失败都要关掉 loading，否则表格会一直转圈
    loading.value = false
  }
}

/**
 * 点击"查询"
 * 为什么要把 pageNum 改成 1？
 * 因为用户可能是在第 5 页上改的搜索条件，此时第一页才可能有结果，
 * 如果还停在第 5 页，就会看到"查不到数据"的假象。
 */
function handleQuery(): void {
  query.pageNum = 1
  loadData()
}

/** 点击"重置"：清空所有条件，回到第一页 */
function handleReset(): void {
  query.name = ''
  query.category = ''
  query.status = ''
  query.pageNum = 1
  loadData()
}

/**
 * 切换每页显示条数
 * @param size 新的每页条数
 */
function handleSizeChange(size: number): void {
  query.pageSize = size
  // 每页条数变了，页码必须回到 1，否则可能停在一个不存在的页码上
  query.pageNum = 1
  loadData()
}

/**
 * 点击页码
 * @param page 新的页码
 */
function handleCurrentChange(page: number): void {
  query.pageNum = page
  loadData()
}

/**
 * 表格勾选变化
 * @param rows 当前所有被勾选的行
 */
function handleSelectionChange(rows: Product[]): void {
  selectedIds.value = rows.map((item) => item.id)
}

/* ============================================================
 * 六、表单操作
 * ============================================================ */

/**
 * 打开新增 / 编辑弹窗
 * @param row 不传 = 新增；传了 = 编辑（把这一行数据回填到表单）
 */
function openDialog(row?: Product): void {
  isEdit.value = row !== undefined
  dialogVisible.value = true

  if (row) {
    form.id = row.id
    form.name = row.name
    form.category = row.category
    form.price = row.price
    form.stock = row.stock
    form.status = row.status
    form.remark = row.remark
  }
}

/**
 * 关闭弹窗时清空表单
 *
 * 为什么必须清空？
 * 因为 dialog 加了 destroy-on-close，弹窗内容会被销毁重建，
 * 但 form 对象是复用的。如果不清空，上次填的数据会残留到这次。
 */
function resetForm(): void {
  form.id = undefined
  form.name = ''
  form.category = ''
  form.price = 0
  form.stock = 0
  form.status = 1
  form.remark = ''
  // 清掉上一次的校验红字，否则一打开就显示"请输入商品名称"
  formRef.value?.clearValidate()
}

/**
 * 提交表单（新增或编辑）
 *
 * 流程：校验 → 调接口 → 关闭弹窗 → 重新查列表
 */
async function handleSubmit(): Promise<void> {
  // 表单组件还没准备好就先返回
  if (!formRef.value) {
    return
  }

  // 校验不通过时 validate() 会 reject，这里 catch 成 false 表示"不通过"
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }

  submitting.value = true
  try {
    if (isEdit.value && form.id !== undefined) {
      // 编辑：把 id 放在地址里
      await updateProduct(form.id, form)
      ElMessage.success('修改成功')
    } else {
      // 新增
      await createProduct(form)
      ElMessage.success('新增成功')
    }

    dialogVisible.value = false
    // 重新查一次列表，让新数据出现在表格里
    loadData()
  } catch {
    // 失败提示由响应拦截器统一弹出
  } finally {
    submitting.value = false
  }
}

/* ============================================================
 * 七、删除
 * ============================================================ */

/**
 * 删除单个商品
 * @param row 要删除的那一行
 *
 * 删除是危险操作，所以一定要先弹二次确认框。
 * ElMessageBox.confirm 在用户点"取消"时会 reject，
 * 我们用 try/catch 把"取消"这种情况接住，直接结束函数。
 */
async function handleDelete(row: Product): Promise<void> {
  try {
    await ElMessageBox.confirm(`确定要删除商品「${row.name}」吗？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '确定删除',
      cancelButtonText: '取消'
    })
  } catch {
    // 用户点了"取消"，什么也不做
    return
  }

  try {
    await deleteProduct(row.id)
    ElMessage.success('删除成功')

    // 删的是本页最后一条数据时，把页码退回去，否则会停在一个空页上
    if (list.value.length === 1 && query.pageNum > 1) {
      query.pageNum -= 1
    }
    loadData()
  } catch {
    // 失败提示由响应拦截器统一弹出
  }
}

/**
 * 批量删除
 * 先确认，再把 id 数组转成 "1,2,3" 的形式传给后端。
 */
async function handleBatchDelete(): Promise<void> {
  // 没有勾选任何行，直接返回（按钮也是 disabled 状态，正常点不到）
  if (selectedIds.value.length === 0) {
    return
  }

  try {
    await ElMessageBox.confirm(
      `确定要删除选中的 ${selectedIds.value.length} 个商品吗？`,
      '批量删除确认',
      {
        type: 'warning',
        confirmButtonText: '确定删除',
        cancelButtonText: '取消'
      }
    )
  } catch {
    return
  }

  try {
    await batchDeleteProducts(selectedIds.value)
    ElMessage.success('批量删除成功')
    // 清空勾选状态，否则批量删除按钮还处于 disabled
    selectedIds.value = []
    loadData()
  } catch {
    // 失败提示由响应拦截器统一弹出
  }
}

/* ============================================================
 * 八、工具函数 + 生命周期
 * ============================================================ */

/**
 * 价格格式化：固定两位小数
 * @param price 价格
 * @returns 例如 299 -> "299.00"，299.5 -> "299.50"
 *
 * 为什么要专门写一个函数？
 * 因为 toFixed 是数字自带的方法，但价格有可能因为后端数据异常变成 undefined，
 * 直接调 price.toFixed() 会报错。用 Number() 兜一层更稳。
 */
function formatPrice(price: number): string {
  return Number(price ?? 0).toFixed(2)
}

/**
 * 页面第一次加载时查一次数据。
 * onMounted 的意思是"组件挂载完成之后"，接口请求必须放在这里。
 */
onMounted(() => {
  loadData()
})
</script>

<style scoped>
/* 价格右对齐、颜色加深，方便一眼扫到 */
.price {
  color: #f56c6c;
  font-weight: 600;
}
</style>
