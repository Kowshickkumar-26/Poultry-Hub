import { clsx } from "clsx"
import { twMerge } from "tailwind-merge"

export function cn(...inputs) {
  return twMerge(clsx(inputs))
}

/**
 * Extracts a user-facing error message from Axios or standard Error instances.
 */
export function getErrorMessage(err, fallback = "An unexpected error occurred.") {
  if (err && typeof err === "object" && "response" in err) {
    const status = err.response?.status;
    if (status === 502 || status === 503 || status === 504) {
      return "The backend service is temporarily unavailable or waking up. Please try again in a few moments.";
    }
    const apiMessage = err.response?.data?.message;
    if (typeof apiMessage === "string" && apiMessage.trim()) {
      return apiMessage;
    }
  }
  if (err instanceof Error && err.message) {
    return err.message;
  }
  return fallback;
}

/**
 * Returns today's date in YYYY-MM-DD format using the user's local timezone.
 */
export function getTodayLocalDate() {
  const d = new Date();
  const year = d.getFullYear();
  const month = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${year}-${month}-${day}`;
}
