<template>
  <div class="page">
    <div class="card">
      <div class="topbar">
        <div class="title">收支管理面板</div>
        <div style="display:flex; gap:10px; align-items:center;">
          <el-tag type="success">当前用户：{{ user?.username || '未登录' }}</el-tag>
          <el-button size="small" @click="refreshAll">刷新数据</el-button>
          <el-button size="small" type="danger" plain @click="logout">退出登录</el-button>
        </div>
      </div>

      <div class="content">
        <div class="grid">
          <div class="panel">
            <el-form :model="createForm" label-width="92px">
              <el-form-item label="金额">
                <el-input-number
                  v-model="createForm.amount"
                  :min="0.01"
                  :step="1"
                  :precision="2"
                  style="width: 100%;"
                />
              </el-form-item>

              <el-form-item label="类型">
                <el-radio-group v-model="createForm.type">
                  <el-radio-button label="income">收入</el-radio-button>
                  <el-radio-button label="expense">支出</el-radio-button>
                </el-radio-group>
              </el-form-item>

              <el-form-item label="分类">
                <el-select
                  v-model="createForm.category"
                  placeholder="选择分类"
                  style="width: 100%;"
                >
                  <el-option
                    v-for="c in categories"
                    :key="c"
                    :label="c"
                    :value="c"
                  />
                </el-select>
              </el-form-item>

              <el-form-item label="备注">
                <el-input
                  v-model="createForm.description"
                  maxlength="200"
                  show-word-limit
                />
              </el-form-item>

              <el-form-item label="发生日期">
                <el-date-picker
                  v-model="createForm.occurredAt"
                  type="date"
                  placeholder="选择发生日期"
                  value-format="YYYY-MM-DDTHH:mm:ss[Z]"
                  format="YYYY-MM-DD"
                  style="width: 100%;"
                />
                <div style="margin-top:6px;">
                  <el-button size="small" @click="createForm.occurredAt = nowIso()">
                    使用今天
                  </el-button>
                </div>
              </el-form-item>

              <el-form-item label="凭证">
                <el-upload
                  :auto-upload="true"
                  :show-file-list="false"
                  :http-request="uploadReceipt"
                >
                  <el-button :loading="uploading">上传图片</el-button>
                </el-upload>
                <div v-if="createForm.receiptFileId" style="margin-top:6px;">
                  <el-tag type="info">fileId: {{ createForm.receiptFileId }}</el-tag>
                  <el-button
                    size="small"
                    type="primary"
                    link
                    @click="downloadFile(createForm.receiptFileId)"
                  >
                    下载
                  </el-button>
                  <el-button
                    size="small"
                    type="danger"
                    link
                    @click="createForm.receiptFileId = null"
                  >
                    移除
                  </el-button>
                </div>
              </el-form-item>

              <el-form-item>
                <el-button
                  type="primary"
                  :loading="creating"
                  @click="createExpense"
                >
                  新增记录
                </el-button>
              </el-form-item>
            </el-form>

            <el-divider />

            <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:10px;">
              <div style="font-weight:600; font-size:15px; color:#111827;">月度预算概览</div>
              <el-button size="small" type="primary" plain @click="openAddBudget">新增预算</el-button>
            </div>
            <div v-if="budgetSummary.length === 0" style="color:#999; text-align:center; padding:16px 0;">
              暂无预算设置
            </div>
            <div v-else class="budget-cards">
              <div
                v-for="b in budgetSummary"
                :key="b.category"
                :class="['budget-card', b.overBudget ? 'budget-card--over' : '']"
              >
                <div class="budget-card__header">
                  <span class="budget-card__category">{{ b.category }}</span>
                  <el-button
                    size="small"
                    type="primary"
                    link
                    @click="openEditBudget(b)"
                  >
                    调整
                  </el-button>
                </div>
                <div class="budget-card__bar-wrap">
                  <div class="budget-card__bar">
                    <div
                      :class="['budget-card__bar-fill', b.overBudget ? 'budget-card__bar-fill--over' : '']"
                      :style="{ width: barWidth(b) + '%' }"
                    ></div>
                  </div>
                </div>
                <div class="budget-card__row">
                  <span class="budget-card__label">已花</span>
                  <span :class="['budget-card__value', b.overBudget ? 'budget-card__value--over' : '']">
                    {{ fmtMoney(b.spent) }}
                  </span>
                </div>
                <div class="budget-card__row">
                  <span class="budget-card__label">预算</span>
                  <span class="budget-card__value">{{ fmtMoney(b.budgetLimit) }}</span>
                </div>
                <div class="budget-card__row">
                  <span class="budget-card__label">剩余</span>
                  <span :class="['budget-card__value', b.overBudget ? 'budget-card__value--over' : '']">
                    {{ fmtMoney(b.remaining) }}
                  </span>
                </div>
                <div v-if="b.overBudget" class="budget-card__alert">
                  <el-tag type="danger" effect="dark" size="small" round>已超支</el-tag>
                </div>
              </div>
            </div>
          </div>

          <div class="panel">
            <el-form :inline="true" :model="filters" class="filter-form">
              <el-form-item label="开始日期">
                <el-date-picker
                  v-model="filters.from"
                  type="date"
                  placeholder="开始日期"
                  value-format="YYYY-MM-DDTHH:mm:ss[Z]"
                  format="YYYY-MM-DD"
                  class="filter-date-picker"
                />
              </el-form-item>

              <el-form-item label="结束日期">
                <el-date-picker
                  v-model="filters.to"
                  type="date"
                  placeholder="结束日期"
                  value-format="YYYY-MM-DDTHH:mm:ss[Z]"
                  format="YYYY-MM-DD"
                  class="filter-date-picker"
                />
              </el-form-item>

              <el-form-item label="类型">
                <el-select
                  v-model="filters.type"
                  clearable
                  class="filter-select"
                  placeholder="全部类型"
                >
                  <el-option label="收入" value="income" />
                  <el-option label="支出" value="expense" />
                </el-select>
              </el-form-item>

              <el-form-item label="分类">
                <el-select
                  v-model="filters.category"
                  clearable
                  class="filter-select"
                  placeholder="全部分类"
                >
                  <el-option
                    v-for="c in categories"
                    :key="c"
                    :label="c"
                    :value="c"
                  />
                </el-select>
              </el-form-item>

              <el-form-item label="关键字">
                <el-input
                  v-model="filters.keyword"
                  placeholder="备注包含"
                  class="filter-input"
                />
              </el-form-item>

              <el-form-item>
                <el-button @click="fetchExpenses">查询</el-button>
              </el-form-item>
            </el-form>

            <el-table :data="items" v-loading="loadingList">
              <el-table-column prop="id" label="ID" width="90" />
              <el-table-column label="类型" width="90">
                <template #default="{ row }">
                  {{ row.type === 'income' ? '收入' : row.type === 'expense' ? '支出' : '-' }}
                </template>
              </el-table-column>
              <el-table-column prop="category" label="分类" width="100" />
              <el-table-column label="金额" width="110">
                <template #default="{ row }">
                  {{ fmtMoney(row.amount) }}
                </template>
              </el-table-column>
              <el-table-column prop="description" label="备注" min-width="160" />
              <el-table-column label="发生日期" min-width="140">
                <template #default="{ row }">
                  {{ formatDateFromSeconds(row.occurredAt) }}
                </template>
              </el-table-column>
              <el-table-column label="凭证" width="170">
                <template #default="{ row }">
                  <template v-if="row.receiptFileId">
                  <el-button
                    size="small"
                    type="primary"
                      link
                      @click="previewReceipt(row.receiptFileId)"
                    >
                      预览
                    </el-button>
                    <el-button
                      size="small"
                      type="success"
                    link
                    @click="downloadFile(row.receiptFileId)"
                  >
                    下载
                  </el-button>
                  </template>
                  <el-text v-else type="info">无</el-text>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="120">
                <template #default="{ row }">
                  <el-button
                    size="small"
                    type="danger"
                    link
                    @click="confirmDelete(row.id)"
                  >
                    删除
                  </el-button>
                </template>
              </el-table-column>
            </el-table>

            <div
              style="display:flex; justify-content:space-between; align-items:center; margin-top: 10px;"
            >
              <el-text type="info">共 {{ total }} 条</el-text>
              <el-pagination
                background
                layout="prev, pager, next"
                :page-size="pageSize"
                :total="total"
                v-model:current-page="page"
                @current-change="fetchExpenses"
              />
            </div>

            <el-divider />

            <div class="charts">
              <div class="panel">
                <div
                  style="display:flex; justify-content:space-between; align-items:center; margin-bottom:8px;"
                >
                  <div style="display:flex; align-items:center; gap:8px;">
                    <el-text>分类占比</el-text>
                    <el-select
                      v-model="pieType"
                      size="small"
                      style="width: 120px;"
                      @change="fetchCharts"
                    >
                      <el-option label="支出" value="expense" />
                      <el-option label="收入" value="income" />
                    </el-select>
                  </div>
                  <el-button size="small" @click="fetchCharts">刷新图表</el-button>
                </div>
                <div ref="pieEl" class="chartBox"></div>
              </div>

              <div class="panel">
                <div
                  style="display:flex; justify-content:space-between; align-items:center; margin-bottom:8px;"
                >
                  <el-text>收支趋势</el-text>
                  <el-select
                    v-model="trendGranularity"
                    size="small"
                    style="width: 120px;"
                    @change="fetchCharts"
                  >
                    <el-option label="按日" value="day" />
                    <el-option label="按月" value="month" />
                  </el-select>
                </div>
                <div ref="lineEl" class="chartBox"></div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <el-dialog v-model="deleteDlg.open" title="确认删除" width="420px">
        <div>确定删除记录 ID={{ deleteDlg.id }} 吗？</div>
        <template #footer>
          <el-button @click="deleteDlg.open = false">取消</el-button>
          <el-button
            type="danger"
            :loading="deleteDlg.loading"
            @click="doDelete"
          >
            删除
          </el-button>
        </template>
      </el-dialog>

      <el-dialog v-model="previewDlg.open" title="凭证预览" width="520px">
        <div
          v-if="previewDlg.loading"
          style="display:flex;justify-content:center;align-items:center;height:320px;"
        >
          <el-spin />
        </div>
        <div v-else-if="previewDlg.url" style="text-align:center;">
          <img
            :src="previewDlg.url"
            alt="凭证预览"
            style="max-width:100%;max-height:380px;border-radius:8px;box-shadow:0 8px 30px rgba(0,0,0,0.15);"
          />
        </div>
        <div v-else style="text-align:center;color:#999;">暂无预览内容</div>
      </el-dialog>

      <el-dialog v-model="budgetDlg.open" :title="budgetDlg.isEdit ? '调整预算' : '新增预算'" width="420px">
        <el-form :model="budgetDlg" label-width="80px">
          <el-form-item label="分类">
            <el-select
              v-model="budgetDlg.category"
              :disabled="budgetDlg.isEdit"
              placeholder="选择分类"
              style="width: 100%;"
            >
              <el-option
                v-for="c in expenseCategories"
                :key="c"
                :label="c"
                :value="c"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="月度预算">
            <el-input-number
              v-model="budgetDlg.monthlyLimit"
              :min="1"
              :step="100"
              :precision="2"
              style="width: 100%;"
            />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="budgetDlg.open = false">取消</el-button>
          <el-button type="primary" :loading="budgetDlg.saving" @click="saveBudget">
            保存
          </el-button>
        </template>
      </el-dialog>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, nextTick } from "vue";
import { useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import * as echarts from "echarts";
import api from "@/api/client";
import { fmtMoney } from "@/utils/money";
import { nowIso, formatDateFromSeconds } from "@/utils/date";

const router = useRouter();

const user = ref(null);
const categories = ["餐饮", "交通", "住房", "工资", "奖金", "其他"];
const expenseCategories = ["餐饮", "交通", "住房", "娱乐", "其他"];

const creating = ref(false);
const uploading = ref(false);
const loadingList = ref(false);

const createForm = reactive({
  amount: 10.0,
  type: "expense",
  category: "餐饮",
  description: "",
  occurredAt: "",
  receiptFileId: null,
});

const filters = reactive({
  from: "",
  to: "",
  type: "",
  category: "",
  keyword: "",
});

const items = ref([]);
const total = ref(0);
const page = ref(1);
const pageSize = ref(10);

const deleteDlg = reactive({ open: false, id: null, loading: false });

const pieEl = ref(null);
const lineEl = ref(null);
let pieChart = null;
let lineChart = null;
const trendGranularity = ref("day");
const pieType = ref("expense");
const previewDlg = reactive({ open: false, loading: false, url: "" });

const budgetSummary = ref([]);
const budgetList = ref([]);
const budgetDlg = reactive({
  open: false,
  isEdit: false,
  editId: null,
  category: "",
  monthlyLimit: 1000,
  saving: false,
});

function barWidth(b) {
  if (!b.budgetLimit || Number(b.budgetLimit) === 0) return 0;
  const pct = (Number(b.spent) / Number(b.budgetLimit)) * 100;
  return Math.min(pct, 100);
}

function openAddBudget() {
  budgetDlg.isEdit = false;
  budgetDlg.editId = null;
  budgetDlg.category = "";
  budgetDlg.monthlyLimit = 1000;
  budgetDlg.open = true;
}

function openEditBudget(b) {
  const match = budgetList.value.find((x) => x.category === b.category);
  budgetDlg.isEdit = true;
  budgetDlg.editId = match ? match.id : null;
  budgetDlg.category = b.category;
  budgetDlg.monthlyLimit = Number(b.budgetLimit) || 1000;
  budgetDlg.open = true;
}

async function saveBudget() {
  if (!budgetDlg.category) {
    ElMessage.warning("请选择分类");
    return;
  }
  if (!budgetDlg.monthlyLimit || budgetDlg.monthlyLimit <= 0) {
    ElMessage.warning("请输入有效的预算金额");
    return;
  }
  budgetDlg.saving = true;
  try {
    const payload = {
      category: budgetDlg.category,
      monthlyLimit: budgetDlg.monthlyLimit,
    };
    if (budgetDlg.isEdit && budgetDlg.editId) {
      await api.put(`/budgets/${budgetDlg.editId}`, payload);
    } else {
      await api.post("/budgets", payload);
    }
    ElMessage.success(budgetDlg.isEdit ? "预算已更新" : "预算已新增");
    budgetDlg.open = false;
    await fetchBudgetSummary();
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || "保存失败");
  } finally {
    budgetDlg.saving = false;
  }
}

