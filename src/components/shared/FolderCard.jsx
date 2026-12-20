import { Folder, MoreVertical, Pencil, Trash2, FileText } from "lucide-react";
import { useState, useRef, useEffect } from "react";
import { cn, formatRelativeDate } from "../../lib/utils";

export function FolderCard({
  folder,
  fileCount = 0,
  role = "student",
  onOpen,
  onRename,
  onDelete,
  className,
}) {
  const [menuOpen, setMenuOpen] = useState(false);
  const menuRef = useRef(null);

  useEffect(() => {
    if (!menuOpen) return;
    const handleOutside = (e) => {
      if (menuRef.current && !menuRef.current.contains(e.target)) {
        setMenuOpen(false);
      }
    };
    document.addEventListener("mousedown", handleOutside);
    return () => document.removeEventListener("mousedown", handleOutside);
  }, [menuOpen]);

  return (
    <div
      onClick={() => onOpen?.(folder)}
      role="button"
      tabIndex={0}
      onKeyDown={(e) => {
        if (e.key === "Enter" || e.key === " ") {
          e.preventDefault();
          onOpen?.(folder);
        }
      }}
      className={cn(
        "group relative flex items-center justify-between gap-3 rounded-xl border border-slate-200/80 bg-white px-4 py-3.5 shadow-card transition-all duration-150 cursor-pointer hover:border-brand-300/80 hover:bg-slate-50/40 hover:shadow-hover",
        className
      )}
    >
      <div className="flex items-center gap-3 min-w-0">
        <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-brand-50 text-brand-600 border border-brand-100/70 transition-colors group-hover:bg-brand-100/80">
          <Folder className="h-5 w-5 fill-brand-100 stroke-brand-600 stroke-[1.75]" />
        </div>
        <div className="min-w-0">
          <p className="text-sm font-medium text-slate-900 truncate group-hover:text-brand-700 transition-colors">
            {folder.name}
          </p>
          <p className="mt-0.5 flex items-center gap-2 text-[11px] text-slate-500 tabular-nums">
            <span className="inline-flex items-center gap-1">
              <FileText className="h-3 w-3 text-slate-400" />
              {fileCount} {fileCount === 1 ? "file" : "files"}
            </span>
            <span className="text-slate-300">•</span>
            <span className="truncate">{formatRelativeDate(folder.updatedAt)}</span>
          </p>
        </div>
      </div>

      {/* Strict role check: only Faculty see folder management controls */}
      {role === "faculty" && (
        <div
          className="relative shrink-0"
          ref={menuRef}
          onClick={(e) => e.stopPropagation()}
        >
          <button
            type="button"
            onClick={() => setMenuOpen((prev) => !prev)}
            className="inline-flex h-7 w-7 items-center justify-center rounded-lg text-slate-400 transition-colors hover:bg-slate-100 hover:text-slate-700"
            aria-label="Folder options"
          >
            <MoreVertical className="h-4 w-4" />
          </button>
          {menuOpen && (
            <div className="absolute right-0 mt-1 w-40 rounded-xl border border-slate-200 bg-white py-1 shadow-modal z-20 animate-fade-in">
              <button
                type="button"
                onClick={() => {
                  setMenuOpen(false);
                  onRename?.(folder);
                }}
                className="flex w-full items-center gap-2 px-3 py-2 text-xs font-medium text-slate-700 hover:bg-slate-50"
              >
                <Pencil className="h-3.5 w-3.5 text-slate-400" />
                Rename folder
              </button>
              <button
                type="button"
                onClick={() => {
                  setMenuOpen(false);
                  onDelete?.(folder);
                }}
                className="flex w-full items-center gap-2 px-3 py-2 text-xs font-medium text-red-600 hover:bg-red-50"
              >
                <Trash2 className="h-3.5 w-3.5" />
                Delete folder
              </button>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
