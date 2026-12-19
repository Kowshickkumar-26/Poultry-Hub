import { api } from "@/lib/api";

export async function askAiAssistant(prompt) {
  const response = await api.post("/api/ai/query", { prompt });
  return response.data;
}

export async function sendChatMessage(data) {
  const response = await api.post("/api/ai/chat", data);
  return response.data;
}

export async function getConversations() {
  const response = await api.get("/api/ai/conversations");
  return response.data;
}

export async function getConversationHistory(conversationId) {
  const response = await api.get(`/api/ai/history/${conversationId}`);
  return response.data;
}

export async function deleteConversation(conversationId) {
  await api.delete(`/api/ai/history/${conversationId}`);
}
