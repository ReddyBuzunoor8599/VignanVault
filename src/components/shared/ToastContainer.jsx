import { CheckCircle2, Info, AlertCircle, X } from "lucide-react";
import { useApp } from "../../context/AppContext";
import { cn } from "../../lib/utils";

const VARIANTS = {
  success: { icon: CheckCircle2, iconColor: "text-emerald-600", border: "border-emerald-200/80" },
  info: { icon: Info, iconColor: "text-brand-600", border: "border-slate-200" },
  error: { icon: AlertCircle, iconColor: "text-red-600", border: "border-red-200/80" },
};

export function ToastContainer() {
  const { toasts, dismissToast } = useApp();
  if (!toasts.length) return null;

  return (
    <div className="fixed bottom-4 right-4 z-[60] flex flex-col gap-2 w-[calc(100vw-2rem)] max-w-sm pointer-events-none">
      {toasts.map((toast) => {
        const cfg = VARIANTS[toast.variant] || VARIANTS.info;
        const Icon = cfg.icon;
        return (
          <div
            key={toast.id}
            className={cn(
              "pointer-events-auto flex items-start gap-3 rounded-xl border bg-white p-3.5 shadow-modal animate-fade-in",
              cfg.border
            )}
          >
            <Icon className={cn("h-4 w-4 shrink-0 mt-0.5", cfg.iconColor)} />
            <div className="min-w-0 flex-1">
              <p className="text-xs font-semibold text-slate-900">{toast.title}</p>
              {toast.description && (
                <p className="mt-0.5 text-[11px] text-slate-500 leading-relaxed truncate">
                  {toast.description}
                </p>
              )}
            </div>
            <button
              type="button"
              onClick={() => dismissToast(toast.id)}
              className="rounded p-0.5 text-slate-400 hover:bg-slate-100 hover:text-slate-600"
              aria-label="Dismiss notification"
            >
              <X className="h-3.5 w-3.5" />
            </button>
          </div>
        );
      })}
    </div>
  );
}
