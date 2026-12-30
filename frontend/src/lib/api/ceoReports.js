import { api } from "@/lib/api";

export async function getCeoMultiFarmReport(
  params
) {
  const response = await api.get("/api/ceo/reports/overview", {
    params: {
      farmId: params?.farmId,
      batchStatus: params?.batchStatus,
      startDate: params?.startDate,
      endDate: params?.endDate,
    },
  });
  return response.data;
}
