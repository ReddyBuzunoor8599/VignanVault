import { useMemo } from "react";
import { useNavigate } from "react-router-dom";
import {
  BookOpen,
  FileText,
  Download,
  Heart,
  ArrowRight,
  Clock,
  FolderOpen,
} from "lucide-react";
import { useApp } from "../../context/AppContext";
import {
  getSubjectsForStudent,
  getLastUpdatedForSubject,
} from "../../services/resourceService";
import { StatCard } from "../../components/shared/StatCard";
import { SubjectCard } from "../../components/shared/SubjectCard";
import { FileTypeIcon } from "../../components/shared/FileTypeIcon";
import { Button } from "../../components/ui/button";
import { Badge } from "../../components/ui/badge";
import { formatFileSize, formatRelativeDate } from "../../lib/utils";

export function StudentOverview() {
  const { user, subjects, folders, files, downloads, favorites, openPreview, downloadFile } =
    useApp();
  const navigate = useNavigate();

  const mySubjects = useMemo(
    () => getSubjectsForStudent(user?.branchId, user?.yearId, user?.semesterId),
    [user]
  );

  const mySubjectIds = useMemo(() => new Set(mySubjects.map((s) => s.id)), [mySubjects]);

  const myFiles = useMemo(
    () => files.filter((f) => mySubjectIds.has(f.subjectId)),
    [files, mySubjectIds]
  );

  const frequentSubjects = useMemo(
    () => mySubjects.filter((s) => s.frequentlyAccessed).slice(0, 4),
    [mySubjects]
  );

  const recentMaterials = useMemo(
    () =>
      [...myFiles]
        .sort((a, b) => new Date(b.uploadedAt) - new Date(a.uploadedAt))
        .slice(0, 5),
    [myFiles]
  );

  const recentDownloads = useMemo(
    () =>
      downloads
        .map((dl) => ({
          ...dl,
          file: files.find((f) => f.id === dl.fileId),
        }))
        .filter((d) => d.file)
        .slice(0, 4),
    [downloads, files]
  );

  return (
    <div className="space-y-7 animate-fade-in">
      {/* Welcome Banner */}
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <div className="flex items-center flex-wrap gap-2 mb-1.5">
            <Badge variant="brand">
              {user?.branchCode} • {user?.yearLabel}
            </Badge>
            <Badge variant="outline">Semester {user?.semesterLabel}</Badge>
            <Badge variant="neutral">{user?.rollNumber}</Badge>
          </div>
          <h1 className="text-2xl font-semibold tracking-tight text-slate-900">
            Welcome back, {user?.name?.split(" ")[0]}
          </h1>
          <p className="mt-1 text-sm text-slate-500">
            Access your semester notes, slide decks, question papers, and lab manuals.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Button
            variant="secondary"
            size="sm"
            onClick={() => navigate("/student/resources")}
          >
            <FolderOpen className="h-3.5 w-3.5" />
            All Resources
          </Button>
          <Button
            variant="primary"
            size="sm"
            onClick={() => navigate("/student/explorer")}
          >
            Open Explorer
            <ArrowRight className="h-3.5 w-3.5" />
          </Button>
        </div>
      </div>

      {/* Metrics Row */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard
          label="My Subjects"
          value={mySubjects.length}
          hint={`${mySubjects.filter((s) => s.type === "Lab").length} labs • ${mySubjects.filter((s) => s.type === "Theory").length} theory`}
          icon={BookOpen}
        />
        <StatCard
          label="Available Resources"
          value={myFiles.length}
          hint={`Across ${folders.filter((f) => mySubjectIds.has(f.subjectId)).length} folders`}
          icon={FileText}
        />
        <StatCard
          label="Recent Downloads"
          value={downloads.length}
          hint="In this session"
          icon={Download}
        />
        <StatCard
          label="Saved Favorites"
          value={favorites.length}
          hint="Bookmarked materials"
          icon={Heart}
        />
      </div>

      {/* Frequently Accessed Subjects */}
      <section className="space-y-4">
        <div className="flex items-center justify-between">
          <div>
            <h2 className="text-base font-semibold text-slate-900 tracking-tight">
              Frequently Accessed Subjects
            </h2>
            <p className="text-xs text-slate-500">
              Jump straight into your core {user?.semesterLabel} courses.
            </p>
          </div>
          <Button
            variant="ghost"
            size="sm"
            onClick={() => navigate("/student/subjects")}
          >
            View all {mySubjects.length}
            <ArrowRight className="h-3.5 w-3.5" />
          </Button>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
          {frequentSubjects.map((subject) => (
            <SubjectCard
              key={subject.id}
              subject={subject}
              fileCount={files.filter((f) => f.subjectId === subject.id).length}
              folderCount={folders.filter((f) => f.subjectId === subject.id).length}
              lastUpdated={getLastUpdatedForSubject(subject.id, files)}
              onClick={() => navigate(`/student/explorer?subject=${subject.id}`)}
            />
          ))}
        </div>
      </section>

      {/* Recently Added & Recent Downloads */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
        <section className="lg:col-span-7 rounded-xl border border-slate-200/80 bg-white shadow-card overflow-hidden">
          <div className="flex items-center justify-between px-5 py-4 border-b border-slate-100">
            <div>
              <h2 className="text-sm font-semibold text-slate-900">
                Recently Added Materials
              </h2>
              <p className="text-xs text-slate-500">
                Latest files uploaded by your faculty
              </p>
            </div>
            <button
              type="button"
              onClick={() => navigate("/student/recent")}
              className="text-xs font-medium text-brand-600 hover:text-brand-700"
            >
              See all
            </button>
          </div>
          <div className="divide-y divide-slate-100">
            {recentMaterials.map((file) => {
              const subj = subjects.find((s) => s.id === file.subjectId);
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
                      <p className="text-sm font-medium text-slate-900 truncate">
                        {file.name}
                      </p>
                      <p className="mt-0.5 text-[11px] text-slate-500 truncate">
                        {subj?.shortName} • {file.uploadedBy} • {formatRelativeDate(file.uploadedAt)}
                      </p>
                    </div>
                  </div>
                  <div
                    className="flex items-center gap-2 shrink-0"
                    onClick={(e) => e.stopPropagation()}
                  >
                    <span className="hidden sm:inline text-[11px] text-slate-400 tabular-nums">
                      {formatFileSize(file.size)}
                    </span>
                    <button
                      type="button"
                      onClick={() => downloadFile(file)}
                      className="inline-flex h-8 w-8 items-center justify-center rounded-lg text-slate-400 hover:bg-brand-50 hover:text-brand-600 transition-colors"
                      title="Download"
                      aria-label="Download file"
                    >
                      <Download className="h-3.5 w-3.5" />
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        </section>

        <section className="lg:col-span-5 rounded-xl border border-slate-200/80 bg-white shadow-card overflow-hidden">
          <div className="flex items-center justify-between px-5 py-4 border-b border-slate-100">
            <div>
              <h2 className="text-sm font-semibold text-slate-900">
                Recent Downloads
              </h2>
              <p className="text-xs text-slate-500">Quick access to saved items</p>
            </div>
            <button
              type="button"
              onClick={() => navigate("/student/downloads")}
              className="text-xs font-medium text-brand-600 hover:text-brand-700"
            >
              History
            </button>
          </div>
          {recentDownloads.length === 0 ? (
            <div className="px-5 py-10 text-center">
              <Clock className="mx-auto h-6 w-6 text-slate-300" />
              <p className="mt-2 text-xs text-slate-500">
                No downloads yet in this session.
              </p>
            </div>
          ) : (
            <div className="divide-y divide-slate-100">
              {recentDownloads.map((item) => {
                const subj = subjects.find((s) => s.id === item.file.subjectId);
                return (
                  <div
                    key={item.id}
                    onClick={() => openPreview(item.file)}
                    role="button"
                    tabIndex={0}
                    onKeyDown={(e) => e.key === "Enter" && openPreview(item.file)}
                    className="flex items-center justify-between gap-3 px-5 py-3.5 transition-colors hover:bg-slate-50/80 cursor-pointer"
                  >
                    <div className="flex items-center gap-3 min-w-0">
                      <FileTypeIcon type={item.file.type} size="sm" />
                      <div className="min-w-0">
                        <p className="text-xs font-medium text-slate-900 truncate">
                          {item.file.name}
                        </p>
                        <p className="mt-0.5 text-[11px] text-slate-500 truncate">
                          {subj?.shortName} • {formatFileSize(item.file.size)}
                        </p>
                      </div>
                    </div>
                    <Badge variant="outline" className="uppercase text-[10px] shrink-0">
                      {item.file.type}
                    </Badge>
                  </div>
                );
              })}
            </div>
          )}
        </section>
      </div>
    </div>
  );
}