async function fetchBudgets() {
  try {
    const r = await api.get("/budgets");
    const data = r.data?.data ?? r.data;
    budgetList.value = Array.isArray(data) ? data : [];
  } catch {
    budgetList.value = [];
  }
}

async function fetchBudgetSummary() {
  try {
    const r = await api.get("/charts/budget-summary");
    const data = r.data?.data ?? r.data;
    budgetSummary.value = data?.items || [];
  } catch {
    budgetSummary.value = [];
  }
}

async function loadStatus() {
  const r = await api.get("/auth/status");
  user.value = r.data?.user || null;
  if (!r.data?.loggedIn) {
    router.push("/login");
  }
}

async function logout() {
  await api.post("/auth/logout");
  router.push("/login");
}

async function uploadReceipt(option) {
  uploading.value = true;
  try {
    const fd = new FormData();
    fd.append("file", option.file);
    const r = await api.post("/upload", fd, {
      headers: { "Content-Type": "multipart/form-data" },
    });
    const data = r.data?.data || r.data;
    createForm.receiptFileId = data.fileId;
    ElMessage.success("上传成功");
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || "上传失败");
  } finally {
    uploading.value = false;
  }
}

async function createExpense() {
  creating.value = true;
  try {
    const payload = {
      amount: createForm.amount,
      type: createForm.type,
      category: createForm.category,
      description: createForm.description,
      occurredAt: createForm.occurredAt || null,
      receiptFileId: createForm.receiptFileId,
    };
    await api.post("/expenses", payload);
    ElMessage.success("已新增");
    await refreshAll();
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || "新增失败");
  } finally {
    creating.value = false;
  }
}

