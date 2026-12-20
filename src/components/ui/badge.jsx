import { cn } from "../../lib/utils";

const VARIANTS = {
  neutral: "bg-slate-100 text-slate-700 border-slate-200/70",
  brand: "bg-brand-50 text-brand-700 border-brand-200/60",
  success: "bg-emerald-50 text-emerald-700 border-emerald-200/60",
  warning: "bg-amber-50 text-amber-700 border-amber-200/60",
  danger: "bg-red-50 text-red-700 border-red-200/60",
  outline: "bg-white text-slate-600 border-slate-200",
};

export function Badge({ className, variant = "neutral", children, ...props }) {
  return (
    <span
      className={cn(
        "inline-flex items-center gap-1 rounded-md border px-2 py-0.5 text-[11px] font-medium leading-4 whitespace-nowrap",
        VARIANTS[variant] || VARIANTS.neutral,
        className
      )}
      {...props}
    >
      {children}
    </span>
  );
}
