import { api } from "@/lib/api";

export async function getNotifications() {
  const response = await api.get("/api/notifications");
  return response.data;
}

export async function markNotificationAsRead(id) {
  await api.put(`/api/notifications/${id}/read`, {});
}

export async function markAllNotificationsAsRead() {
  await api.put("/api/notifications/read-all", {});
}
