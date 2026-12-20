import {
  Eye,
  Download,
  Heart,
  RefreshCw,
  Trash2,
} from "lucide-react";
import { FileTypeIcon } from "./FileTypeIcon";
import { Badge } from "../ui/badge";
import { formatFileSize, formatDate, cn } from "../../lib/utils";

export function FileGrid({
  files = [],
  role = "student",
  favorites = [],
  subjects = [],
  showSubjectBadge = false,
  onPreview,
  onDownload,
  onToggleFavorite,
  onReplace,
  onDelete,
}) {
  return (
    <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-3.5">
      {files.map((file) => {
        const isFav = favorites.includes(file.id);
        const subject = showSubjectBadge
          ? subjects.find((s) => s.id === file.subjectId)
          : null;

        return (
          <div
            key={file.id}
            onClick={() => onPreview?.(file)}
            role="button"
            tabIndex={0}
            onKeyDown={(e) => {
              if (e.key === "Enter" || e.key === " ") {
                e.preventDefault();
                onPreview?.(file);
              }
            }}
            className="group flex flex-col justify-between rounded-xl border border-slate-200/80 bg-white p-4 shadow-card transition-all duration-150 cursor-pointer hover:border-brand-300/80 hover:shadow-hover"
          >
            <div>
              <div className="flex items-start justify-between gap-2">
                <FileTypeIcon type={file.type} size="md" />
                <div
                  className="flex items-center gap-0.5"
                  onClick={(e) => e.stopPropagation()}
                >
                  {role === "student" ? (
                    <button
                      type="button"
                      onClick={() => onToggleFavorite?.(file.id)}
                      aria-label={isFav ? "Remove favorite" : "Add to favorites"}
                      className={cn(
                        "inline-flex h-7 w-7 items-center justify-center rounded-lg transition-colors",
                        isFav
                          ? "text-rose-500 bg-rose-50"
                          : "text-slate-400 hover:bg-slate-100 hover:text-rose-500"
                      )}
                    >
                      <Heart className={cn("h-3.5 w-3.5", isFav && "fill-current")} />
                    </button>
                  ) : (
                    <>
                      <button
                        type="button"
                        onClick={() => onReplace?.(file)}
                        aria-label="Replace file"
                        title="Replace file"
                        className="inline-flex h-7 w-7 items-center justify-center rounded-lg text-slate-400 transition-colors hover:bg-slate-100 hover:text-brand-600"
                      >
                        <RefreshCw className="h-3.5 w-3.5" />
                      </button>
                      <button
                        type="button"
                        onClick={() => onDelete?.(file)}
                        aria-label="Delete file"
                        title="Delete file"
                        className="inline-flex h-7 w-7 items-center justify-center rounded-lg text-slate-400 transition-colors hover:bg-red-50 hover:text-red-600"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    </>
                  )}
                </div>
              </div>

              <div className="mt-3.5">
                <p
                  className="text-sm font-medium text-slate-900 leading-snug line-clamp-2 break-words group-hover:text-brand-700 transition-colors"
                  title={file.name}
                >
                  {file.name}
                </p>
                <div className="mt-2 flex items-center flex-wrap gap-1.5">
                  <Badge variant="neutral" className="uppercase text-[10px]">
                    {file.type}
                  </Badge>
                  {subject && (
                    <Badge variant="outline" className="text-[10px]">
                      {subject.shortName}
                    </Badge>
                  )}
                </div>
              </div>
            </div>

            <div className="mt-4 pt-3 border-t border-slate-100">
              <div className="flex items-center justify-between text-[11px] text-slate-500 tabular-nums">
                <span>{formatFileSize(file.size)}</span>
                <span>{formatDate(file.uploadedAt)}</span>
              </div>
              <div
                className="mt-2.5 flex items-center justify-between gap-2"
                onClick={(e) => e.stopPropagation()}
              >
                <span className="text-[11px] text-slate-400 truncate">
                  {file.uploadedBy}
                </span>
                <div className="flex items-center gap-1 shrink-0">
                  <button
                    type="button"
                    onClick={() => onPreview?.(file)}
                    className="inline-flex h-7 w-7 items-center justify-center rounded-md text-slate-500 transition-colors hover:bg-slate-100 hover:text-slate-900"
                    title="Preview & Details"
                    aria-label="Preview file"
                  >
                    <Eye className="h-3.5 w-3.5" />
                  </button>
                  <button
                    type="button"
                    onClick={() => onDownload?.(file)}
                    className="inline-flex h-7 w-7 items-center justify-center rounded-md text-slate-500 transition-colors hover:bg-brand-50 hover:text-brand-600"
                    title="Download file"
                    aria-label="Download file"
                  >
                    <Download className="h-3.5 w-3.5" />
                  </button>
                </div>
              </div>
            </div>
          </div>
        );
      })}
    </div>
  );
}
