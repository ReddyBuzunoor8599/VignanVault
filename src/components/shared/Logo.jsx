import { Shield, BookOpen } from "lucide-react";
import { cn } from "../../lib/utils";

/**
 * Simple, recognizable VignanVault logo combining a vault shield and academic book motif.
 */
export function Logo({ size = "md", showSubtitle = false, inverted = false, className }) {
  const sizes = {
    sm: { box: "h-8 w-8 rounded-lg", shield: "h-5 w-5", book: "h-2.5 w-2.5", text: "text-base" },
    md: { box: "h-9 w-9 rounded-xl", shield: "h-5 w-5", book: "h-2.5 w-2.5", text: "text-[17px]" },
    lg: { box: "h-11 w-11 rounded-xl", shield: "h-6 w-6", book: "h-3 w-3", text: "text-xl" },
  };
  const s = sizes[size] || sizes.md;

  return (
    <div className={cn("inline-flex items-center gap-2.5 select-none", className)}>
      <div
        className={cn(
          "relative flex shrink-0 items-center justify-center shadow-sm",
          inverted
            ? "bg-white/15 border border-white/20 text-white"
            : "bg-brand-600 text-white",
          s.box
        )}
      >
        <Shield className={cn("stroke-[2]", s.shield)} />
        <BookOpen className={cn("absolute stroke-[2.5] text-white", s.book)} />
      </div>
      <div className="leading-none">
        <div
          className={cn(
            "font-semibold tracking-tight",
            inverted ? "text-white" : "text-slate-900",
            s.text
          )}
        >
          Vignan<span className={inverted ? "text-brand-200" : "text-brand-600"}>Vault</span>
        </div>
        {showSubtitle && (
          <p
            className={cn(
              "mt-1 text-[11px] font-medium tracking-wide",
              inverted ? "text-slate-300" : "text-slate-500"
            )}
          >
            Academic Repository
          </p>
        )}
      </div>
    </div>
  );
}
