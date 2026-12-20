import { useState, useRef, useEffect } from "react";
import { RefreshCw, UploadCloud, Loader2, AlertCircle } from "lucide-react";
import { Dialog } from "../ui/dialog";
import { Button } from "../ui/button";
import { Progress } from "../ui/progress";
import { FileTypeIcon } from "../shared/FileTypeIcon";
import { ALLOWED_EXTENSIONS, getFileExtension, formatFileSize } from "../../lib/utils";

export function ReplaceFileModal({ open, onClose, file, onReplace }) {
  const [selectedFile, setSelectedFile] = useState(null);
  const [note, setNote] = useState("");
  const [error, setError] = useState("");
  const [progress, setProgress] = useState(0);
  const [isReplacing, setIsReplacing] = useState(false);
  const inputRef = useRef(null);

  useEffect(() => {
    if (open) {
      setSelectedFile(null);
      setNote("");
      setError("");
      setProgress(0);
      setIsReplacing(false);
    }
  }, [open, file]);

  if (!file) return null;

  const handleFilePick = (fileList) => {
    setError("");
    const picked = fileList?.[0];
    if (!picked) return;
    const ext = getFileExtension(picked.name);
    if (!ALLOWED_EXTENSIONS.includes(ext)) {
      setError(`Unsupported file type (.${ext}). Please choose a supported academic format.`);
      return;
    }
    setSelectedFile(picked);
  };

  const handleConfirmReplace = async () => {
    if (!selectedFile) {
      setError("Select a replacement file to proceed.");
      return;
    }
    setIsReplacing(true);
    for (const step of [30, 65, 100]) {
      await new Promise((r) => setTimeout(r, 200));
      setProgress(step);
    }
    onReplace?.({
      fileId: file.id,
      newName: selectedFile.name,
      newSize: selectedFile.size,
      note: note.trim(),
    });
    setIsReplacing(false);
    onClose?.();
  };

  return (
    <Dialog
      open={open}
      onClose={isReplacing ? undefined : onClose}
      title="Replace Existing File"
      description="Upload a newer revision while keeping the same folder location."
      maxWidth="max-w-lg"
    >
      <div className="p-5 space-y-4">
        <div className="rounded-xl border border-slate-200 bg-slate-50/70 p-3.5 flex items-center gap-3">
          <FileTypeIcon type={file.type} size="sm" />
          <div className="min-w-0">
            <p className="text-[11px] font-medium text-slate-500 uppercase">Current Version ({file.version || "v1.0"})</p>
            <p className="text-xs font-semibold text-slate-900 truncate">{file.name}</p>
            <p className="text-[11px] text-slate-500 tabular-nums">{formatFileSize(file.size)}</p>
          </div>
        </div>

        <div
          onClick={() => !isReplacing && inputRef.current?.click()}
          className="rounded-xl border-2 border-dashed border-slate-200 bg-white px-5 py-6 text-center cursor-pointer transition-colors hover:border-brand-300 hover:bg-brand-50/20"
        >
          <input
            ref={inputRef}
            type="file"
            className="hidden"
            onChange={(e) => handleFilePick(e.target.files)}
          />
          {selectedFile ? (
            <div className="flex flex-col items-center">
              <FileTypeIcon type={getFileExtension(selectedFile.name)} size="md" />
              <p className="mt-2.5 text-xs font-semibold text-slate-900 break-all">
                {selectedFile.name}
              </p>
              <p className="mt-0.5 text-[11px] text-slate-500 tabular-nums">
                {formatFileSize(selectedFile.size)} • Click to change
              </p>
            </div>
          ) : (
            <div className="flex flex-col items-center">
              <UploadCloud className="h-6 w-6 text-brand-600" />
              <p className="mt-2 text-xs font-medium text-slate-800">
                Choose replacement file
              </p>
              <p className="mt-0.5 text-[11px] text-slate-500">
                Supports PDF, DOC/X, PPT/X, XLS/X, ZIP, images & media
              </p>
            </div>
          )}
        </div>

        <div>
          <label className="block text-xs font-medium text-slate-700 mb-1.5">
            Revision Note <span className="text-slate-400 font-normal">(optional)</span>
          </label>
          <input
            type="text"
            value={note}
            disabled={isReplacing}
            onChange={(e) => setNote(e.target.value)}
            placeholder="e.g., Fixed diagram on slide 14 and added practice problems"
            className="flex h-9 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm text-slate-900 placeholder:text-slate-400 focus:border-brand-600 focus:outline-none focus:ring-2 focus:ring-brand-600/15"
          />
        </div>

        {isReplacing && (
          <div className="space-y-1.5">
            <div className="flex justify-between text-[11px] font-medium text-slate-600 tabular-nums">
              <span>Replacing file...</span>
              <span>{progress}%</span>
            </div>
            <Progress value={progress} className="h-1.5" />
          </div>
        )}

        {error && (
          <div className="flex items-center gap-2 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700">
            <AlertCircle className="h-4 w-4 shrink-0" />
            <span>{error}</span>
          </div>
        )}

        <div className="flex items-center justify-end gap-2 pt-2 border-t border-slate-100">
          <Button variant="secondary" size="sm" onClick={onClose} disabled={isReplacing}>
            Cancel
          </Button>
          <Button variant="primary" size="sm" onClick={handleConfirmReplace} disabled={isReplacing}>
            {isReplacing ? (
              <>
                <Loader2 className="h-3.5 w-3.5 animate-spin" />
                Updating...
              </>
            ) : (
              <>
                <RefreshCw className="h-3.5 w-3.5" />
                Replace File
              </>
            )}
          </Button>
        </div>
      </div>
    </Dialog>
  );
}
