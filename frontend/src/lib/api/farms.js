import { api } from "@/lib/api";

export async function createMyFarm(data) {
  const response = await api.post("/api/farms/my-farm", data);
  return response.data;
}

export async function getMyFarm() {
  const response = await api.get("/api/farms/me");
  return response.data;
}

export async function updateMyFarm(data) {
  const response = await api.put("/api/farms/me", data);
  return response.data;
}

export async function getFarmById(id) {
  const response = await api.get(`/api/farms/${id}`);
  return response.data;
}

export async function getAllFarms() {
  const response = await api.get("/api/farms");
  return response.data;
}
