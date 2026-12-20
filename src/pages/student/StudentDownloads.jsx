import { useMemo } from "react";
import { Download, Trash2, Eye } from "lucide-react";
import { useApp } from "../../context/AppContext";
import { FileTypeIcon } from "../../components/shared/FileTypeIcon";
import { Button } from "../../components/ui/button";
import { Badge } from "../../components/ui/badge";
import { EmptyState } from "../../components/ui/empty-state";
import { formatFileSize, formatRelativeDate } from "../../lib/utils";
import { useNavigate } from "react-router-dom";

export function StudentDownloads() {
  const { downloads, files, subjects, openPreview, downloadFile, clearDownloads } =
    useApp();
  const navigate = useNavigate();

  const items = useMemo(
    () =>
      downloads
        .map((d) => ({ ...d, file: files.find((f) => f.id === d.fileId) }))
        .filter((d) => d.file),
    [downloads, files]
  );

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight text-slate-900">
            Downloads
          </h1>
          <p className="mt-1 text-sm text-slate-500">
            Your recently downloaded course materials.
          </p>
        </div>
        {items.length > 0 && (
          <Button variant="secondary" size="sm" onClick={clearDownloads}>
            <Trash2 className="h-3.5 w-3.5" />
            Clear History
          </Button>
        )}
      </div>

      {items.length === 0 ? (
        <EmptyState
          icon={Download}
          title="No downloads yet"
          description="Files you download from subjects or the explorer will appear here for quick re-access."
          action={
            <Button variant="primary" size="sm" onClick={() => navigate("/student/subjects")}>
              Browse Subjects
            </Button>
          }
        />
      ) : (
        <div className="rounded-xl border border-slate-200/80 bg-white shadow-card divide-y divide-slate-100 overflow-hidden">
          {items.map((item) => {
            const subj = subjects.find((s) => s.id === item.file.subjectId);
            return (
              <div
                key={item.id}
                className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 px-5 py-4 hover:bg-slate-50/70 transition-colors"
              >
                <div className="flex items-center gap-3.5 min-w-0">
                  <FileTypeIcon type={item.file.type} size="md" />
                  <div className="min-w-0">
                    <button
                      type="button"
                      onClick={() => openPreview(item.file)}
                      className="text-sm font-medium text-slate-900 hover:text-brand-700 truncate block max-w-full text-left"
                    >
                      {item.file.name}
                    </button>
                    <div className="mt-1 flex items-center flex-wrap gap-2 text-[11px] text-slate-500">
                      <Badge variant="outline" className="text-[10px]">
                        {subj?.shortName || "Resource"}
                      </Badge>
                      <span className="tabular-nums">{formatFileSize(item.file.size)}</span>
                      <span>•</span>
                      <span>Downloaded {formatRelativeDate(item.downloadedAt)}</span>
                    </div>
                  </div>
                </div>
                <div className="flex items-center gap-2 shrink-0 self-end sm:self-center">
                  <Button
                    variant="ghost"
                    size="sm"
                    onClick={() => openPreview(item.file)}
                  >
                    <Eye className="h-3.5 w-3.5" />
                    Preview
                  </Button>
                  <Button
                    variant="secondary"
                    size="sm"
                    onClick={() => downloadFile(item.file)}
                  >
                    <Download className="h-3.5 w-3.5" />
                    Download again
                  </Button>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
