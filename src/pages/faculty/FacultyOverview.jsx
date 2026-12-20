import { useState, useMemo } from "react";
import { useNavigate } from "react-router-dom";
import {
  BookOpen,
  FileText,
  FolderOpen,
  HardDrive,
  UploadCloud,
  ArrowRight,
  Download,
} from "lucide-react";
import { useApp } from "../../context/AppContext";
import {
  getAssignedSubjectsForFaculty,
  getLastUpdatedForSubject,
} from "../../services/resourceService";
import { StatCard } from "../../components/shared/StatCard";
import { SubjectCard } from "../../components/shared/SubjectCard";
import { FileTypeIcon } from "../../components/shared/FileTypeIcon";
import { Button } from "../../components/ui/button";
import { Badge } from "../../components/ui/badge";
import { Progress } from "../../components/ui/progress";
import { UploadModal } from "../../components/faculty/UploadModal";
import { formatFileSize, formatRelativeDate } from "../../lib/utils";

export function FacultyOverview() {
  const { user, folders, files, openPreview } = useApp();
  const navigate = useNavigate();
  const [uploadOpen, setUploadOpen] = useState(false);

  const assignedSubjects = useMemo(
    () => getAssignedSubjectsForFaculty(user),
    [user]
  );
  const assignedIds = useMemo(
    () => new Set(assignedSubjects.map((s) => s.id)),
    [assignedSubjects]
  );

  const managedFiles = useMemo(
    () => files.filter((f) => assignedIds.has(f.subjectId)),
    [files, assignedIds]
  );

  const managedFolders = useMemo(
    () => folders.filter((f) => assignedIds.has(f.subjectId)),
    [folders, assignedIds]
  );

  const totalStorageUsed = useMemo(
    () => managedFiles.reduce((sum, f) => sum + (f.size || 0), 0),
    [managedFiles]
  );

  const quota = user?.storageQuotaBytes || 5 * 1024 * 1024 * 1024;
  const usagePercent = Math.min(100, Math.max(1, (totalStorageUsed / quota) * 100));

  const recentUploads = useMemo(
    () =>
      [...managedFiles]
        .sort((a, b) => new Date(b.uploadedAt) - new Date(a.uploadedAt))
        .slice(0, 5),
    [managedFiles]
  );

  const totalDownloads = useMemo(
    () => managedFiles.reduce((sum, f) => sum + (f.downloads || 0), 0),
    [managedFiles]
  );

  return (
    <div className="space-y-7 animate-fade-in">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <div className="flex items-center flex-wrap gap-2 mb-1.5">
            <Badge variant="brand">{user?.designation || "Faculty"}</Badge>
            <Badge variant="outline">{user?.department}</Badge>
            <Badge variant="neutral">{user?.employeeId}</Badge>
          </div>
          <h1 className="text-2xl font-semibold tracking-tight text-slate-900">
            Welcome, {user?.name}
          </h1>
          <p className="mt-1 text-sm text-slate-500">
            Manage course folders and publish academic materials for your assigned subjects.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Button
            variant="secondary"
            size="sm"
            onClick={() => navigate("/faculty/manage")}
          >
            <FolderOpen className="h-3.5 w-3.5" />
            Manage Resources
          </Button>
          <Button
            variant="primary"
            size="sm"
            onClick={() => setUploadOpen(true)}
          >
            <UploadCloud className="h-3.5 w-3.5" />
            Quick Upload
          </Button>
        </div>
      </div>

      {/* Metrics */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard
          label="Assigned Subjects"
          value={assignedSubjects.length}
          hint="Only assigned courses visible"
          icon={BookOpen}
        />
        <StatCard
          label="Uploaded Resources"
          value={managedFiles.length}
          hint={`Across ${managedFolders.length} folders`}
          icon={FileText}
        />
        <StatCard
          label="Total Student Downloads"
          value={totalDownloads.toLocaleString()}
          hint="Across your courses"
          icon={Download}
        />
        <StatCard
          label="Storage Used"
          value={formatFileSize(totalStorageUsed)}
          hint={`of ${formatFileSize(quota)} allocated`}
          icon={HardDrive}
        />
      </div>

      {/* Storage Usage Strip */}
      <div className="rounded-xl border border-slate-200/80 bg-white p-5 shadow-card">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 mb-3">
          <div>
            <h2 className="text-sm font-semibold text-slate-900">
              Department Storage Usage
            </h2>
            <p className="text-xs text-slate-500">
              {formatFileSize(totalStorageUsed)} used out of {formatFileSize(quota)} allocated to your faculty account.
            </p>
          </div>
          <span className="text-xs font-semibold text-brand-700 tabular-nums">
            {usagePercent.toFixed(1)}% used
          </span>
        </div>
        <Progress value={usagePercent} className="h-2.5" />
      </div>

      {/* Assigned Subjects Grid */}
      <section className="space-y-4">
        <div className="flex items-center justify-between">
          <div>
            <h2 className="text-base font-semibold text-slate-900 tracking-tight">
              My Assigned Subjects
            </h2>
            <p className="text-xs text-slate-500">
              You have upload and folder management access strictly to these courses.
            </p>
          </div>
          <Button
            variant="ghost"
            size="sm"
            onClick={() => navigate("/faculty/subjects")}
          >
            View all
            <ArrowRight className="h-3.5 w-3.5" />
          </Button>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
          {assignedSubjects.map((subject) => (
            <SubjectCard
              key={subject.id}
              subject={subject}
              showFaculty={false}
              fileCount={files.filter((f) => f.subjectId === subject.id).length}
              folderCount={folders.filter((f) => f.subjectId === subject.id).length}
              lastUpdated={getLastUpdatedForSubject(subject.id, files)}
              onClick={() => navigate(`/faculty/manage?subject=${subject.id}`)}
            />
          ))}
        </div>
      </section>

      {/* Recent Uploads Table */}
      <section className="rounded-xl border border-slate-200/80 bg-white shadow-card overflow-hidden">
        <div className="flex items-center justify-between px-5 py-4 border-b border-slate-100">
          <div>
            <h2 className="text-sm font-semibold text-slate-900">Recent Uploads</h2>
            <p className="text-xs text-slate-500">
              Latest resources published across your assigned subjects
            </p>
          </div>
          <button
            type="button"
            onClick={() => navigate("/faculty/recent")}
            className="text-xs font-medium text-brand-600 hover:text-brand-700"
          >
            View all uploads
          </button>
        </div>
        <div className="divide-y divide-slate-100">
          {recentUploads.map((file) => {
            const subj = assignedSubjects.find((s) => s.id === file.subjectId);
            return (
              <div
                key={file.id}
                onClick={() => openPreview(file)}
                role="button"
                tabIndex={0}
                onKeyDown={(e) => e.key === "Enter" && openPreview(file)}
                className="flex items-center justify-between gap-3 px-5 py-3.5 transition-colors hover:bg-slate-50/80 cursor-pointer"
              >
                <div className="flex items-center gap-3 min-w-0">
                  <FileTypeIcon type={file.type} size="sm" />
                  <div className="min-w-0">
                    <div className="flex items-center gap-2">
                      <p className="text-sm font-medium text-slate-900 truncate">
                        {file.name}
                      </p>
                    </div>
                    <p className="mt-0.5 text-[11px] text-slate-500 truncate">
                      {subj?.name} • {formatRelativeDate(file.uploadedAt)}
                    </p>
                  </div>
                </div>
                <div className="flex items-center gap-3 shrink-0">
                  <span className="hidden sm:inline text-xs text-slate-500 tabular-nums">
                    {formatFileSize(file.size)}
                  </span>
                  <Badge variant="neutral" className="uppercase text-[10px]">
                    {file.type}
                  </Badge>
                </div>
              </div>
            );
          })}
        </div>
      </section>

      <UploadModal
        open={uploadOpen}
        onClose={() => setUploadOpen(false)}
        assignedSubjects={assignedSubjects}
      />
    </div>
  );
}