async function fetchExpenses() {
  loadingList.value = true;
  try {
    const r = await api.get("/expenses", {
      params: {
        from: filters.from || undefined,
        to: filters.to || undefined,
        type: filters.type || undefined,
        category: filters.category || undefined,
        keyword: filters.keyword || undefined,
        page: page.value,
        pageSize: pageSize.value,
        sortBy: "occurredAt",
        order: "desc",
      },
    });
    const pr = r.data?.data ?? r.data;
    const data = pr?.data ?? pr;
    const pageRes = data?.items ? data : pr;
    items.value = pageRes.items || [];
    total.value = pageRes.total ?? 0;
    await fetchCharts();
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || "查询失败");
  } finally {
    loadingList.value = false;
  }
}

function confirmDelete(id) {
  deleteDlg.id = id;
  deleteDlg.open = true;
}

async function doDelete() {
  if (!deleteDlg.id) return;
  deleteDlg.loading = true;
  const deleteId = deleteDlg.id;
  try {
    const response = await api.delete(`/expenses/${deleteId}`);
    if (response.status >= 200 && response.status < 300) {
      ElMessage.success("已删除");
      deleteDlg.open = false;
      deleteDlg.id = null;
      const currentPage = page.value;
      const currentTotal = total.value;
      if (currentTotal > 0 && (currentPage - 1) * pageSize.value >= currentTotal - 1) {
        page.value = Math.max(1, currentPage - 1);
      }
      await refreshAll();
    } else {
      throw new Error("删除失败：服务器返回异常状态");
    }
  } catch (e) {
    console.error("删除失败:", e);
    const errorMsg = e?.response?.data?.message || e?.message || "删除失败";
    ElMessage.error(errorMsg);
  } finally {
    deleteDlg.loading = false;
  }
}

