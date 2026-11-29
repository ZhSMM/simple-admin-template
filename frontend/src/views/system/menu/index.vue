<!--
  【文件职责】
  菜单管理：用树形表格展示"目录 / 菜单 / 按钮"三层结构，并支持新增、编辑、删除。

  【在架构中的位置】
  路由表里 path = '/system/menu' 的那条路由用的就是它，
  需要的权限码是 system:menu:list。

  【初学者先看这里】
  菜单表 sys_menu 同时承担两个角色：
    1. 它决定了左侧菜单显示什么（目录 M / 菜单 C）；
    2. 它也是"权限点"的登记表（按钮 F），每个按钮 F 都带一个权限码。
  所以菜单管理和权限管理其实是同一张表。

  【树形表格怎么实现】
  el-table 本身支持树形数据，只要满足 3 个条件：
    - 行的数据里有 children 数组（子节点）；
    - 给 el-table 加 row-key="id"（每行唯一标识）；
    - 给 el-table 加 :tree-props="{ children: 'children' }"（告诉它子节点字段叫什么）。
-->
<template>
  <div class="page-container">
    <el-card shadow="never">
      <!-- ============ 工具条 ============ -->
      <div class="toolbar">
        <el-button v-perm="'system:menu:add'" type="primary" :icon="Plus" @click="openDialog()">
          新增菜单
        </el-button>
        <el-button :icon="Refresh" @click="loadData">刷新</el-button>
        <span class="text-muted">菜单结构与后端 sys_menu 表一一对应</span>
      </div>

      <!-- ============ 树形表格 ============ -->
      <el-table
        v-loading="loading"
        :data="menuTree"
        row-key="id"
        border
        default-expand-all
        :tree-props="{ children: 'children' }"
      >
        <el-table-column prop="menuName" label="菜单名称" min-width="180" />
        <el-table-column label="类型" width="90" align="center">
          <template #default="{ row }">
            <!-- 三种类型用三种颜色区分：目录=蓝色，菜单=绿色，按钮=灰色 -->
            <el-tag :type="menuTypeTag(row.menuType).type" effect="plain">
              {{ menuTypeTag(row.menuType).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="图标" width="90" align="center">
          <template #default="{ row }">
            <el-icon v-if="row.icon" :size="18">
              <!-- 后端存的是图标组件名（如 "User"），这里用 component 动态渲染 -->
              <component :is="row.icon" />
            </el-icon>
            <span v-else class="text-muted">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="perms" label="权限码" min-width="160">
          <template #default="{ row }">
            <span>{{ row.perms || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="path" label="路由地址" min-width="150">
          <template #default="{ row }">
            <span>{{ row.path || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="70" align="center" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '正常' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" align="center" fixed="right">
          <!-- row as SysMenu：把 Element Plus 表格的通用行类型转成我们的 SysMenu -->
          <template #default="{ row }">
            <el-button v-perm="'system:menu:edit'" type="primary" link @click="openDialog(row as SysMenu)">
              编辑
            </el-button>
            <el-button v-perm="'system:menu:remove'" type="danger" link @click="handleDelete(row as SysMenu)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- ============ 新增 / 编辑菜单弹窗 ============ -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑菜单' : '新增菜单'"
      width="600px"
      destroy-on-close
      @closed="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <!-- 上级菜单：树形下拉框 -->
        <el-form-item label="上级菜单" prop="parentId">
          <!--
            el-tree-select 的 props 只能配 label / children / disabled 三个字段；
            "选中值取哪个字段"由 node-key="id" 决定（它内部会把 value 映射到 node-key）。
          -->
          <el-tree-select
            v-model="form.parentId"
            :data="parentTree"
            :props="{ label: 'menuName', children: 'children' }"
            node-key="id"
            check-strictly
            clearable
            placeholder="不选则为顶级菜单"
            style="width: 100%"
          />
        </el-form-item>

        <!-- 菜单类型 -->
        <el-form-item label="菜单类型" prop="menuType">
          <el-radio-group v-model="form.menuType">
            <el-radio value="M">目录</el-radio>
            <el-radio value="C">菜单</el-radio>
            <el-radio value="F">按钮</el-radio>
          </el-radio-group>
          <div class="form-tip">
            目录=只有分组没有页面；菜单=对应一个前端页面；按钮=只是一个权限点
          </div>
        </el-form-item>

        <el-form-item label="菜单名称" prop="menuName">
          <el-input v-model="form.menuName" placeholder="请输入菜单名称" />
        </el-form-item>

        <!-- 按钮类型没有页面，不需要路由地址 -->
        <el-form-item v-if="form.menuType !== 'F'" label="路由地址" prop="path">
          <el-input v-model="form.path" placeholder="如 /system/user" />
        </el-form-item>

        <el-form-item v-if="form.menuType !== 'F'" label="图标" prop="icon">
          <el-select v-model="form.icon" placeholder="请选择图标" clearable style="width: 100%">
            <el-option v-for="item in iconOptions" :key="item" :label="item" :value="item">
              <div class="icon-option">
                <el-icon><component :is="item" /></el-icon>
                <span>{{ item }}</span>
              </div>
            </el-option>
          </el-select>
        </el-form-item>

        <el-form-item label="权限码" prop="perms">
          <el-input v-model="form.perms" placeholder="如 system:user:list" />
          <div class="form-tip">格式：模块:对象:动作，全小写</div>
        </el-form-item>

        <el-form-item label="排序" prop="sort">
          <el-input-number v-model="form.sort" :min="0" :max="999" />
          <span class="form-tip inline">数字越小越靠前</span>
        </el-form-item>

        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">正常</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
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
 * 1. 加载整棵菜单树，用树形表格展示；
 * 2. 新增/编辑时，用 el-tree-select 让用户挑上级菜单；
 * 3. 保存时把菜单数据提交给后端。
 */
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Plus, Refresh } from '@element-plus/icons-vue'
import { createMenu, deleteMenu, fetchMenuList, updateMenu } from '@/api/menu'
import type { MenuForm, MenuType, SysMenu } from '@/api/types'

/* ==================== 列表 ==================== */

/** 菜单树数据（表格和上级菜单下拉框都用它） */
const menuTree = ref<SysMenu[]>([])
/** loading 状态 */
const loading = ref(false)

/* ==================== 表单 ==================== */

const dialogVisible = ref(false)
const isEdit = ref(false)
const formRef = ref<FormInstance>()
const submitting = ref(false)

/** 表单数据 */
const form = reactive<MenuForm>({
  parentId: 0,
  menuName: '',
  menuType: 'C',
  path: '',
  icon: '',
  perms: '',
  sort: 1,
  status: 1
})

/** 表单校验规则 */
const rules = reactive<FormRules<MenuForm>>({
  menuName: [{ required: true, message: '请输入菜单名称', trigger: 'blur' }],
  menuType: [{ required: true, message: '请选择菜单类型', trigger: 'change' }],
  path: [
    {
      // 目录和菜单都要有路由地址，按钮不需要
      validator: (_rule, value, callback) => {
        if (form.menuType !== 'F' && !value) {
          callback(new Error('请输入路由地址'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  perms: [
    {
      // 权限码格式：模块:对象:动作
      validator: (_rule, value, callback) => {
        if (value && !/^[a-z]+:[a-z]+:[a-z]+$/.test(value)) {
          callback(new Error('权限码格式应为 模块:对象:动作，例如 system:user:list'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
})

/** 可选的图标名（Element Plus 内置图标，名字直接写在这里就能用） */
const iconOptions = [
  'User',
  'UserFilled',
  'Setting',
  'Menu',
  'Grid',
  'Goods',
  'Odometer',
  'Folder',
  'FolderOpened',
  'Document',
  'OfficeBuilding',
  'Suitcase',
  'Basketball',
  'Star'
]

/**
 * 上级菜单的可选项
 *
 * 编辑时必须把"自己"从候选里去掉 —— 否则用户可能把自己设成自己的上级，
 * 数据就变成死循环了。
 */
const parentTree = computed(() => {
  if (!isEdit.value || form.id === undefined) {
    return menuTree.value
  }
  return removeNode(menuTree.value, form.id)
})

/**
 * 从树里删除某个节点（连同它的所有子节点）
 * @param nodes 原始树
 * @param excludeId 要剔除的节点 id
 */
function removeNode(nodes: SysMenu[], excludeId: number): SysMenu[] {
  return nodes
    .filter((node) => node.id !== excludeId)
    .map((node) => ({
      ...node,
      children: node.children ? removeNode(node.children, excludeId) : node.children
    }))
}

/**
 * 菜单类型 → 中文名 + 标签颜色
 * @param type M / C / F
 */
function menuTypeTag(type: MenuType): { label: string; type: 'primary' | 'success' | 'info' } {
  if (type === 'M') {
    return { label: '目录', type: 'primary' }
  }
  if (type === 'C') {
    return { label: '菜单', type: 'success' }
  }
  return { label: '按钮', type: 'info' }
}

/** 加载菜单树 */
async function loadData(): Promise<void> {
  loading.value = true
  try {
    menuTree.value = await fetchMenuList()
  } catch {
    // 错误提示由响应拦截器统一处理
  } finally {
    loading.value = false
  }
}

/**
 * 打开新增/编辑弹窗
 * @param row 不传 = 新增；传了 = 编辑
 */
function openDialog(row?: SysMenu): void {
  isEdit.value = row !== undefined
  dialogVisible.value = true

  if (row) {
    form.id = row.id
    form.parentId = row.parentId
    form.menuName = row.menuName
    form.menuType = row.menuType
    form.path = row.path ?? ''
    form.icon = row.icon ?? ''
    form.perms = row.perms ?? ''
    form.sort = row.sort
    form.status = row.status ?? 1
  }
}

/** 关闭弹窗时清空表单 */
function resetForm(): void {
  form.id = undefined
  form.parentId = 0
  form.menuName = ''
  form.menuType = 'C'
  form.path = ''
  form.icon = ''
  form.perms = ''
  form.sort = 1
  form.status = 1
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
      await updateMenu(form.id, form)
      ElMessage.success('修改成功')
    } else {
      await createMenu(form)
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

/** 删除菜单（有子菜单时后端不允许删除） */
async function handleDelete(row: SysMenu): Promise<void> {
  try {
    await ElMessageBox.confirm(`确定要删除菜单「${row.menuName}」吗？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '确定删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }

  try {
    await deleteMenu(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch {
    // 错误提示由响应拦截器统一处理
  }
}

/** 页面加载时拉一次菜单树 */
onMounted(() => {
  loadData()
})
</script>

<style scoped>
.form-tip {
  font-size: 12px;
  color: #909399;
  line-height: 1.6;
}

.form-tip.inline {
  margin-left: 10px;
}

.icon-option {
  display: flex;
  align-items: center;
  gap: 8px;
}
</style>
