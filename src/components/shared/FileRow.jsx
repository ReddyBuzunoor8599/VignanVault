import { Eye, Download, Heart, RefreshCw, Trash2 } from "lucide-react";
import { FileTypeIcon } from "./FileTypeIcon";
import { Badge } from "../ui/badge";
import { formatFileSize, formatDate, cn } from "../../lib/utils";

export function FileRow({
  file,
  role = "student",
  isFavorite = false,
  subjectName,
  onPreview,
  onDownload,
  onToggleFavorite,
  onReplace,
  onDelete,
}) {
  return (
    <tr
      onClick={() => onPreview?.(file)}
      className="group border-b border-slate-100 last:border-b-0 bg-white transition-colors hover:bg-slate-50/80 cursor-pointer"
    >
      <td className="px-4 py-3">
        <div className="flex items-center gap-3 min-w-0">
          <FileTypeIcon type={file.type} size="sm" />
          <div className="min-w-0">
            <div className="flex items-center gap-2">
              <p className="text-sm font-medium text-slate-900 truncate max-w-[200px] sm:max-w-[300px] lg:max-w-[380px] group-hover:text-brand-700 transition-colors">
                {file.name}
              </p>
            </div>
            <p className="mt-0.5 text-[11px] text-slate-500 truncate">
              {subjectName ? `${subjectName} • ` : ""}
              {file.topic || "Academic Resource"}
            </p>
          </div>
        </div>
      </td>
      <td className="hidden md:table-cell px-4 py-3 whitespace-nowrap">
        <Badge variant="neutral" className="uppercase text-[10px]">
          {file.type}
        </Badge>
      </td>
      <td className="hidden sm:table-cell px-4 py-3 text-xs text-slate-600 tabular-nums whitespace-nowrap">
        {formatFileSize(file.size)}
      </td>
      <td className="hidden lg:table-cell px-4 py-3 text-xs text-slate-500 whitespace-nowrap">
        {file.uploadedBy}
      </td>
      <td className="hidden md:table-cell px-4 py-3 text-xs text-slate-500 tabular-nums whitespace-nowrap">
        {formatDate(file.uploadedAt)}
      </td>
      <td
        className="px-4 py-3 text-right whitespace-nowrap"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="inline-flex items-center justify-end gap-1">
          <button
            type="button"
            onClick={() => onPreview?.(file)}
            title="Preview & Details"
            aria-label="Preview file"
            className="inline-flex h-7 w-7 items-center justify-center rounded-md text-slate-400 transition-colors hover:bg-slate-100 hover:text-slate-900"
          >
            <Eye className="h-3.5 w-3.5" />
          </button>
          <button
            type="button"
            onClick={() => onDownload?.(file)}
            title="Download file"
            aria-label="Download file"
            className="inline-flex h-7 w-7 items-center justify-center rounded-md text-slate-400 transition-colors hover:bg-brand-50 hover:text-brand-600"
          >
            <Download className="h-3.5 w-3.5" />
          </button>

          {role === "student" ? (
            <button
              type="button"
              onClick={() => onToggleFavorite?.(file.id)}
              title={isFavorite ? "Remove from Favorites" : "Add to Favorites"}
              aria-label={isFavorite ? "Remove from Favorites" : "Add to Favorites"}
              className={cn(
                "inline-flex h-7 w-7 items-center justify-center rounded-md transition-colors",
                isFavorite
                  ? "text-rose-500 bg-rose-50"
                  : "text-slate-400 hover:bg-slate-100 hover:text-rose-500"
              )}
            >
              <Heart className={cn("h-3.5 w-3.5", isFavorite && "fill-current")} />
            </button>
          ) : (
            <>
              <button
                type="button"
                onClick={() => onReplace?.(file)}
                title="Replace file"
                aria-label="Replace file"
                className="inline-flex h-7 w-7 items-center justify-center rounded-md text-slate-400 transition-colors hover:bg-slate-100 hover:text-brand-600"
              >
                <RefreshCw className="h-3.5 w-3.5" />
              </button>
              <button
                type="button"
                onClick={() => onDelete?.(file)}
                title="Delete file"
                aria-label="Delete file"
                className="inline-flex h-7 w-7 items-center justify-center rounded-md text-slate-400 transition-colors hover:bg-red-50 hover:text-red-600"
              >
                <Trash2 className="h-3.5 w-3.5" />
              </button>
            </>
          )}
        </div>
      </td>
    </tr>
  );
}
