import { useMemo, useState } from "react";
import { History, UploadCloud } from "lucide-react";
import { useNavigate } from "react-router-dom";
import { useApp } from "../../context/AppContext";
import { getAssignedSubjectsForFaculty } from "../../services/resourceService";
import { FileRow } from "../../components/shared/FileRow";
import { EmptyState } from "../../components/ui/empty-state";
import { Button } from "../../components/ui/button";
import { ReplaceFileModal } from "../../components/faculty/ReplaceFileModal";
import { ConfirmDialog } from "../../components/shared/ConfirmDialog";

export function FacultyRecentUploads() {
  const { user, files, openPreview, downloadFile, replaceFile, deleteFile } = useApp();
  const navigate = useNavigate();
  const [replaceTarget, setReplaceTarget] = useState(null);
  const [deleteTarget, setDeleteTarget] = useState(null);

  const assignedSubjects = useMemo(
    () => getAssignedSubjectsForFaculty(user),
    [user]
  );
  const assignedIds = useMemo(
    () => new Set(assignedSubjects.map((s) => s.id)),
    [assignedSubjects]
  );

  const recentFiles = useMemo(
    () =>
      files
        .filter((f) => assignedIds.has(f.subjectId))
        .sort((a, b) => new Date(b.uploadedAt) - new Date(a.uploadedAt)),
    [files, assignedIds]
  );

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight text-slate-900">
            Recent Uploads
          </h1>
          <p className="mt-1 text-sm text-slate-500">
            Review, replace, or remove resources uploaded to your assigned subjects.
          </p>
        </div>
        <Button
          variant="primary"
          size="sm"
          onClick={() => navigate("/faculty/upload")}
        >
          <UploadCloud className="h-3.5 w-3.5" />
          Upload New Files
        </Button>
      </div>

      {recentFiles.length === 0 ? (
        <EmptyState
          icon={History}
          title="No uploaded files yet"
          description="Files you upload to assigned subjects will be listed here."
        />
      ) : (
        <div className="rounded-xl border border-slate-200/80 bg-white shadow-card overflow-x-auto">
          <table className="w-full text-left border-collapse">
            <thead>
              <tr className="border-b border-slate-100 bg-slate-50/70 text-[11px] font-semibold uppercase tracking-wider text-slate-500">
                <th className="px-4 py-2.5">File</th>
                <th className="hidden md:table-cell px-4 py-2.5">Type</th>
                <th className="hidden sm:table-cell px-4 py-2.5">Size</th>
                <th className="hidden lg:table-cell px-4 py-2.5">Uploaded By</th>
                <th className="hidden md:table-cell px-4 py-2.5">Date</th>
                <th className="px-4 py-2.5 text-right">Actions</th>
              </tr>
            </thead>
            <tbody>
              {recentFiles.map((file) => {
                const subj = assignedSubjects.find((s) => s.id === file.subjectId);
                return (
                  <FileRow
                    key={file.id}
                    file={file}
                    role="faculty"
                    subjectName={subj?.shortName}
                    onPreview={openPreview}
                    onDownload={downloadFile}
                    onReplace={(f) => setReplaceTarget(f)}
                    onDelete={(f) => setDeleteTarget(f)}
                  />
                );
              })}
            </tbody>
          </table>
        </div>
      )}

      <ReplaceFileModal
        open={Boolean(replaceTarget)}
        onClose={() => setReplaceTarget(null)}
        file={replaceTarget}
        onReplace={(payload) => replaceFile(payload)}
      />

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        onClose={() => setDeleteTarget(null)}
        destructive
        title="Delete Resource"
        description={`Delete "${deleteTarget?.name}" from this subject?`}
        confirmLabel="Delete File"
        onConfirm={() => {
          if (deleteTarget) deleteFile(deleteTarget.id);
        }}
      />
    </div>
  );
}
