import { ChevronRight, Home } from "lucide-react";
import { cn } from "../../lib/utils";

export function Breadcrumbs({ items = [], className }) {
  return (
    <nav
      aria-label="Breadcrumb"
      className={cn(
        "flex items-center flex-wrap gap-1 text-xs font-medium text-slate-500",
        className
      )}
    >
      {items.map((item, idx) => {
        const isLast = idx === items.length - 1;
        return (
          <div key={`${item.label}-${idx}`} className="inline-flex items-center gap-1 min-w-0">
            {idx > 0 && (
              <ChevronRight className="h-3.5 w-3.5 shrink-0 text-slate-300" />
            )}
            {isLast ? (
              <span className="truncate font-semibold text-slate-900 max-w-[200px] sm:max-w-[280px]">
                {item.label}
              </span>
            ) : (
              <button
                type="button"
                onClick={item.onClick}
                className="inline-flex items-center gap-1 rounded-md px-1.5 py-0.5 text-slate-500 transition-colors hover:bg-slate-100 hover:text-slate-900 truncate max-w-[160px]"
              >
                {idx === 0 && item.showHomeIcon && (
                  <Home className="h-3.5 w-3.5 shrink-0" />
                )}
                <span className="truncate">{item.label}</span>
              </button>
            )}
          </div>
        );
      })}
    </nav>
  );
}
