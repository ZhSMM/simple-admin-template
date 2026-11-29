<!--
  【文件职责】
  角色管理：分页查询、新增、编辑、删除角色，以及给角色"分配权限"（勾选菜单/按钮）。

  【在架构中的位置】
  路由表里 path = '/system/role' 的那条路由用的就是它，
  需要的权限码是 system:role:list，分配权限按钮还需要 system:role:assign。

  【初学者先看这里】
  权限模型的链路是：用户 → 角色 → 菜单/权限点。
  所以"给角色分配权限"这个动作，本质上就是：
    把菜单树里勾中的那些菜单 id 存进 sys_role_menu 表。
  后端在登录时会顺着这条链路，把该用户的权限码汇总成一串字符串发给前端。

  【为什么回显要写在 nextTick 里？】
  el-tree 的 setCheckedKeys 必须在"树已经渲染出来"之后才能调用，
  而树的数据是异步请求回来的，DOM 还没画完时调用 setCheckedKeys 会不生效。
  nextTick 会等 Vue 把这一轮 DOM 更新做完再执行我们的代码，时机刚好。
-->
<template>
  <div class="page-container">
    <!-- ============ 搜索区 ============ -->
    <el-card shadow="never" class="search-card">
      <el-form :model="query" inline class="search-form">
        <el-form-item label="角色名称">
          <el-input
            v-model="query.roleName"
            placeholder="请输入角色名称"
            clearable
            style="width: 180px"
            @keyup.enter="handleQuery"
          />
        </el-form-item>

        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 140px">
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

    <el-card shadow="never">
      <!-- ============ 工具条 ============ -->
      <div class="toolbar">
        <el-button v-perm="'system:role:add'" type="primary" :icon="Plus" @click="openDialog()">
          新增角色
        </el-button>
        <span class="text-muted">提示：删除角色请在表格里点该行的"删除"按钮</span>
      </div>

      <!-- ============ 数据表格 ============ -->
      <el-table v-loading="loading" :data="list" border stripe row-key="id">
        <el-table-column prop="roleName" label="角色名称" min-width="140" />
        <el-table-column prop="roleCode" label="角色编码" min-width="140" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '正常' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="160" />
        <el-table-column prop="createTime" label="创建时间" min-width="160" />
        <el-table-column label="操作" width="220" align="center" fixed="right">
          <!-- row as SysRole：把 Element Plus 表格的通用行类型转成我们的 SysRole -->
          <template #default="{ row }">
            <el-button v-perm="'system:role:edit'" type="primary" link @click="openDialog(row as SysRole)">
              编辑
            </el-button>
            <el-button v-perm="'system:role:assign'" type="warning" link @click="openAssignDialog(row as SysRole)">
              分配权限
            </el-button>
            <el-button v-perm="'system:role:remove'" type="danger" link @click="handleDelete(row as SysRole)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- ============ 分页器 ============ -->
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

    <!-- ============ 新增 / 编辑角色弹窗 ============ -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑角色' : '新增角色'"
      width="520px"
      destroy-on-close
      @closed="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="角色名称" prop="roleName">
          <el-input v-model="form.roleName" placeholder="请输入角色名称" />
        </el-form-item>

        <el-form-item label="角色编码" prop="roleCode">
          <!-- 角色编码在后端判断权限时会用到（例如 admin 就是超级管理员），
               建议用小写英文，如 operator、guest -->
          <el-input v-model="form.roleCode" placeholder="请输入角色编码，如 operator" />
        </el-form-item>

        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">正常</el-radio>
            <el-radio :value="0">停用</el-radio>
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

    <!-- ============ 分配权限弹窗 ============ -->
    <el-dialog
      v-model="assignVisible"
      title="分配权限"
      width="600px"
      destroy-on-close
    >
      <el-alert type="info" :closable="false" class="assign-tip">
        <template #title>
          勾选该角色可以访问的菜单和按钮。父级目录会被自动勾选，取消父级会连带取消子级。
        </template>
      </el-alert>

      <!--
        el-tree 参数说明：
        - data            树形数据（菜单树）
        - show-checkbox   显示复选框
        - node-key="id"   每个节点的唯一标识，回显时靠它匹配
        - :props          告诉 tree 哪个字段是标题、哪个字段是子节点
        - default-expand-all 默认展开所有层级
      -->
      <el-tree
        ref="treeRef"
        v-loading="treeLoading"
        :data="menuTree"
        node-key="id"
        show-checkbox
        default-expand-all
        :props="{ label: 'menuName', children: 'children' }"
      />

      <template #footer>
        <el-button @click="assignVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleAssignSubmit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
