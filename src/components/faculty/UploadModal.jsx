import { useState, useRef, useEffect } from "react";
import {
  UploadCloud,
  X,
  CheckCircle2,
  AlertCircle,
  Loader2,
  FolderOpen,
} from "lucide-react";
import { Dialog } from "../ui/dialog";
import { Button } from "../ui/button";
import { Select } from "../ui/select";
import { Progress } from "../ui/progress";
import { FileTypeIcon } from "../shared/FileTypeIcon";
import {
  ALLOWED_EXTENSIONS,
  getFileExtension,
  formatFileSize,
  cn,
} from "../../lib/utils";
import { useApp } from "../../context/AppContext";

/**
 * Reusable multi-file drag-and-drop uploader component.
 * Can be rendered inside UploadModal OR directly on FacultyUploadPage.
 */
export function FileUploadPanel({
  assignedSubjects = [],
  initialSubjectId = "",
  initialFolderId = "",
  onComplete,
  onCancel,
  embedded = false,
}) {
  const { folders, uploadFiles } = useApp();
  const [subjectId, setSubjectId] = useState(
    initialSubjectId || assignedSubjects[0]?.id || ""
  );
  const [folderId, setFolderId] = useState(initialFolderId || "");
  const [topic, setTopic] = useState("");
  const [isDragging, setIsDragging] = useState(false);
  const [queue, setQueue] = useState([]);
  const [isUploading, setIsUploading] = useState(false);
  const [formError, setFormError] = useState("");
  const inputRef = useRef(null);

  const subjectFolders = folders.filter((f) => f.subjectId === subjectId);

  useEffect(() => {
    if (initialSubjectId) setSubjectId(initialSubjectId);
  }, [initialSubjectId]);

  useEffect(() => {
    if (initialFolderId && subjectFolders.some((f) => f.id === initialFolderId)) {
      setFolderId(initialFolderId);
    } else if (!subjectFolders.some((f) => f.id === folderId)) {
      setFolderId(subjectFolders[0]?.id || "");
    }
  }, [subjectId, initialFolderId, folders]);

  const addFilesToQueue = (fileList) => {
    setFormError("");
    const incoming = Array.from(fileList || []);
    if (incoming.length === 0) return;

    const mapped = incoming.map((file, idx) => {
      const ext = getFileExtension(file.name);
      const isSupported = ALLOWED_EXTENSIONS.includes(ext);
      return {
        id: `q-${Date.now()}-${idx}-${Math.random().toString(36).slice(2, 6)}`,
        name: file.name,
        ext,
        size: file.size,
        progress: 0,
        status: isSupported ? "ready" : "error",
        errorMessage: isSupported
          ? ""
          : `Unsupported format (.${ext}). Allowed: PDF, DOC/X, PPT/X, XLS/X, TXT, CSV, ZIP, RAR, JPG, PNG, MP4, MP3.`,
      };
    });

    setQueue((prev) => [...prev, ...mapped]);
  };

  const handleDrop = (e) => {
    e.preventDefault();
    setIsDragging(false);
    addFilesToQueue(e.dataTransfer.files);
  };

  const removeItem = (id) => {
    if (isUploading) return;
    setQueue((prev) => prev.filter((item) => item.id !== id));
  };

  const handleStartUpload = async () => {
    const validItems = queue.filter((item) => item.status === "ready");
    if (!subjectId) {
      setFormError("Please select an assigned subject.");
      return;
    }
    if (validItems.length === 0) {
      setFormError("Add at least one supported academic file to upload.");
      return;
    }

    setFormError("");
    setIsUploading(true);

    // Mark valid files as uploading
    setQueue((prev) =>
      prev.map((item) =>
        item.status === "ready" ? { ...item, status: "uploading", progress: 12 } : item
      )
    );

    // Simulated smooth progress animation across queued items
    for (const step of [35, 62, 86, 100]) {
      await new Promise((resolve) => setTimeout(resolve, 240));
      setQueue((prev) =>
        prev.map((item) =>
          item.status === "uploading"
            ? {
                ...item,
                progress: step,
                status: step === 100 ? "done" : "uploading",
              }
            : item
        )
      );
    }

    uploadFiles({
      subjectId,
      folderId: folderId || null,
      topic: topic.trim() || "Course Material",
      uploadedItems: validItems.map((i) => ({
        name: i.name,
        size: i.size,
      })),
    });

    setIsUploading(false);
    onComplete?.({ subjectId, folderId });
  };

  const readyCount = queue.filter((i) => i.status === "ready").length;
  const doneCount = queue.filter((i) => i.status === "done").length;

  return (
    <div className={cn("space-y-5", embedded ? "" : "p-5 sm:p-6")}>
      {/* Subject & Folder selectors */}
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
        <div>
          <label className="block text-xs font-medium text-slate-700 mb-1.5">
            Assigned Subject <span className="text-red-500">*</span>
          </label>
          <Select
            className="w-full"
            value={subjectId}
            disabled={isUploading}
            onChange={(e) => setSubjectId(e.target.value)}
          >
            {assignedSubjects.map((s) => (
              <option key={s.id} value={s.id}>
                {s.name} ({s.code})
              </option>
            ))}
          </Select>
        </div>

        <div>
          <label className="block text-xs font-medium text-slate-700 mb-1.5">
            Destination Folder
          </label>
          <Select
            className="w-full"
            value={folderId}
            disabled={isUploading}
            onChange={(e) => setFolderId(e.target.value)}
          >
            <option value="">Subject Root Folder</option>
            {subjectFolders.map((f) => (
              <option key={f.id} value={f.id}>
                {f.name}
              </option>
            ))}
          </Select>
        </div>
      </div>

      <div>
        <label className="block text-xs font-medium text-slate-700 mb-1.5">
          Topic / Tag <span className="text-slate-400 font-normal">(optional)</span>
        </label>
        <input
          type="text"
          value={topic}
          disabled={isUploading}
          onChange={(e) => setTopic(e.target.value)}
          placeholder="e.g., Unit 3 Lecture Slides, Lab Manual Week 6"
          className="flex h-9 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm text-slate-900 placeholder:text-slate-400 hover:border-slate-300 focus:border-brand-600 focus:outline-none focus:ring-2 focus:ring-brand-600/15"
        />
      </div>

      {/* Drag and drop zone */}
      <div
        onDragOver={(e) => {
          e.preventDefault();
          if (!isUploading) setIsDragging(true);
        }}
        onDragLeave={() => setIsDragging(false)}
        onDrop={handleDrop}
        onClick={() => !isUploading && inputRef.current?.click()}
        className={cn(
          "relative flex flex-col items-center justify-center rounded-xl border-2 border-dashed px-6 py-8 text-center transition-all cursor-pointer",
          isDragging
            ? "border-brand-600 bg-brand-50/60"
            : "border-slate-200 bg-slate-50/70 hover:border-brand-300 hover:bg-brand-50/25",
          isUploading && "pointer-events-none opacity-70"
        )}
      >
        <input
          ref={inputRef}
          type="file"
          multiple
          className="hidden"
          onChange={(e) => {
            addFilesToQueue(e.target.files);
            e.target.value = "";
          }}
        />
        <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-white border border-slate-200 text-brand-600 shadow-sm">
          <UploadCloud className="h-5 w-5" />
        </div>
        <p className="mt-3 text-sm font-medium text-slate-900">
          Drop multiple files here, or{" "}
          <span className="text-brand-600 underline underline-offset-2">browse</span>
        </p>
        <p className="mt-1.5 text-[11px] text-slate-500 max-w-md leading-relaxed">
          Supports PDF, DOC, DOCX, PPT, PPTX, XLS, XLSX, TXT, CSV, ZIP, RAR, JPG, JPEG, PNG, MP4, MP3
        </p>
      </div>

      {formError && (
        <div className="flex items-center gap-2 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700">
          <AlertCircle className="h-4 w-4 shrink-0" />
          <span>{formError}</span>
        </div>
      )}

      {/* Selected file queue */}
      {queue.length > 0 && (
        <div className="space-y-2">
          <div className="flex items-center justify-between text-xs">
            <span className="font-semibold text-slate-700">
              Selected Files ({queue.length})
            </span>
            {!isUploading && (
              <button
                type="button"
                onClick={() => setQueue([])}
                className="text-[11px] font-medium text-slate-500 hover:text-red-600"
              >
                Clear all
              </button>
            )}
          </div>
          <div className="max-h-56 overflow-y-auto divide-y divide-slate-100 rounded-xl border border-slate-200 bg-white">
            {queue.map((item) => (
              <div key={item.id} className="p-3 space-y-2">
                <div className="flex items-center justify-between gap-3">
                  <div className="flex items-center gap-2.5 min-w-0">
                    <FileTypeIcon type={item.ext} size="sm" />
                    <div className="min-w-0">
                      <p className="text-xs font-medium text-slate-900 truncate">
                        {item.name}
                      </p>
                      <p className="text-[11px] text-slate-500 tabular-nums uppercase">
                        {item.ext} • {formatFileSize(item.size)}
                      </p>
                    </div>
                  </div>
                  <div className="flex items-center gap-2 shrink-0">
                    {item.status === "uploading" && (
                      <span className="inline-flex items-center gap-1 text-[11px] font-medium text-brand-600 tabular-nums">
                        <Loader2 className="h-3.5 w-3.5 animate-spin" />
                        {item.progress}%
                      </span>
                    )}
                    {item.status === "done" && (
                      <span className="inline-flex items-center gap-1 text-[11px] font-medium text-emerald-600">
                        <CheckCircle2 className="h-3.5 w-3.5" />
                        Added
                      </span>
                    )}
                    {item.status === "error" && (
                      <span className="inline-flex items-center gap-1 text-[11px] font-medium text-red-600">
                        <AlertCircle className="h-3.5 w-3.5" />
                        Invalid
                      </span>
                    )}
                    {!isUploading && (
                      <button
                        type="button"
                        onClick={() => removeItem(item.id)}
                        className="rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-600"
                        aria-label="Remove file"
                      >
                        <X className="h-3.5 w-3.5" />
                      </button>
                    )}
                  </div>
                </div>
                {item.status === "uploading" && (
                  <Progress value={item.progress} className="h-1.5" />
                )}
                {item.status === "error" && item.errorMessage && (
                  <p className="text-[11px] text-red-600">{item.errorMessage}</p>
                )}
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Action footer */}
      <div className="flex items-center justify-between gap-3 pt-2 border-t border-slate-100">
        <div className="hidden sm:flex items-center gap-1.5 text-[11px] text-slate-500">
          <FolderOpen className="h-3.5 w-3.5 text-slate-400" />
          {subjectFolders.find((f) => f.id === folderId)?.name || "Subject Root Folder"}
        </div>
        <div className="flex items-center justify-end gap-2 ml-auto">
          {onCancel && (
            <Button variant="secondary" size="sm" onClick={onCancel} disabled={isUploading}>
              Cancel
            </Button>
          )}
          <Button
            variant="primary"
            size="sm"
            onClick={handleStartUpload}
            disabled={isUploading || readyCount === 0}
          >
            {isUploading ? (
              <>
                <Loader2 className="h-3.5 w-3.5 animate-spin" />
                Uploading...
              </>
            ) : doneCount > 0 && readyCount === 0 ? (
              <>
                <CheckCircle2 className="h-3.5 w-3.5" />
                Upload Complete
              </>
            ) : (
              <>
                <UploadCloud className="h-3.5 w-3.5" />
                Upload {readyCount > 0 ? `(${readyCount})` : "Files"}
              </>
            )}
          </Button>
        </div>
      </div>
    </div>
  );
}

export function UploadModal({
  open,
  onClose,
  assignedSubjects = [],
  initialSubjectId,
  initialFolderId,
}) {
  return (
    <Dialog
      open={open}
      onClose={onClose}
      title="Upload Academic Materials"
      description="Add single or multiple course files to an assigned subject folder."
      maxWidth="max-w-2xl"
    >
      <FileUploadPanel
        assignedSubjects={assignedSubjects}
        initialSubjectId={initialSubjectId}
        initialFolderId={initialFolderId}
        onCancel={onClose}
        onComplete={() => {
          setTimeout(() => onClose?.(), 450);
        }}
      />
    </Dialog>
  );
}
