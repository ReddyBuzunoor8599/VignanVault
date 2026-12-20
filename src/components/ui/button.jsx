import { forwardRef } from "react";
import { cn } from "../../lib/utils";

const VARIANTS = {
  primary:
    "bg-brand-600 text-white hover:bg-brand-700 shadow-sm border border-transparent active:scale-[0.99]",
  secondary:
    "bg-white text-slate-700 border border-slate-200 hover:bg-slate-50 hover:border-slate-300 shadow-sm",
  ghost:
    "bg-transparent text-slate-600 hover:bg-slate-100 hover:text-slate-900 border border-transparent",
  subtle:
    "bg-brand-50 text-brand-700 hover:bg-brand-100 border border-brand-100",
  danger:
    "bg-red-600 text-white hover:bg-red-700 shadow-sm border border-transparent",
  dangerOutline:
    "bg-white text-red-600 border border-red-200 hover:bg-red-50",
};

const SIZES = {
  xs: "h-7 px-2.5 text-xs rounded-md gap-1.5",
  sm: "h-8 px-3 text-xs font-medium rounded-lg gap-1.5",
  md: "h-9 px-3.5 text-sm font-medium rounded-lg gap-2",
  lg: "h-11 px-5 text-sm font-medium rounded-xl gap-2",
  icon: "h-8 w-8 rounded-lg p-0 justify-center",
  iconSm: "h-7 w-7 rounded-md p-0 justify-center",
};

export const Button = forwardRef(
  (
    {
      className,
      variant = "primary",
      size = "md",
      type = "button",
      disabled,
      children,
      ...props
    },
    ref
  ) => {
    return (
      <button
        ref={ref}
        type={type}
        disabled={disabled}
        className={cn(
          "inline-flex items-center justify-center whitespace-nowrap font-medium transition-all duration-150 disabled:pointer-events-none disabled:opacity-50 select-none",
          VARIANTS[variant] || VARIANTS.primary,
          SIZES[size] || SIZES.md,
          className
        )}
        {...props}
      >
        {children}
      </button>
    );
  }
);
Button.displayName = "Button";
