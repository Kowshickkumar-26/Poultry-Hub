import { api } from "@/lib/api";

export async function getCurrentUserProfile() {
  const response = await api.get("/api/users/me");
  return response.data;
}
