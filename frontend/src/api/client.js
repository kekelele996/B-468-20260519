import axios from "axios";
import router from "@/router"; // you may adjust import based on how you export router

const api = axios.create({
  baseURL: "/api",
  withCredentials: true,
});

api.interceptors.response.use(
  (resp) => resp,
  (error) => {
    if (error?.response?.status === 401) {
      router.push("/login").catch(() => {});
    }
    return Promise.reject(error);
  }
);

export default api;

