<template>
  <div class="page">
    <div class="card">
      <div class="topbar">
        <div class="title">个人收支管理</div>
        <el-tag type="info">Session 登录</el-tag>
      </div>
      <div class="content">
        <div class="panel" style="max-width: 420px; margin: 0 auto;">
          <el-form :model="form" label-width="92px">
            <el-form-item label="用户名">
              <el-input v-model="form.username" placeholder="admin" />
            </el-form-item>
            <el-form-item label="密码">
              <el-input
                v-model="form.password"
                type="password"
                show-password
                placeholder="123456"
              />
            </el-form-item>
            <el-form-item>
              <el-button
                type="primary"
                :loading="loading"
                @click="submit"
                style="width: 100%;"
              >
                登录
              </el-button>
            </el-form-item>
          </el-form>

          <el-alert v-if="error" :title="error" type="error" show-icon />
          <el-divider />
          <el-text type="info">测试账号：admin / 123456</el-text>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from "vue";
import { useRouter } from "vue-router";
import api from "@/api/client";

const router = useRouter();

const loading = ref(false);
const error = ref("");
const form = reactive({
  username: "admin",
  password: "123456",
});

async function submit() {
  error.value = "";
  loading.value = true;
  try {
    await api.post("/auth/login", {
      username: form.username,
      password: form.password,
    });
    router.push("/dashboard");
  } catch (e) {
    error.value = e?.response?.data?.message || "登录失败";
  } finally {
    loading.value = false;
  }
}
</script>

