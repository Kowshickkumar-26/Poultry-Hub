import { lazy, Suspense } from "react";
import { BrowserRouter, Routes, Route, Navigate } from "react-router-dom";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { AuthProvider } from "@/context/AuthContext";
import { ProtectedRoute } from "@/routes/ProtectedRoute";
import { Role } from "@/types/auth";
import LoginPage from "@/pages/Login";
import RegisterPage from "@/pages/Register";

const UnauthorizedPage = lazy(() => import("@/pages/Unauthorized"));
const DashboardPage = lazy(() => import("@/pages/Dashboard"));
const ProfilePage = lazy(() => import("@/pages/Profile"));

// Farmer Pages (code-split)
const FarmerFarmPage = lazy(() => import("@/pages/farmer/FarmPage"));
const FarmerBatchesPage = lazy(() => import("@/pages/farmer/BatchesPage"));
const FarmerDailyRecordsPage = lazy(() => import("@/pages/farmer/DailyRecordsPage"));
const FarmerFeedPage = lazy(() => import("@/pages/farmer/FeedPage"));
const FarmerVaccinesPage = lazy(() => import("@/pages/farmer/VaccinesPage"));
const FarmerSalesPage = lazy(() => import("@/pages/farmer/SalesPage"));
const FarmerExpensesPage = lazy(() => import("@/pages/farmer/ExpensesPage"));
const FarmerRemarksPage = lazy(() => import("@/pages/farmer/RemarksPage"));
const FarmerEndBatchPage = lazy(() => import("@/pages/farmer/EndBatchPage"));
const FarmerReportsPage = lazy(() => import("@/pages/farmer/ReportsPage"));
const FarmerHistoryPage = lazy(() => import("@/pages/farmer/HistoryPage"));
const FarmerAIAssistantPage = lazy(() => import("@/pages/farmer/AIAssistantPage"));
const FarmerProfilePage = lazy(() => import("@/pages/farmer/FarmerProfilePage"));

// CEO Pages (code-split)
const CEOFarmersPage = lazy(() => import("@/pages/ceo/FarmersPage"));
const CEOFarmsPage = lazy(() => import("@/pages/ceo/FarmsPage"));
const CEOActiveBatchesPage = lazy(() => import("@/pages/ceo/ActiveBatchesPage"));
const CEOCompletedBatchesPage = lazy(() => import("@/pages/ceo/CompletedBatchesPage"));
const CEOReportsPage = lazy(() => import("@/pages/ceo/ReportsPage"));
const CEOAIAssistantPage = lazy(() => import("@/pages/ceo/AIAssistantPage"));
const CEOProfilePage = lazy(() => import("@/pages/ceo/CEOProfilePage"));

function PageFallback() {
  return (
    <div className="flex min-h-screen items-center justify-center bg-gray-50">
      <div className="flex flex-col items-center gap-3">
        <div className="h-9 w-9 animate-spin rounded-full border-4 border-emerald-600 border-t-transparent" />
        <p className="text-sm font-medium text-slate-600">Loading...</p>
      </div>
    </div>
  );
}

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 60 * 1000,
      gcTime: 5 * 60 * 1000,
      refetchOnWindowFocus: false,
      retry: 1,
    },
  },
});

function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <BrowserRouter>
          <Suspense fallback={<PageFallback />}>
          <Routes>
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />
            <Route path="/unauthorized" element={<UnauthorizedPage />} />

            {/* General Protected Dashboard & Profile */}
            <Route
              path="/dashboard"
              element={
                <ProtectedRoute>
                  <DashboardPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/profile"
              element={
                <ProtectedRoute>
                  <ProfilePage />
                </ProtectedRoute>
              }
            />

            {/* Farmer Routes */}
            <Route
              path="/farmer/profile"
              element={
                <ProtectedRoute allowedRoles={[Role.FARMER, Role.CEO]}>
                  <FarmerProfilePage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/farmer/farm"
              element={
                <ProtectedRoute allowedRoles={[Role.FARMER, Role.CEO]}>
                  <FarmerFarmPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/farmer/batches"
              element={
                <ProtectedRoute allowedRoles={[Role.FARMER, Role.CEO]}>
                  <FarmerBatchesPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/farmer/daily-records"
              element={
                <ProtectedRoute allowedRoles={[Role.FARMER, Role.CEO]}>
                  <FarmerDailyRecordsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/farmer/feed"
              element={
                <ProtectedRoute allowedRoles={[Role.FARMER, Role.CEO]}>
                  <FarmerFeedPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/farmer/vaccines"
              element={
                <ProtectedRoute allowedRoles={[Role.FARMER, Role.CEO]}>
                  <FarmerVaccinesPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/farmer/sales"
              element={
                <ProtectedRoute allowedRoles={[Role.FARMER, Role.CEO]}>
                  <FarmerSalesPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/farmer/expenses"
              element={
                <ProtectedRoute allowedRoles={[Role.FARMER, Role.CEO]}>
                  <FarmerExpensesPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/farmer/remarks"
              element={
                <ProtectedRoute allowedRoles={[Role.FARMER, Role.CEO]}>
                  <FarmerRemarksPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/farmer/end-batch"
              element={
                <ProtectedRoute allowedRoles={[Role.FARMER, Role.CEO]}>
                  <FarmerEndBatchPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/farmer/reports"
              element={
                <ProtectedRoute allowedRoles={[Role.FARMER, Role.CEO]}>
                  <FarmerReportsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/farmer/history"
              element={
                <ProtectedRoute allowedRoles={[Role.FARMER, Role.CEO]}>
                  <FarmerHistoryPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/farmer/ai-assistant"
              element={
                <ProtectedRoute allowedRoles={[Role.FARMER, Role.CEO]}>
                  <FarmerAIAssistantPage />
                </ProtectedRoute>
              }
            />

            {/* CEO Routes */}
            <Route
              path="/ceo/profile"
              element={
                <ProtectedRoute allowedRoles={[Role.CEO]}>
                  <CEOProfilePage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/ceo/farmers"
              element={
                <ProtectedRoute allowedRoles={[Role.CEO]}>
                  <CEOFarmersPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/ceo/farms"
              element={
                <ProtectedRoute allowedRoles={[Role.CEO]}>
                  <CEOFarmsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/ceo/active-batches"
              element={
                <ProtectedRoute allowedRoles={[Role.CEO]}>
                  <CEOActiveBatchesPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/ceo/completed-batches"
              element={
                <ProtectedRoute allowedRoles={[Role.CEO]}>
                  <CEOCompletedBatchesPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/ceo/reports"
              element={
                <ProtectedRoute allowedRoles={[Role.CEO]}>
                  <CEOReportsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/ceo/ai-assistant"
              element={
                <ProtectedRoute allowedRoles={[Role.CEO]}>
                  <CEOAIAssistantPage />
                </ProtectedRoute>
              }
            />

            <Route path="/" element={<Navigate to="/dashboard" replace />} />
            <Route path="*" element={<Navigate to="/dashboard" replace />} />
          </Routes>
          </Suspense>
        </BrowserRouter>
      </AuthProvider>
    </QueryClientProvider>
  );
}

export default App;
