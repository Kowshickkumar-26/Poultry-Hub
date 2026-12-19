import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { getActiveBatch } from "@/lib/api/batches";
import { getExpenses, getExpenseBreakdown, addExpense } from "@/lib/api/batchModules";
import { expenseSchema } from "@/lib/validation/batchModules";
import { getErrorMessage, getTodayLocalDate } from "@/lib/utils";
import { AppLayout } from "@/components/AppLayout";
import { Card } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { CheckCircle2, AlertCircle } from "lucide-react";

const EXPENSE_CATEGORIES = ["FEED", "MEDICINE", "LABOR", "TRANSPORT", "UTILITIES", "MISC"];

export default function FarmerExpensesPage() {
  const queryClient = useQueryClient();
  const [successMessage, setSuccessMessage] = useState(null);
  const todayStr = getTodayLocalDate();

  const { data: activeBatch } = useQuery({
    queryKey: ["activeBatch"],
    queryFn: getActiveBatch,
  });

  const { data: expenses = [] } = useQuery({
    queryKey: ["expenses", activeBatch?.id],
    queryFn: () => getExpenses(activeBatch.id),
    enabled: !!activeBatch,
  });

  const { data: breakdown = [] } = useQuery({
    queryKey: ["expenseBreakdown", activeBatch?.id],
    queryFn: () => getExpenseBreakdown(activeBatch.id),
    enabled: !!activeBatch,
  });

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(expenseSchema),
    defaultValues: {
      expenseDate: todayStr,
      category: "FEED",
      amount: undefined,
      description: "",
    },
  });

  const addExpenseMutation = useMutation({
    mutationFn: (values) =>
      addExpense(activeBatch.id, {
        expenseDate: values.expenseDate,
        category: values.category,
        amount: Number(values.amount),
        description: values.description?.trim() || undefined,
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["expenses", activeBatch?.id] });
      queryClient.invalidateQueries({ queryKey: ["expenseBreakdown", activeBatch?.id] });
      queryClient.invalidateQueries({ queryKey: ["activeBatch"] });
      setSuccessMessage("Expense successfully recorded!");
      setTimeout(() => setSuccessMessage(null), 5000);
      reset({
        expenseDate: todayStr,
        category: "FEED",
        amount: undefined,
        description: "",
      });
    },
  });

  function onSubmit(values) {
    setSuccessMessage(null);
    addExpenseMutation.mutate(values);
  }

  const totalExpenses = expenses.reduce((sum, item) => sum + item.amount, 0);
  const highestCategory = breakdown.reduce(
    (max, item) => (item.total > max.total ? item : max),
    breakdown[0] ?? { category: "MISC", total: 0 }
  );

  return (
    <AppLayout title="Expenses" breadcrumb={[{ label: "Expenses" }]}>
      <div className="space-y-6 p-6">
        {!activeBatch ? (
          <Card className="p-8 text-center">
            <h2 className="text-2xl font-bold text-gray-900">No active batch</h2>
            <p className="mt-2 text-gray-600">Create a batch to track running costs.</p>
          </Card>
        ) : (
          <>
            <div className="grid gap-4 md:grid-cols-3">
              <Card className="p-4">
                <p className="text-sm text-muted-foreground">Batch</p>
                <p className="mt-2 text-2xl font-bold">{activeBatch.batchCode}</p>
              </Card>
              <Card className="p-4">
                <p className="text-sm text-muted-foreground">Total spent</p>
                <p className="mt-2 text-2xl font-bold">₹{totalExpenses.toLocaleString()}</p>
              </Card>
              <Card className="p-4">
                <p className="text-sm text-muted-foreground">Largest category</p>
                <p className="mt-2 text-2xl font-bold">{highestCategory.category}</p>
              </Card>
            </div>

            {successMessage && (
              <div className="flex items-center gap-3 rounded-2xl bg-emerald-50 p-4 text-sm font-semibold text-emerald-800 border border-emerald-200">
                <CheckCircle2 size={20} className="text-emerald-600" />
                <span>{successMessage}</span>
              </div>
            )}

            {addExpenseMutation.isError && (
              <div className="flex items-center gap-3 rounded-2xl bg-rose-50 p-4 text-sm font-semibold text-rose-800 border border-rose-200">
                <AlertCircle size={20} className="text-rose-600" />
                <span>{getErrorMessage(addExpenseMutation.error, "Failed to record expense.")}</span>
              </div>
            )}

            <Card className="rounded-2xl border-slate-200 bg-white p-6 shadow-sm">
              <div className="border-b border-slate-100 pb-4">
                <h3 className="text-base font-bold text-slate-900">Record Batch Expense</h3>
                <p className="text-xs text-slate-500">Log feed, medicine, labor, transport, utilities, or miscellaneous expenses</p>
              </div>

              <form onSubmit={handleSubmit(onSubmit)} className="mt-5 space-y-4">
                <div className="grid gap-4 sm:grid-cols-4">
                  <div className="space-y-1.5">
                    <Label htmlFor="expenseDate" className="text-xs font-bold text-slate-700">
                      Expense Date <span className="text-rose-500">*</span>
                    </Label>
                    <Input id="expenseDate" type="date" className="rounded-xl" {...register("expenseDate")} />
                    {errors.expenseDate && <p className="text-xs text-rose-600">{errors.expenseDate.message}</p>}
                  </div>

                  <div className="space-y-1.5">
                    <Label htmlFor="category" className="text-xs font-bold text-slate-700">
                      Category <span className="text-rose-500">*</span>
                    </Label>
                    <select
                      id="category"
                      className="w-full rounded-xl border border-input bg-white px-3 py-2 text-sm shadow-xs focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-ring"
                      {...register("category")}
                    >
                      {EXPENSE_CATEGORIES.map((cat) => (
                        <option key={cat} value={cat}>
                          {cat}
                        </option>
                      ))}
                    </select>
                    {errors.category && <p className="text-xs text-rose-600">{errors.category.message}</p>}
                  </div>

                  <div className="space-y-1.5">
                    <Label htmlFor="amount" className="text-xs font-bold text-slate-700">
                      Amount (₹) <span className="text-rose-500">*</span>
                    </Label>
                    <Input
                      id="amount"
                      type="number"
                      step="0.01"
                      min="0"
                      placeholder="e.g. 2500"
                      className="rounded-xl"
                      {...register("amount", { valueAsNumber: true })}
                    />
                    {errors.amount && <p className="text-xs text-rose-600">{errors.amount.message}</p>}
                  </div>

                  <div className="space-y-1.5">
                    <Label htmlFor="description" className="text-xs font-bold text-slate-700">
                      Description (Optional)
                    </Label>
                    <Input
                      id="description"
                      type="text"
                      placeholder="e.g. Starter feed transport"
                      className="rounded-xl"
                      {...register("description")}
                    />
                  </div>
                </div>

                <div className="flex justify-end border-t border-slate-100 pt-4">
                  <Button
                    type="submit"
                    disabled={isSubmitting || addExpenseMutation.isPending}
                    className="rounded-xl bg-emerald-600 px-6 font-semibold text-white hover:bg-emerald-700 shadow-md"
                  >
                    {addExpenseMutation.isPending ? "Saving Expense..." : "+ Save Expense"}
                  </Button>
                </div>
              </form>
            </Card>

            <div className="grid gap-6 lg:grid-cols-2">
              <Card className="p-6">
                <h3 className="mb-4 text-lg font-semibold">Expense breakdown</h3>
                {breakdown.length === 0 ? (
                  <p className="text-muted-foreground">No cost data has been logged yet.</p>
                ) : (
                  <div className="space-y-3">
                    {breakdown.map((item) => (
                      <div key={item.category} className="flex items-center justify-between rounded-lg bg-slate-50 px-3 py-2">
                        <span>{item.category}</span>
                        <span className="font-semibold">₹{item.total.toLocaleString()}</span>
                      </div>
                    ))}
                  </div>
                )}
              </Card>

              <Card className="p-6">
                <h3 className="mb-4 text-lg font-semibold">Recent expenses</h3>
                {expenses.length === 0 ? (
                  <p className="text-muted-foreground">No expenses recorded yet.</p>
                ) : (
                  <div className="space-y-3">
                    {expenses.slice().reverse().map((item) => (
                      <div key={item.id} className="rounded-lg border p-3">
                        <div className="flex items-center justify-between">
                          <span className="font-medium">{item.category}</span>
                          <span className="font-semibold">₹{item.amount.toLocaleString()}</span>
                        </div>
                        <p className="mt-1 text-sm text-muted-foreground">{item.expenseDate}</p>
                        <p className="mt-1 text-sm">{item.description ?? "No description"}</p>
                      </div>
                    ))}
                  </div>
                )}
              </Card>
            </div>
          </>
        )}
      </div>
    </AppLayout>
  );
}