/**
 * 【本组件的逻辑】
 * 除了常规的增删改查，还多了一个"分配权限"弹窗：
 *   打开时：拉菜单树 + 拉该角色已有的菜单 id → 回显勾选状态；
 *   保存时：读出勾选的 id 数组 → 提交给后端。
 */
import { nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, ElTree, type FormInstance, type FormRules } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import {
  createRole,
  deleteRole,
  fetchMenuTree,
  fetchRoleList,
  fetchRoleMenus,
  updateRole
} from '@/api/role'
import type { RoleForm, RoleQuery, SysMenu, SysRole } from '@/api/types'

/* ==================== 查询条件 ==================== */

const query = reactive<RoleQuery>({
  pageNum: 1,
  pageSize: 10,
  roleName: '',
  status: ''
})

/** 表格数据 */
const list = ref<SysRole[]>([])
/** 总条数 */
const total = ref(0)
/** loading 状态 */
const loading = ref(false)

/* ==================== 角色表单 ==================== */

const dialogVisible = ref(false)
const isEdit = ref(false)
const formRef = ref<FormInstance>()
const submitting = ref(false)

/** 表单数据 */
const form = reactive<RoleForm>({
  roleName: '',
  roleCode: '',
  status: 1,
  remark: ''
})

/** 表单校验规则 */
const rules = reactive<FormRules<RoleForm>>({
  roleName: [{ required: true, message: '请输入角色名称', trigger: 'blur' }],
  roleCode: [
    { required: true, message: '请输入角色编码', trigger: 'blur' },
    // 角色编码在后端是"权限判断依据"，不允许出现空格
    { pattern: /^\S+$/, message: '角色编码不能包含空格', trigger: 'blur' }
  ]
})

/* ==================== 分配权限 ==================== */

/** 分配权限弹窗是否显示 */
const assignVisible = ref(false)
/** 正在分配权限的角色 */
const currentRole = ref<SysRole | null>(null)
/** 菜单树数据 */
const menuTree = ref<SysMenu[]>([])
/** 树的 loading 状态 */
const treeLoading = ref(false)
/** el-tree 的组件实例，用来调用 setCheckedKeys / getCheckedKeys */
const treeRef = ref<InstanceType<typeof ElTree>>()

/* ==================== 列表相关 ==================== */

/** 加载角色列表 */
async function loadData(): Promise<void> {
  loading.value = true
  try {
    const page = await fetchRoleList(query)
    list.value = page.records
    total.value = page.total
  } catch {
    // 错误提示由响应拦截器统一处理
  } finally {
    loading.value = false
  }
}

/** 查询：回到第 1 页 */
function handleQuery(): void {
  query.pageNum = 1
  loadData()
}

/** 重置条件 */
function handleReset(): void {
  query.roleName = ''
  query.status = ''
  query.pageNum = 1
  loadData()
}

/** 切换每页条数 */
function handleSizeChange(size: number): void {
  query.pageSize = size
  query.pageNum = 1
  loadData()
}

/** 切换页码 */
function handleCurrentChange(page: number): void {
  query.pageNum = page
  loadData()
}

/* ==================== 表单相关 ==================== */

/**
 * 打开新增/编辑弹窗
 * @param row 不传 = 新增；传了 = 编辑
 */
