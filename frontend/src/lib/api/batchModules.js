import { api } from "@/lib/api";

// Feed
export async function getFeedLoads(batchId) {
  const res = await api.get(`/api/batches/${batchId}/feed-loads`);
  return res.data;
}
export async function addFeedLoad(
  batchId,
  data
) {
  const res = await api.post(`/api/batches/${batchId}/feed-loads`, data);
  return res.data;
}
export async function getFeedStock(batchId) {
  const res = await api.get(`/api/batches/${batchId}/feed-stock`);
  return res.data;
}

// Vaccines
export async function getVaccines(batchId) {
  const res = await api.get(`/api/batches/${batchId}/vaccines`);
  return res.data;
}
export async function addVaccine(
  batchId,
  data
) {
  const res = await api.post(`/api/batches/${batchId}/vaccines`, data);
  return res.data;
}

// Sales
export async function getSales(batchId) {
  const res = await api.get(`/api/batches/${batchId}/sales`);
  return res.data;
}
export async function addSale(batchId, data) {
  const res = await api.post(`/api/batches/${batchId}/sales`, data);
  return res.data;
}

// Expenses
export async function getExpenses(batchId) {
  const res = await api.get(`/api/batches/${batchId}/expenses`);
  return res.data;
}
export async function addExpense(
  batchId,
  data
) {
  const res = await api.post(`/api/batches/${batchId}/expenses`, data);
  return res.data;
}
// Named to match the backend concept directly: category-wise totals for
// the profitability breakdown. If your file currently has this as
// getExpenseTotals, either rename it to getExpenseBreakdown (matches
// ExpensesTab.tsx's import) or update that one import instead -- just
// make sure both sides use the same name.
export async function getExpenseBreakdown(
  batchId
) {
  const res = await api.get(
    `/api/batches/${batchId}/expenses/breakdown`
  );
  return res.data;
}

// Remarks
export async function getRemarks(batchId) {
  const res = await api.get(`/api/batches/${batchId}/remarks`);
  return res.data;
}
export async function addRemark(
  batchId,
  data
) {
  const res = await api.post(`/api/batches/${batchId}/remarks`, data);
  return res.data;
}
