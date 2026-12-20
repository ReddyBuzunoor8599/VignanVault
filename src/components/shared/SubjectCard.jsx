import { FileText, Clock, ArrowUpRight, FolderOpen } from "lucide-react";
import { SubjectIcon } from "./SubjectIcon";
import { Badge } from "../ui/badge";
import { cn, formatRelativeDate } from "../../lib/utils";

export function SubjectCard({
  subject,
  fileCount = 0,
  folderCount = 0,
  lastUpdated,
  onClick,
  actionSlot,
  showFaculty = true,
  className,
}) {
  return (
    <div
      onClick={onClick}
      role="button"
      tabIndex={0}
      onKeyDown={(e) => {
        if (e.key === "Enter" || e.key === " ") {
          e.preventDefault();
          onClick?.();
        }
      }}
      className={cn(
        "group relative flex flex-col justify-between rounded-xl border border-slate-200/80 bg-white p-5 shadow-card transition-all duration-150 cursor-pointer hover:border-brand-300/80 hover:shadow-hover hover:-translate-y-[1px]",
        className
      )}
    >
      <div>
        <div className="flex items-start justify-between gap-3">
          <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-slate-50 border border-slate-200/80 text-brand-600 transition-colors group-hover:bg-brand-50 group-hover:border-brand-200/70">
            <SubjectIcon name={subject.icon} className="h-5 w-5 stroke-[1.75]" />
          </div>
          <div className="flex items-center gap-1.5">
            <Badge variant={subject.type === "Lab" ? "brand" : "neutral"}>
              {subject.type}
            </Badge>
            <ArrowUpRight className="h-4 w-4 text-slate-300 transition-all group-hover:text-brand-600 group-hover:translate-x-0.5 group-hover:-translate-y-0.5" />
          </div>
        </div>

        <div className="mt-4">
          <div className="flex items-center gap-2 text-[11px] font-medium text-slate-500 uppercase tracking-wider">
            <span>{subject.code}</span>
            <span className="text-slate-300">•</span>
            <span>{subject.shortName}</span>
          </div>
          <h3 className="mt-1 text-[15px] font-semibold leading-snug text-slate-900 group-hover:text-brand-700 transition-colors">
            {subject.name}
          </h3>
          {showFaculty && (
            <p className="mt-1.5 text-xs text-slate-500 truncate">
              {subject.facultyName}
            </p>
          )}
        </div>
      </div>

      <div className="mt-5 pt-3.5 border-t border-slate-100 flex items-center justify-between gap-2 text-xs text-slate-500">
        <div className="flex items-center gap-3 tabular-nums">
          <span className="inline-flex items-center gap-1 font-medium text-slate-700">
            <FileText className="h-3.5 w-3.5 text-slate-400" />
            {fileCount} {fileCount === 1 ? "file" : "files"}
          </span>
          {folderCount > 0 && (
            <span className="inline-flex items-center gap-1">
              <FolderOpen className="h-3.5 w-3.5 text-slate-400" />
              {folderCount}
            </span>
          )}
        </div>
        {lastUpdated ? (
          <span className="inline-flex items-center gap-1 text-[11px] text-slate-400 truncate">
            <Clock className="h-3 w-3 shrink-0" />
            {formatRelativeDate(lastUpdated)}
          </span>
        ) : (
          <span className="text-[11px] text-slate-400">No uploads yet</span>
        )}
      </div>

      {actionSlot && (
        <div
          className="mt-3 pt-3 border-t border-slate-100"
          onClick={(e) => e.stopPropagation()}
        >
          {actionSlot}
        </div>
      )}
    </div>
  );
}
