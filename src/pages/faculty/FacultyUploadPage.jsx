import { useMemo } from "react";
import { useNavigate } from "react-router-dom";
import { CheckCircle2, FileType } from "lucide-react";
import { useApp } from "../../context/AppContext";
import { getAssignedSubjectsForFaculty } from "../../services/resourceService";
import { FileUploadPanel } from "../../components/faculty/UploadModal";
import { Badge } from "../../components/ui/badge";
import { ALLOWED_EXTENSIONS } from "../../lib/utils";

export function FacultyUploadPage() {
  const { user } = useApp();
  const navigate = useNavigate();

  const assignedSubjects = useMemo(
    () => getAssignedSubjectsForFaculty(user),
    [user]
  );

  return (
    <div className="space-y-6 animate-fade-in">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight text-slate-900">
          Upload Files
        </h1>
        <p className="mt-1 text-sm text-slate-500">
          Select an assigned subject and folder, then drop one or more academic files to upload.
        </p>
      </div>

      <div className="grid grid-cols-1 xl:grid-cols-12 gap-6">
        <div className="xl:col-span-8 rounded-2xl border border-slate-200/80 bg-white p-6 shadow-card">
          <FileUploadPanel
            embedded
            assignedSubjects={assignedSubjects}
            onComplete={({ subjectId, folderId }) => {
              const params = new URLSearchParams({ subject: subjectId });
              if (folderId) params.set("folder", folderId);
              setTimeout(() => {
                navigate(`/faculty/manage?${params.toString()}`);
              }, 700);
            }}
          />
        </div>

        <aside className="xl:col-span-4 space-y-4">
          <div className="rounded-xl border border-slate-200/80 bg-white p-5 shadow-card space-y-3">
            <div className="flex items-center gap-2 text-xs font-semibold text-slate-900">
              <FileType className="h-4 w-4 text-brand-600" />
              Accepted Academic Formats
            </div>
            <div className="flex flex-wrap gap-1.5">
              {ALLOWED_EXTENSIONS.map((ext) => (
                <Badge key={ext} variant="neutral" className="uppercase text-[10px]">
                  {ext}
                </Badge>
              ))}
            </div>
          </div>

          <div className="rounded-xl border border-slate-200/80 bg-white p-5 shadow-card space-y-3">
            <h3 className="text-xs font-semibold text-slate-900">
              Upload Guidelines
            </h3>
            <ul className="space-y-2.5 text-xs text-slate-600">
              {[
                "Use descriptive file names (e.g., CN_Unit3_TCP_Notes.pdf).",
                "Select the matching Unit, Notes, or Lab folder before uploading.",
                "Multiple files can be queued and tracked together.",
              ].map((tip) => (
                <li key={tip} className="flex items-start gap-2">
                  <CheckCircle2 className="h-3.5 w-3.5 text-emerald-600 shrink-0 mt-0.5" />
                  <span>{tip}</span>
                </li>
              ))}
            </ul>
          </div>
        </aside>
      </div>
    </div>
  );
}
