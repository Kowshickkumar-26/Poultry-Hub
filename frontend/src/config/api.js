const rawApiUrl = import.meta.env.VITE_API_URL;
const API_BASE_URL =
  typeof rawApiUrl === "string" ? rawApiUrl.trim().replace(/\/+$/, "") : "";

if (!API_BASE_URL) {
  throw new Error("VITE_API_URL environment variable is missing");
}

export default API_BASE_URL;
