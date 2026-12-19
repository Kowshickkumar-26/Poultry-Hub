import { api } from "@/lib/api";

export async function getMyFarmerProfile() {
  const response = await api.get("/api/farmers/me");
  return response.data;
}

export async function updateMyFarmerProfile(data) {
  const response = await api.put("/api/farmers/me", data);
  return response.data;
}

export async function getAllFarmers() {
  const response = await api.get("/api/farmers");
  return response.data;
}

export async function getFarmerById(id) {
  const response = await api.get(`/api/farmers/${id}`);
  return response.data;
}
