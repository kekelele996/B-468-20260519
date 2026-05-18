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
          <!-- 左侧：录入表单 -->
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
          </div>

          <!-- 右侧：筛选 + 列表 + 图表 -->
          <div class="panel">
            <!-- 筛选区 -->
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

            <!-- 列表 -->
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

            <!-- 图表 -->
            <div class="charts">
              <!-- 分类占比图 -->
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

              <!-- 收支趋势图 -->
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

      <!-- 删除确认弹窗 -->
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

      <!-- 凭证预览弹窗 -->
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
const pieType = ref("expense"); // 'income' | 'expense'
const previewDlg = reactive({ open: false, loading: false, url: "" });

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
    // 列表查询成功后，同步刷新图表，保证展示数据一致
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
    // 检查响应状态
    if (response.status >= 200 && response.status < 300) {
      ElMessage.success("已删除");
      // 先关闭弹框
      deleteDlg.open = false;
      deleteDlg.id = null;
      // 删除成功后，如果当前页变成空页，回退一页
      const currentPage = page.value;
      const currentTotal = total.value;
      // 如果删除后总数减少，且当前页可能为空，则回退一页
      if (currentTotal > 0 && (currentPage - 1) * pageSize.value >= currentTotal - 1) {
        page.value = Math.max(1, currentPage - 1);
      }
      // 刷新列表和图表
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
  // 清理旧的 URL，避免内存泄漏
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

@media (max-width: 768px) {
  .filter-date-picker,
  .filter-select,
  .filter-input {
    width: 100% !important;
  }
}
</style>
