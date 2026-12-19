import { api } from "@/lib/api";

export async function getDailyRecords(
  batchId
) {
  const response = await api.get(
    `/api/batches/${batchId}/daily-records`
  );

  return response.data;
}

export async function addDailyRecord(
  batchId,
  data
) {
  const response = await api.post(
    `/api/batches/${batchId}/daily-records`,
    data
  );

  return response.data;
}

export async function updateDailyRecord(
  batchId,
  dailyRecordId,
  data
) {
  const response = await api.put(
    `/api/batches/${batchId}/daily-records/${dailyRecordId}`,
    data
  );

  return response.data;
}

export async function deleteDailyRecord(
  batchId,
  dailyRecordId
) {
  await api.delete(`/api/batches/${batchId}/daily-records/${dailyRecordId}`);
}
