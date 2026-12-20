import {
  Download,
  Heart,
  Calendar,
  User,
  HardDrive,
  FolderOpen,
  Tag,
  FileCheck2,
  Play,
  Volume2,
  RefreshCw,
  Trash2,
} from "lucide-react";
import { Dialog } from "../ui/dialog";
import { Button } from "../ui/button";
import { Badge } from "../ui/badge";
import { FileTypeIcon } from "./FileTypeIcon";
import { useApp } from "../../context/AppContext";
import {
  formatFileSize,
  formatDate,
  getFileTypeLabel,
  isPreviewable,
  cn,
} from "../../lib/utils";

export function FilePreviewModal({ onRequestReplace, onRequestDelete }) {
  const {
    previewFile,
    closePreview,
    subjects,
    folders,
    user,
    favorites,
    toggleFavorite,
    downloadFile,
  } = useApp();

  if (!previewFile) return null;

  const subject = subjects.find((s) => s.id === previewFile.subjectId);
  const folder = folders.find((f) => f.id === previewFile.folderId);
  const isFav = favorites.includes(previewFile.id);
  const isFaculty = user?.role === "faculty";
  const canManage =
    isFaculty && user?.assignedSubjectIds?.includes(previewFile.subjectId);
  const canPreview = isPreviewable(previewFile.type);
  const ext = (previewFile.type || "").toLowerCase();

  return (
    <Dialog
      open={Boolean(previewFile)}
      onClose={closePreview}
      title={previewFile.name}
      description={`${subject ? subject.name : "Academic Resource"} • ${getFileTypeLabel(ext)}`}
      maxWidth="max-w-4xl"
    >
      <div className="grid grid-cols-1 lg:grid-cols-12">
        {/* Left preview canvas */}
        <div className="lg:col-span-8 bg-slate-50 p-6 border-b lg:border-b-0 lg:border-r border-slate-100 flex flex-col items-center justify-center min-h-[300px] sm:min-h-[380px]">
          {!canPreview ? (
            <div className="text-center max-w-xs">
              <FileTypeIcon type={ext} size="lg" className="mx-auto mb-3" />
              <h4 className="text-sm font-semibold text-slate-900">
                Archive Preview Unavailable
              </h4>
              <p className="mt-1 text-xs text-slate-500 leading-relaxed">
                .{ext.toUpperCase()} packages cannot be previewed directly in the browser. Download to inspect the contents.
              </p>
              <Button
                variant="primary"
                size="sm"
                className="mt-4"
                onClick={() => downloadFile(previewFile)}
              >
                <Download className="h-3.5 w-3.5" />
                Download Archive
              </Button>
            </div>
          ) : ext === "mp4" ? (
            <div className="w-full max-w-md rounded-xl border border-slate-200 bg-slate-900 text-white p-8 flex flex-col items-center justify-center text-center shadow-sm">
              <div className="h-14 w-14 rounded-full bg-white/15 border border-white/25 flex items-center justify-center mb-4">
                <Play className="h-6 w-6 fill-white text-white ml-0.5" />
              </div>
              <p className="text-sm font-semibold">{previewFile.topic || "Recorded Lecture"}</p>
              <p className="mt-1 text-xs text-slate-300">
                Video Lecture • {formatFileSize(previewFile.size)}
              </p>
              <div className="mt-6 w-full space-y-2">
                <div className="h-1.5 w-full rounded-full bg-white/20 overflow-hidden">
                  <div className="h-full w-1/3 rounded-full bg-brand-300" />
                </div>
                <div className="flex justify-between text-[10px] text-slate-400 tabular-nums">
                  <span>04:12</span>
                  <span>12:48</span>
                </div>
              </div>
            </div>
          ) : ext === "mp3" ? (
            <div className="w-full max-w-md rounded-xl border border-slate-200 bg-white p-6 shadow-card">
              <div className="flex items-center gap-3">
                <div className="h-11 w-11 rounded-xl bg-violet-50 text-violet-600 flex items-center justify-center border border-violet-100">
                  <Volume2 className="h-5 w-5" />
                </div>
                <div className="min-w-0">
                  <p className="text-sm font-semibold text-slate-900 truncate">
                    {previewFile.topic || "Audio Lecture Summary"}
                  </p>
                  <p className="text-xs text-slate-500">MP3 Audio Lecture</p>
                </div>
              </div>
              <div className="mt-5 h-12 flex items-center gap-1 justify-center">
                {[30, 55, 40, 80, 65, 90, 45, 70, 50, 85, 60, 35, 75, 45, 60, 40, 55, 30, 65, 50, 35].map(
                  (h, i) => (
                    <div
                      key={i}
                      className={cn(
                        "w-1.5 rounded-full",
                        i < 8 ? "bg-brand-600" : "bg-slate-200"
                      )}
                      style={{ height: `${h}%` }}
                    />
                  )
                )}
              </div>
              <div className="mt-3 flex justify-between text-[11px] text-slate-400 tabular-nums">
                <span>03:18</span>
                <span>09:24</span>
              </div>
            </div>
          ) : (
            /* Simulated crisp document / slide / sheet / image preview card */
            <div className="w-full max-w-md rounded-xl border border-slate-200 bg-white shadow-card overflow-hidden">
              <div className="flex items-center justify-between border-b border-slate-100 bg-slate-50/70 px-4 py-2.5">
                <span className="text-[11px] font-medium text-slate-500 uppercase tracking-wider">
                  {ext.toUpperCase()} Preview
                </span>
                <Badge variant="outline" className="text-[10px]">
                  {previewFile.version || "v1.0"}
                </Badge>
              </div>
              <div className="p-6 space-y-4">
                <div className="flex items-center gap-3 pb-3 border-b border-slate-100">
                  <FileTypeIcon type={ext} size="md" />
                  <div className="min-w-0">
                    <p className="text-xs font-semibold text-brand-700 uppercase tracking-wide">
                      {subject?.code || "VV"} • {subject?.shortName || "Resource"}
                    </p>
                    <p className="text-sm font-semibold text-slate-900 truncate">
                      {previewFile.topic || previewFile.name}
                    </p>
                  </div>
                </div>
                <p className="text-xs leading-relaxed text-slate-600">
                  {previewFile.description ||
                    "Academic study material hosted on VignanVault for reference and exam preparation."}
                </p>
                <div className="space-y-2 pt-2">
                  <div className="h-2.5 w-full rounded bg-slate-100" />
                  <div className="h-2.5 w-11/12 rounded bg-slate-100" />
                  <div className="h-2.5 w-4/5 rounded bg-slate-100" />
                  <div className="h-2.5 w-9/12 rounded bg-slate-100" />
                </div>
              </div>
            </div>
          )}
        </div>

        {/* Right details & actions panel */}
        <div className="lg:col-span-4 p-5 flex flex-col justify-between gap-6">
          <div>
            <h4 className="text-xs font-semibold uppercase tracking-wider text-slate-400">
              File Details
            </h4>
            <dl className="mt-4 space-y-3 text-xs">
              <div className="flex items-start gap-2.5">
                <FolderOpen className="h-4 w-4 text-slate-400 shrink-0 mt-0.5" />
                <div className="min-w-0">
                  <dt className="text-slate-400 text-[11px]">Location</dt>
                  <dd className="font-medium text-slate-800 truncate">
                    {subject?.shortName || "Subject"} / {folder?.name || "Root"}
                  </dd>
                </div>
              </div>
              <div className="flex items-start gap-2.5">
                <Tag className="h-4 w-4 text-slate-400 shrink-0 mt-0.5" />
                <div className="min-w-0">
                  <dt className="text-slate-400 text-[11px]">Topic</dt>
                  <dd className="font-medium text-slate-800">
                    {previewFile.topic || "General Material"}
                  </dd>
                </div>
              </div>
              <div className="flex items-start gap-2.5">
                <User className="h-4 w-4 text-slate-400 shrink-0 mt-0.5" />
                <div className="min-w-0">
                  <dt className="text-slate-400 text-[11px]">Uploaded By</dt>
                  <dd className="font-medium text-slate-800">
                    {previewFile.uploadedBy}
                  </dd>
                </div>
              </div>
              <div className="flex items-start gap-2.5">
                <Calendar className="h-4 w-4 text-slate-400 shrink-0 mt-0.5" />
                <div className="min-w-0">
                  <dt className="text-slate-400 text-[11px]">Upload Date</dt>
                  <dd className="font-medium text-slate-800 tabular-nums">
                    {formatDate(previewFile.uploadedAt)}
                  </dd>
                </div>
              </div>
              <div className="flex items-start gap-2.5">
                <HardDrive className="h-4 w-4 text-slate-400 shrink-0 mt-0.5" />
                <div className="min-w-0">
                  <dt className="text-slate-400 text-[11px]">Size & Version</dt>
                  <dd className="font-medium text-slate-800 tabular-nums">
                    {formatFileSize(previewFile.size)} • {previewFile.version || "v1.0"}
                  </dd>
                </div>
              </div>
              <div className="flex items-start gap-2.5">
                <FileCheck2 className="h-4 w-4 text-slate-400 shrink-0 mt-0.5" />
                <div className="min-w-0">
                  <dt className="text-slate-400 text-[11px]">Downloads</dt>
                  <dd className="font-medium text-slate-800 tabular-nums">
                    {previewFile.downloads || 0} student downloads
                  </dd>
                </div>
              </div>
            </dl>
          </div>

          <div className="space-y-2 pt-4 border-t border-slate-100">
            <Button
              variant="primary"
              className="w-full"
              onClick={() => downloadFile(previewFile)}
            >
              <Download className="h-4 w-4" />
              Download File
            </Button>

            {!isFaculty ? (
              <Button
                variant="secondary"
                className="w-full"
                onClick={() => toggleFavorite(previewFile.id)}
              >
                <Heart
                  className={cn(
                    "h-4 w-4",
                    isFav ? "fill-rose-500 text-rose-500" : "text-slate-400"
                  )}
                />
                {isFav ? "Remove from Favorites" : "Add to Favorites"}
              </Button>
            ) : (
              canManage && (
                <div className="grid grid-cols-2 gap-2">
                  <Button
                    variant="secondary"
                    size="sm"
                    onClick={() => {
                      const target = previewFile;
                      closePreview();
                      onRequestReplace?.(target);
                    }}
                  >
                    <RefreshCw className="h-3.5 w-3.5" />
                    Replace
                  </Button>
                  <Button
                    variant="dangerOutline"
                    size="sm"
                    onClick={() => {
                      const target = previewFile;
                      closePreview();
                      onRequestDelete?.(target);
                    }}
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                    Delete
                  </Button>
                </div>
              )
            )}
          </div>
        </div>
      </div>
    </Dialog>
  );
}
