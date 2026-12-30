import { api } from "@/lib/api";

// Every function here maps 1:1 to a backend endpoint. Components never
// call `api.get(...)` directly for batches -- they call these, so the
// URL/shape only needs to be correct in one place.

export async function createBatch(data) {
  const response = await api.post("/api/batches", data);
  return response.data;
}

export async function getActiveBatch() {
  const response = await api.get("/api/batches/active");
  return response.data;
}

export async function getBatchHistory() {
  const response = await api.get("/api/batches/history");
  return response.data;
}

export async function getBatchById(id) {
  const response = await api.get(`/api/batches/${id}`);
  return response.data;
}

export async function endBatch(id) {
  const response = await api.put(`/api/batches/${id}/end`, {});
  return response.data;
}

export async function getActiveBatches() {
  const response = await api.get("/api/batches/all-active");
  return response.data;
}

export async function getCompletedBatches() {
  const response = await api.get("/api/batches/all-completed");
  return response.data;
}

export async function downloadBatchClosingReport(batchId, batchCode) {
  try {
    const response = await api.get(`/api/batches/${batchId}/closing-report`, {
      responseType: "blob",
    });

    // Check if the response was actually JSON error returned with blob type
    if (response.data && (response.data).type === "application/json") {
      const text = await (response.data).text();
      let errorMsg = "Failed to generate Batch Report PDF.";
      try {
        const json = JSON.parse(text);
        errorMsg = json.message || json.error || errorMsg;
      } catch {
        // use fallback
      }
      throw new Error(errorMsg);
    }

    // Extract filename from content-disposition header if available
    let filename = batchCode ? `Batch-${batchCode}-Report.pdf` : `Batch-${batchId}-Report.pdf`;
    const disposition = response.headers["content-disposition"];
    if (disposition) {
      const filenameMatch = disposition.match(/filename="?([^";]+)"?/);
      if (filenameMatch && filenameMatch[1]) {
        filename = filenameMatch[1].trim();
      }
    }

    // Trigger browser download via object URL
    const blob = new Blob([response.data], { type: "application/pdf" });
    const url = window.URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.setAttribute("download", filename);
    document.body.appendChild(link);
    link.click();
    link.remove();
    window.URL.revokeObjectURL(url);
  } catch (err) {
    if (err && typeof err === "object" && "response" in err) {
      const res = err.response;
      if (res?.data instanceof Blob) {
        let parsedMessage = null;
        try {
          const text = await res.data.text();
          const json = JSON.parse(text);
          parsedMessage = json.message || json.error || "Failed to generate Batch Report PDF.";
        } catch {
          // ignore JSON parse errors and rethrow original error
        }
        if (parsedMessage) {
          throw new Error(parsedMessage, { cause: err });
        }
      }
    }
    throw err;
  }
}

