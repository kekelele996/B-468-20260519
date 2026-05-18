import { createRouter, createWebHistory } from "vue-router";
import LoginView from "@/views/LoginView.vue";
import DashboardView from "@/views/DashboardView.vue";
import api from "@/api/client";

export const routes = [
  { path: "/login", name: "login", component: LoginView },
  { path: "/dashboard", name: "dashboard", component: DashboardView },
  { path: "/", redirect: "/login" },
];

export async function createAuthGuard(router) {
  router.beforeEach(async (to, from, next) => {
    if (to.name === "login") {
      return next();
    }
    try {
      const res = await api.get("/auth/status");
      if (res.data && res.data.loggedIn) {
        return next();
      }
    } catch {
      // ignore
    }
    next({ name: "login" });
  });
}

const router = createRouter({
  history: createWebHistory(),
  routes,
});

export default router;

