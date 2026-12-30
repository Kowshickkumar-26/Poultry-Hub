const cleanUrl = (value, fallback) => {
  const raw = typeof value === "string" && value.trim() ? value : fallback;
  return raw.trim().replace(/\/+$/, "");
};

export const AUTH_SERVICE_URL = cleanUrl(
  import.meta.env.VITE_AUTH_API_URL,
  "http://localhost:8081"
);

export const OPERATIONS_SERVICE_URL = cleanUrl(
  import.meta.env.VITE_OPERATIONS_API_URL,
  "http://localhost:8082"
);

export const AI_SERVICE_URL = cleanUrl(
  import.meta.env.VITE_AI_API_URL,
  "http://localhost:8083"
);

export function resolveServiceBaseUrl(requestPath = "") {
  const path = requestPath.startsWith("/") ? requestPath : `/${requestPath}`;
  if (
    path.startsWith("/api/auth") ||
    path.startsWith("/api/users") ||
    path.startsWith("/api/farmers")
  ) {
    return AUTH_SERVICE_URL;
  }
  if (path.startsWith("/api/ai")) {
    return AI_SERVICE_URL;
  }
  return OPERATIONS_SERVICE_URL;
}

export default OPERATIONS_SERVICE_URL;
