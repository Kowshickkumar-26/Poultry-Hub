import axios from "axios";
import { OPERATIONS_SERVICE_URL, resolveServiceBaseUrl } from "@/config/api";

export const api = axios.create({
  baseURL: OPERATIONS_SERVICE_URL,
  timeout: 30000,
  headers: {
    "Content-Type": "application/json",
  },
});

// Route each API call to the matching microservice and attach JWT automatically.
api.interceptors.request.use((config) => {
  config.baseURL = resolveServiceBaseUrl(config.url || "");

  const token = localStorage.getItem("token");
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }

  return config;
});

// Handle 401 Unauthorized responses (token expired / revoked)
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      const url = error.config?.url || "";
      const isAuthEndpoint = url.includes("/api/auth/login") || url.includes("/api/auth/register");
      if (!isAuthEndpoint) {
        localStorage.removeItem("token");
        localStorage.removeItem("user");
        if (window.location.pathname !== "/login" && window.location.pathname !== "/register") {
          window.location.href = "/login";
        }
      }
    }
    return Promise.reject(error);
  }
);