function downloadFile(fileId) {
  window.open(`/api/files/${fileId}/download`, "_blank");
}

async function previewReceipt(fileId) {
  previewDlg.open = true;
  previewDlg.loading = true;
  if (previewDlg.url) {
    URL.revokeObjectURL(previewDlg.url);
    previewDlg.url = "";
  }
  try {
    const resp = await api.get(`/files/${fileId}/download`, {
      responseType: "blob",
    });
    const blob = resp.data;
    const url = URL.createObjectURL(blob);
    previewDlg.url = url;
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || "预览失败");
    previewDlg.open = false;
  } finally {
    previewDlg.loading = false;
  }
}

async function fetchCharts() {
  await nextTick();
  if (!pieChart && pieEl.value) pieChart = echarts.init(pieEl.value);
  if (!lineChart && lineEl.value) lineChart = echarts.init(lineEl.value);

  const params = {
    from: filters.from || undefined,
    to: filters.to || undefined,
    category: filters.category || undefined,
  };

  try {
    const pieR = await api.get("/charts/categories", {
      params: { type: pieType.value, topN: 8, ...params },
    });
    const pieData = pieR.data?.data ?? pieR.data;
    const list = pieData?.items || [];
    const data = list.map((x) => ({
      name: x.category,
      value: Number(x.amount || 0),
    }));
    pieChart.setOption({
      tooltip: { trigger: "item" },
      legend: { top: 0 },
      series: [{ type: "pie", radius: ["35%", "70%"], data }],
    });
  } catch {
    pieChart.setOption({
      title: { text: "图表加载失败", left: "center", top: "middle" },
    });
  }

  try {
    const lineR = await api.get("/charts/trend", {
      params: { granularity: trendGranularity.value, ...params },
    });
    const tr = lineR.data?.data ?? lineR.data;
    const points = tr?.points || [];
    let income = [];
    let expense = [];
    (tr?.series || []).forEach((s) => {
      if (s.name === "income") income = s.data || [];
      if (s.name === "expense") expense = s.data || [];
    });
    lineChart.setOption({
      tooltip: { trigger: "axis" },
      legend: { top: 0 },
      xAxis: { type: "category", data: points },
      yAxis: { type: "value" },
      series: [
        { name: "收入", type: "line", data: income.map(Number) },
        { name: "支出", type: "line", data: expense.map(Number) },
      ],
    });
  } catch {
    lineChart.setOption({
      title: { text: "图表加载失败", left: "center", top: "middle" },
    });
  }
}

