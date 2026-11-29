<!--
  【文件职责】
  用户管理：分页查询、新增、编辑、删除、批量删除用户。

  【在架构中的位置】
  路由表里 path = '/system/user' 的那条路由用的就是它，
  需要的权限码是 system:user:list。

  【初学者先看这里】
  一个典型的"列表页"由 4 块拼起来：
    ① 搜索表单（条件变了要重新查）
    ② 工具条（新增 / 批量删除按钮）
    ③ 数据表格
    ④ 分页器
  新增一个业务模块时，把这个文件的结构照抄一份改改字段名就行了
  （可以参考 views/demo/product/index.vue，那份注释更详细）。
-->
<template>
  <div class="page-container">
    <!-- ============ ① 搜索区 ============ -->
    <el-card shadow="never" class="search-card">
      <el-form :model="query" inline class="search-form">
        <el-form-item label="用户名">
          <el-input
            v-model="query.username"
            placeholder="请输入用户名"
            clearable
            style="width: 180px"
            @keyup.enter="handleQuery"
          />
        </el-form-item>

        <el-form-item label="昵称">
          <el-input
            v-model="query.nickname"
            placeholder="请输入昵称"
            clearable
            style="width: 180px"
            @keyup.enter="handleQuery"
          />
        </el-form-item>

        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 140px">
            <!-- value 和后端约定的状态值一致：1 正常、0 停用 -->
            <el-option label="正常" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :icon="Search" @click="handleQuery">查询</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- ============ ② 工具条 ============ -->
    <el-card shadow="never">
      <div class="toolbar">
        <!-- v-perm：没有 system:user:add 权限的用户看不到这个按钮 -->
        <el-button v-perm="'system:user:add'" type="primary" :icon="Plus" @click="openDialog()">
          新增用户
        </el-button>

        <!-- 批量删除：必须先勾选行才能点 -->
        <el-button
          v-perm="'system:user:remove'"
          type="danger"
          :icon="Delete"
          :disabled="selectedIds.length === 0"
          @click="handleBatchDelete"
        >
          批量删除
        </el-button>

        <span v-if="selectedIds.length > 0" class="text-muted">
          已选择 {{ selectedIds.length }} 项
        </span>
      </div>

      <!-- ============ ③ 数据表格 ============ -->
      <el-table
        v-loading="loading"
        :data="list"
        border
        stripe
        row-key="id"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column prop="username" label="用户名" min-width="120" />
        <el-table-column prop="nickname" label="昵称" min-width="120" />
        <el-table-column prop="email" label="邮箱" min-width="180" />
        <el-table-column label="角色" min-width="140">
          <template #default="{ row }">
            <!-- roleNames 是后端返回的角色名数组，拼成一行显示 -->
            <span>{{ (row.roleNames ?? []).join(', ') || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <!-- 正常用绿色 tag，停用用灰色 tag -->
            <el-tag :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '正常' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" min-width="160" />
        <el-table-column label="操作" width="160" align="center" fixed="right">
          <!-- row as SysUser：把 Element Plus 表格的通用行类型转成我们的 SysUser -->
          <template #default="{ row }">
            <el-button v-perm="'system:user:edit'" type="primary" link @click="openDialog(row as SysUser)">
              编辑
            </el-button>
            <el-button v-perm="'system:user:remove'" type="danger" link @click="handleDelete(row as SysUser)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- ============ ④ 分页器 ============ -->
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

    <!-- ============ 新增 / 编辑弹窗 ============ -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑用户' : '新增用户'"
      width="560px"
      destroy-on-close
      @closed="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="用户名" prop="username">
          <!-- 编辑时禁用：用户名是唯一标识，不允许改 -->
          <el-input v-model="form.username" :disabled="isEdit" placeholder="请输入用户名" />
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <!-- 编辑时留空 = 不修改密码（后端约定：password 传空串表示不改） -->
          <el-input
            v-model="form.password"
            type="password"
            show-password
            :placeholder="isEdit ? '留空表示不修改密码' : '请输入密码，至少 6 位'"
          />
        </el-form-item>

        <el-form-item label="昵称" prop="nickname">
          <el-input v-model="form.nickname" placeholder="请输入昵称" />
        </el-form-item>

        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" placeholder="请输入邮箱" />
        </el-form-item>

        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">正常</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="角色" prop="roleIds">
          <!-- 多选框的选项来自后端的角色列表接口 -->
          <el-select v-model="form.roleIds" multiple placeholder="请选择角色" style="width: 100%">
            <el-option
              v-for="item in roleOptions"
              :key="item.id"
              :label="item.roleName"
              :value="item.id"
            />
          </el-select>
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
 * 页面本身只负责"收集数据 + 调用 api/user.ts 里的函数 + 渲染表格"，
 * 具体怎么和后端通信，全部封装在 api/user.ts 里。
 */
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Delete, Plus, Refresh, Search } from '@element-plus/icons-vue'
import {
  batchDeleteUsers,
  createUser,
  deleteUser,
  fetchRoleOptions,
  fetchUserList,
  updateUser
} from '@/api/user'
import type { RoleOption, SysUser, UserForm, UserQuery } from '@/api/types'

/* ==================== 查询条件 ==================== */

/** 查询条件。pageNum / pageSize 是分页参数，后端规定 pageNum 从 1 开始。 */
const query = reactive<UserQuery>({
  pageNum: 1,
  pageSize: 10,
  username: '',
  nickname: '',
  status: ''
})

/** 表格数据 */
const list = ref<SysUser[]>([])
/** 总条数（分页器要用） */
const total = ref(0)
/** 表格 loading 状态 */
const loading = ref(false)
/** 勾选的行的 id 数组（批量删除用） */
const selectedIds = ref<number[]>([])

/* ==================== 表单 ==================== */

/** 弹窗是否显示 */
const dialogVisible = ref(false)
/** 是不是"编辑"模式（决定标题、用户名是否禁用、密码是否必填） */
const isEdit = ref(false)
/** 弹窗里的表单组件实例 */
const formRef = ref<FormInstance>()
/** 提交中状态 */
const submitting = ref(false)

/** 表单数据 */
const form = reactive<UserForm>({
  username: '',
  password: '',
  nickname: '',
  email: '',
  status: 1,
  remark: '',
  roleIds: []
})

/** 角色下拉选项（新增/编辑弹窗里用） */
const roleOptions = ref<RoleOption[]>([])

/**
 * 表单校验规则
 *
 * 为什么校验规则要写成 computed（能根据 isEdit 变化）？
 * 因为"新增"和"编辑"的规则不一样：
 *   - 用户名：新增必填，编辑时根本不让改；
 *   - 密码：新增必填且至少 6 位，编辑时留空表示"不改密码"，所以不能必填。
 * 用 computed 就能根据当前模式动态生成规则，不用写两套。
 */
const rules = computed<FormRules<UserForm>>(() => ({
  username: [{ required: !isEdit.value, message: '请输入用户名', trigger: 'blur' }],
  password: [
    { required: !isEdit.value, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于 6 位', trigger: 'blur' }
  ],
  nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    // type: 'email' 是 Element Plus 内置的邮箱格式校验
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' }
  ]
}))

/**
 * 加载列表数据
 *
 * 为什么要传 query 整个对象？
 * 因为 axios 的 params 会自动把对象的每个字段拼成查询参数：
 *   { pageNum: 1, pageSize: 10, username: '', nickname: '', status: '' }
 *   → ?pageNum=1&pageSize=10&username=&nickname=&status=
 * 空字符串后端会当成"不按这个条件过滤"。
 */
async function loadData(): Promise<void> {
  loading.value = true
  try {
    const page = await fetchUserList(query)
    list.value = page.records
    total.value = page.total
  } catch {
    // 错误提示已由响应拦截器统一处理，这里不用再弹
  } finally {
    loading.value = false
  }
}

/** 点击"查询"：回到第 1 页再查，否则可能停在第 5 页而结果只有 2 页 */
function handleQuery(): void {
  query.pageNum = 1
  loadData()
}

/** 点击"重置"：清空查询条件，回到第 1 页 */
function handleReset(): void {
  query.username = ''
  query.nickname = ''
  query.status = ''
  query.pageNum = 1
  loadData()
}

/** 表格勾选变化时触发，拿到所有被勾选的行 */
function handleSelectionChange(rows: SysUser[]): void {
  selectedIds.value = rows.map((item) => item.id)
}

/** 切换每页条数 */
function handleSizeChange(size: number): void {
  query.pageSize = size
  // 每页条数变了，页码要重置到 1，否则可能出现空白页
  query.pageNum = 1
  loadData()
}

/** 点击页码 */
function handleCurrentChange(page: number): void {
  query.pageNum = page
  loadData()
}

/**
 * 打开新增/编辑弹窗
 * @param row 不传 = 新增；传了 = 编辑（把这一行的数据回填到表单）
 */
async function openDialog(row?: SysUser): Promise<void> {
  isEdit.value = row !== undefined
  dialogVisible.value = true

  if (row) {
    // 编辑：把后端返回的数据填进表单
    form.id = row.id
    form.username = row.username
    form.nickname = row.nickname
    form.email = row.email
    form.status = row.status
    form.remark = row.remark
    // roleIds 要复制一份，不能直接引用 row.roleIds，
    // 否则用户在下拉框里取消勾选时，会把表格里的原始数据也改掉
    form.roleIds = [...(row.roleIds ?? [])]
    // 编辑时密码留空 = 不改密码
    form.password = ''
  }

  // 角色选项只需要加载一次，缓存起来重复用
  if (roleOptions.value.length === 0) {
    try {
      roleOptions.value = await fetchRoleOptions()
    } catch {
      roleOptions.value = []
    }
  }
}

/** 关闭弹窗时清空表单，避免下次打开还留着上次的脏数据 */
function resetForm(): void {
  form.id = undefined
  form.username = ''
  form.password = ''
  form.nickname = ''
  form.email = ''
  form.status = 1
  form.remark = ''
  form.roleIds = []
  formRef.value?.clearValidate()
}

/**
 * 提交表单
 * 流程：校验 → 调接口 → 关弹窗 → 重新查列表
 */
async function handleSubmit(): Promise<void> {
  if (!formRef.value) {
    return
  }

  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }

  submitting.value = true
  try {
    if (isEdit.value && form.id !== undefined) {
      await updateUser(form.id, form)
      ElMessage.success('修改成功')
    } else {
      await createUser(form)
      ElMessage.success('新增成功')
    }

    dialogVisible.value = false
    loadData()
  } catch {
    // 错误提示由响应拦截器统一弹出
  } finally {
    submitting.value = false
  }
}