function openDialog(row?: SysRole): void {
  isEdit.value = row !== undefined
  dialogVisible.value = true

  if (row) {
    form.id = row.id
    form.roleName = row.roleName
    form.roleCode = row.roleCode
    form.status = row.status
    form.remark = row.remark
  }
}

/** 关闭弹窗时清空表单 */
function resetForm(): void {
  form.id = undefined
  form.roleName = ''
  form.roleCode = ''
  form.status = 1
  form.remark = ''
  formRef.value?.clearValidate()
}

/** 提交表单 */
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
      await updateRole(form.id, form)
      ElMessage.success('修改成功')
    } else {
      await createRole(form)
      ElMessage.success('新增成功')
    }

    dialogVisible.value = false
    loadData()
  } catch {
    // 错误提示由响应拦截器统一处理
  } finally {
    submitting.value = false
  }
}

/**
 * 删除角色
 * @param row 要删除的角色（内置 admin 角色后端不允许删除）
 */
async function handleDelete(row: SysRole): Promise<void> {
  try {
    await ElMessageBox.confirm(`确定要删除角色「${row.roleName}」吗？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '确定删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }

  try {
    await deleteRole(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch {
    // 错误提示由响应拦截器统一处理
  }
}

/* ==================== 分配权限 ==================== */

/**
 * 打开"分配权限"弹窗
 * @param row 要分配权限的角色
 *
 * 三步：
 * 1. 记住当前操作的是哪个角色；
 * 2. 拉菜单树（要勾选的候选项）；
 * 3. 拉这个角色已经勾选的菜单 id，等树渲染出来后回显。
 */
async function openAssignDialog(row: SysRole): Promise<void> {
  currentRole.value = row
  assignVisible.value = true
  treeLoading.value = true

  try {
    // 菜单树和已勾选 id 可以并行请求，节省时间
    const [tree, menuIds] = await Promise.all([fetchMenuTree(), fetchRoleMenus(row.id)])
    menuTree.value = tree

    // 等 Vue 把树渲染完（nextTick），再设置勾选状态。
    // 表格里的 menuIds 可能是空的（该角色还没分配过任何权限），
    // 这时 setCheckedKeys([]) 相当于"什么都不勾"，也是正确的。
    await nextTick()
    // el-dialog 第一次打开时树还没挂载的话，最多再等一拍
    if (!treeRef.value) {
      await nextTick()
    }
    treeRef.value?.setCheckedKeys(menuIds ?? [])
  } catch {
    // 错误提示由响应拦截器统一处理
  } finally {
    treeLoading.value = false
  }
}

/**
 * 保存分配权限
 *
 * getCheckedKeys() 拿到的是"被勾选"的节点 id 数组，
 * 这就是要提交给后端的 menuIds。
 * （父级目录如果只是半选状态——也就是子节点被选中但自己没被勾上——
 *   不会出现在结果里；如果后端要求把父级也存进去，
 *   可以把 treeRef.value?.getHalfCheckedKeys() 也一起合并。）
 */
async function handleAssignSubmit(): Promise<void> {
  if (!currentRole.value) {
    return
  }

  // getCheckedKeys() 返回的是 TreeKey[]（可能是 string 也可能是 number），
  // 我们的节点 key 是数字 id，所以显式转成 number[] 再提交。
  const menuIds = (treeRef.value?.getCheckedKeys() ?? []) as number[]

  submitting.value = true
  try {
    // 后端约定：修改角色时把 menuIds 一起带上，就等于重新分配权限
    await updateRole(currentRole.value.id, {
      id: currentRole.value.id,
      roleName: currentRole.value.roleName,
      roleCode: currentRole.value.roleCode,
      status: currentRole.value.status,
      remark: currentRole.value.remark,
      menuIds
    })

    ElMessage.success('权限分配成功')
    assignVisible.value = false
    loadData()
  } catch {
    // 错误提示由响应拦截器统一处理
  } finally {
    submitting.value = false
  }
}

/** 页面加载时查一次列表 */
onMounted(() => {
  loadData()
})
</script>

<style scoped>
.assign-tip {
  margin-bottom: 12px;
}
</style>