async function refreshAll() {
  await fetchExpenses();
  await fetchCharts();
  await fetchBudgets();
  await fetchBudgetSummary();
}

onMounted(async () => {
  await loadStatus();
  await refreshAll();
  window.addEventListener("resize", () => {
    if (pieChart) pieChart.resize();
    if (lineChart) lineChart.resize();
  });
});
</script>

<style scoped>
.filter-form {
  margin-bottom: 10px;
}

.filter-date-picker {
  width: 220px;
}

.filter-select {
  width: 140px;
}

.filter-input {
  width: 160px;
}

.budget-cards {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}

.budget-card {
  border: 1px solid rgba(148, 163, 184, 0.4);
  border-radius: 10px;
  padding: 12px;
  background: rgba(255, 255, 255, 0.86);
  transition: border-color 0.25s, box-shadow 0.25s;
}

.budget-card:hover {
  box-shadow: 0 4px 16px rgba(15, 23, 42, 0.08);
}

.budget-card--over {
  border-color: #f56c6c;
  background: rgba(254, 240, 240, 0.92);
  box-shadow: 0 0 0 1px #f56c6c, 0 4px 16px rgba(245, 108, 108, 0.15);
}

.budget-card__header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.budget-card__category {
  font-weight: 600;
  font-size: 14px;
  color: #111827;
}

.budget-card--over .budget-card__category {
  color: #f56c6c;
}

.budget-card__bar-wrap {
  margin-bottom: 8px;
}

.budget-card__bar {
  height: 6px;
  border-radius: 3px;
  background: #e5e7eb;
  overflow: hidden;
}

.budget-card__bar-fill {
  height: 100%;
  border-radius: 3px;
  background: linear-gradient(90deg, #409eff, #67c23a);
  transition: width 0.4s ease;
}

.budget-card__bar-fill--over {
  background: linear-gradient(90deg, #f56c6c, #e6a23c);
}

.budget-card__row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 4px;
}

.budget-card__label {
  font-size: 12px;
  color: #6b7280;
}

.budget-card__value {
  font-size: 13px;
  font-weight: 500;
  color: #1f2933;
}

.budget-card__value--over {
  color: #f56c6c;
  font-weight: 600;
}

.budget-card__alert {
  margin-top: 8px;
  text-align: center;
  animation: pulse 1.5s ease-in-out infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.6; }
}

@media (max-width: 768px) {
  .filter-date-picker,
  .filter-select,
  .filter-input {
    width: 100% !important;
  }

  .budget-cards {
    grid-template-columns: 1fr;
  }
}
</style>