/**
 * 删除单个用户
 * 删除是不可逆操作，所以一定要先弹确认框。
 */
async function handleDelete(row: SysUser): Promise<void> {
  try {
    await ElMessageBox.confirm(
      `确定要删除用户「${row.nickname || row.username}」吗？`,
      '删除确认',
      {
        type: 'warning',
        confirmButtonText: '确定删除',
        cancelButtonText: '取消'
      }
    )
  } catch {
    // 用户点了"取消"，直接结束，什么都不做
    return
  }

  try {
    await deleteUser(row.id)
    ElMessage.success('删除成功')

    // 如果删的是当前页最后一条数据，就把页码退回去，否则会停在一个空页
    if (list.value.length === 1 && query.pageNum > 1) {
      query.pageNum -= 1
    }
    loadData()
  } catch {
    // 错误提示由响应拦截器统一弹出
  }
}

/** 批量删除 */
async function handleBatchDelete(): Promise<void> {
  if (selectedIds.value.length === 0) {
    return
  }

  try {
    await ElMessageBox.confirm(
      `确定要删除选中的 ${selectedIds.value.length} 个用户吗？`,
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
    await batchDeleteUsers(selectedIds.value)
    ElMessage.success('批量删除成功')
    selectedIds.value = []
    loadData()
  } catch {
    // 错误提示由响应拦截器统一弹出
  }
}

/**
 * 页面一进来就查一次数据。
 * onMounted = "组件第一次挂载完成之后"，接口请求要放在这里。
 */
onMounted(() => {
  loadData()
})
</script>

<style scoped>
/* 页面里大部分样式可以直接用 styles/index.scss 里的公共类，
   这里只写"本页独有"的样式。 */
</style>
