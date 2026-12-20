import { useState, useMemo, useEffect } from "react";
import { useSearchParams, useNavigate } from "react-router-dom";
import {
  LayoutGrid,
  List,
  Search,
  FolderOpen,
  ArrowUpDown,
  BookOpen,
} from "lucide-react";
import { useApp } from "../../context/AppContext";
import {
  BRANCHES,
  ACADEMIC_YEARS,
  SEMESTERS,
  getBranchById,
  getYearById,
} from "../../data/mockAcademics";
import { sortFiles } from "../../services/resourceService";
import { Breadcrumbs } from "../../components/shared/Breadcrumbs";
import { FolderCard } from "../../components/shared/FolderCard";
import { FileGrid } from "../../components/shared/FileGrid";
import { FileRow } from "../../components/shared/FileRow";
import { SubjectCard } from "../../components/shared/SubjectCard";
import { Select } from "../../components/ui/select";
import { Input } from "../../components/ui/input";
import { EmptyState } from "../../components/ui/empty-state";
import { cn } from "../../lib/utils";
import { getLastUpdatedForSubject } from "../../services/resourceService";

/**
 * Google Drive-inspired Read-Only Student File Explorer.
 * Hierarchy: Branch -> Academic Year -> Semester -> Subject -> Unit / Topic / Lab -> Files
 * Strictly read/preview/download/favorite only.
 */
export function StudentExplorer() {
  const [searchParams, setSearchParams] = useSearchParams();
  const navigate = useNavigate();
  const {
    user,
    subjects,
    folders,
    files,
    favorites,
    openPreview,
    downloadFile,
    toggleFavorite,
  } = useApp();

  const subjectParam = searchParams.get("subject");
  const folderParam = searchParams.get("folder");

  const initialSubject = subjectParam
    ? subjects.find((s) => s.id === subjectParam)
    : null;

  const [branchId, setBranchId] = useState(
    initialSubject?.branchId || user?.branchId || "cse"
  );
  const [yearId, setYearId] = useState(
    initialSubject?.yearId || user?.yearId || "y2"
  );
  const [semesterId, setSemesterId] = useState(
    initialSubject?.semesterId || user?.semesterId || "2-1"
  );
  const [activeSubjectId, setActiveSubjectId] = useState(subjectParam || "");
  const [activeFolderId, setActiveFolderId] = useState(folderParam || "");

  const [viewMode, setViewMode] = useState("grid"); // "grid" | "list"
  const [folderQuery, setFolderQuery] = useState("");
  const [sortBy, setSortBy] = useState("date");
  const [sortOrder, setSortOrder] = useState("desc");

  useEffect(() => {
    const sp = searchParams.get("subject") || "";
    const fp = searchParams.get("folder") || "";
    setActiveSubjectId(sp);
    setActiveFolderId(fp);
    if (sp) {
      const subj = subjects.find((s) => s.id === sp);
      if (subj) {
        setBranchId(subj.branchId);
        setYearId(subj.yearId);
        setSemesterId(subj.semesterId);
      }
    }
  }, [searchParams, subjects]);

  const activeSubject = subjects.find((s) => s.id === activeSubjectId) || null;
  const activeFolder = folders.find((f) => f.id === activeFolderId) || null;
  const branch = getBranchById(branchId);
  const year = getYearById(yearId);

  const semesterSubjects = useMemo(
    () =>
      subjects.filter(
        (s) =>
          s.branchId === branchId &&
          s.yearId === yearId &&
          s.semesterId === semesterId
      ),
    [subjects, branchId, yearId, semesterId]
  );

  const currentFolders = useMemo(() => {
    if (!activeSubjectId || activeFolderId) return [];
    return folders
      .filter((f) => f.subjectId === activeSubjectId && !f.parentId)
      .filter((f) =>
        folderQuery.trim()
          ? f.name.toLowerCase().includes(folderQuery.toLowerCase())
          : true
      );
  }, [folders, activeSubjectId, activeFolderId, folderQuery]);

  const currentFiles = useMemo(() => {
    if (!activeSubjectId) return [];
    let list = files.filter((f) => {
      if (f.subjectId !== activeSubjectId) return false;
      if (activeFolderId) return f.folderId === activeFolderId;
      return !f.folderId;
    });
    // When searching inside a subject root, allow matching files across all folders in that subject
    if (!activeFolderId && folderQuery.trim()) {
      list = files.filter(
        (f) =>
          f.subjectId === activeSubjectId &&
          (f.name.toLowerCase().includes(folderQuery.toLowerCase()) ||
            (f.topic || "").toLowerCase().includes(folderQuery.toLowerCase()) ||
            f.type.toLowerCase().includes(folderQuery.toLowerCase()))
      );
    } else if (activeFolderId && folderQuery.trim()) {
      list = list.filter(
        (f) =>
          f.name.toLowerCase().includes(folderQuery.toLowerCase()) ||
          (f.topic || "").toLowerCase().includes(folderQuery.toLowerCase()) ||
          f.type.toLowerCase().includes(folderQuery.toLowerCase())
      );
    }
    return sortFiles(list, sortBy, sortOrder);
  }, [files, activeSubjectId, activeFolderId, folderQuery, sortBy, sortOrder]);

  const selectSubject = (subj) => {
    setFolderQuery("");
    setSearchParams({ subject: subj.id });
  };

  const openFolder = (folder) => {
    setFolderQuery("");
    setSearchParams({ subject: folder.subjectId, folder: folder.id });
  };

  const goToSemesterRoot = () => {
    setFolderQuery("");
    setSearchParams({});
  };

  const goToSubjectRoot = () => {
    setFolderQuery("");
    if (activeSubjectId) {
      setSearchParams({ subject: activeSubjectId });
    }
  };

  const breadcrumbItems = [
    { label: branch.code, showHomeIcon: true, onClick: goToSemesterRoot },
    { label: year.label, onClick: goToSemesterRoot },
    { label: semesterId, onClick: goToSemesterRoot },
    ...(activeSubject
      ? [
          {
            label: activeSubject.name,
            onClick: activeFolder ? goToSubjectRoot : undefined,
          },
        ]
      : []),
    ...(activeFolder ? [{ label: activeFolder.name }] : []),
  ];

  const availableSemesters = SEMESTERS.filter((s) => s.yearId === yearId);

  return (
    <div className="space-y-5 animate-fade-in">
      {/* Header & Academic Hierarchy Selectors */}
      <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight text-slate-900">
            Resource Explorer
          </h1>
          <div className="mt-1.5">
            <Breadcrumbs items={breadcrumbItems} />
          </div>
        </div>

        {/* Hierarchy Quick Switchers */}
        <div className="flex flex-wrap items-center gap-2">
          <Select
            className="h-8 text-xs"
            value={branchId}
            onChange={(e) => {
              setBranchId(e.target.value);
              goToSemesterRoot();
            }}
          >
            {BRANCHES.map((b) => (
              <option key={b.id} value={b.id}>
                {b.code}
              </option>
            ))}
          </Select>
          <Select
            className="h-8 text-xs"
            value={yearId}
            onChange={(e) => {
              const nextY = e.target.value;
              setYearId(nextY);
              const firstSem = SEMESTERS.find((s) => s.yearId === nextY);
              if (firstSem) setSemesterId(firstSem.id);
              goToSemesterRoot();
            }}
          >
            {ACADEMIC_YEARS.map((y) => (
              <option key={y.id} value={y.id}>
                {y.shortLabel}
              </option>
            ))}
          </Select>
          <Select
            className="h-8 text-xs"
            value={semesterId}
            onChange={(e) => {
              setSemesterId(e.target.value);
              goToSemesterRoot();
            }}
          >
            {availableSemesters.map((s) => (
              <option key={s.id} value={s.id}>
                Sem {s.id}
              </option>
            ))}
          </Select>
        </div>
      </div>

      {/* Semester Subject Listing (when no subject selected) */}
      {!activeSubject ? (
        semesterSubjects.length === 0 ? (
          <EmptyState
            icon={BookOpen}
            title="No subjects uploaded for this semester yet"
            description="Switch to CSE • Year 2 • Sem 2-1 to browse the populated course repositories."
          />
        ) : (
          <div className="space-y-4">
            <p className="text-xs font-medium text-slate-500">
              Select a subject folder under{" "}
              <span className="text-slate-800">
                {branch.code} / {year.label} / {semesterId}
              </span>
            </p>
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4">
              {semesterSubjects.map((subject) => (
                <SubjectCard
                  key={subject.id}
                  subject={subject}
                  fileCount={files.filter((f) => f.subjectId === subject.id).length}
                  folderCount={folders.filter((f) => f.subjectId === subject.id).length}
                  lastUpdated={getLastUpdatedForSubject(subject.id, files)}
                  onClick={() => selectSubject(subject)}
                />
              ))}
            </div>
          </div>
        )
      ) : (
        /* Inside Subject or Folder */
        <div className="space-y-5">
          {/* Subject Info Banner */}
          <div className="rounded-xl border border-slate-200/80 bg-white px-5 py-4 shadow-card flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div className="min-w-0">
              <div className="flex items-center gap-2 text-xs text-slate-500">
                <span className="font-semibold text-brand-700">{activeSubject.code}</span>
                <span>•</span>
                <span>{activeSubject.facultyName}</span>
                <span>•</span>
                <span>{activeSubject.credits} credits</span>
              </div>
              <p className="mt-1 text-xs text-slate-500 truncate max-w-2xl">
                {activeSubject.description}
              </p>
            </div>
            <button
              type="button"
              onClick={() => navigate("/student/subjects")}
              className="text-xs font-medium text-brand-600 hover:text-brand-700 shrink-0 self-start sm:self-center"
            >
              Switch subject
            </button>
          </div>

          {/* Search, Sort & View Controls */}
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div className="relative flex-1 max-w-md">
              <Search className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 h-3.5 w-3.5 text-slate-400" />
              <Input
                value={folderQuery}
                onChange={(e) => setFolderQuery(e.target.value)}
                placeholder={
                  activeFolder
                    ? `Search files in ${activeFolder.name}...`
                    : `Search folders or files in ${activeSubject.shortName}...`
                }
                className="pl-8"
              />
            </div>

            <div className="flex items-center gap-2 flex-wrap">
              <div className="flex items-center gap-1.5">
                <Select
                  className="h-9 text-xs"
                  value={sortBy}
                  onChange={(e) => setSortBy(e.target.value)}
                >
                  <option value="date">Sort by Date</option>
                  <option value="name">Sort by Name</option>
                  <option value="type">Sort by Type</option>
                  <option value="size">Sort by Size</option>
                </Select>
                <button
                  type="button"
                  onClick={() => setSortOrder((p) => (p === "asc" ? "desc" : "asc"))}
                  className="inline-flex h-9 w-9 items-center justify-center rounded-lg border border-slate-200 bg-white text-slate-600 hover:bg-slate-50"
                  title={`Toggle order (${sortOrder})`}
                >
                  <ArrowUpDown className="h-3.5 w-3.5" />
                </button>
              </div>

              <div className="inline-flex rounded-lg border border-slate-200 bg-white p-0.5">
                <button
                  type="button"
                  onClick={() => setViewMode("grid")}
                  className={cn(
                    "inline-flex h-7 w-7 items-center justify-center rounded-md transition-colors",
                    viewMode === "grid"
                      ? "bg-slate-100 text-slate-900"
                      : "text-slate-400 hover:text-slate-700"
                  )}
                  aria-label="Grid view"
                >
                  <LayoutGrid className="h-3.5 w-3.5" />
                </button>
                <button
                  type="button"
                  onClick={() => setViewMode("list")}
                  className={cn(
                    "inline-flex h-7 w-7 items-center justify-center rounded-md transition-colors",
                    viewMode === "list"
                      ? "bg-slate-100 text-slate-900"
                      : "text-slate-400 hover:text-slate-700"
                  )}
                  aria-label="List view"
                >
                  <List className="h-3.5 w-3.5" />
                </button>
              </div>
            </div>
          </div>

          {/* Folders Section (Root of Subject) */}
          {!activeFolderId && currentFolders.length > 0 && (
            <section className="space-y-3">
              <h2 className="text-xs font-semibold uppercase tracking-wider text-slate-400">
                Folders ({currentFolders.length})
              </h2>
              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3">
                {currentFolders.map((folder) => (
                  <FolderCard
                    key={folder.id}
                    folder={folder}
                    role="student"
                    fileCount={files.filter((f) => f.folderId === folder.id).length}
                    onOpen={openFolder}
                  />
                ))}
              </div>
            </section>
          )}

          {/* Files Section */}
          <section className="space-y-3">
            <h2 className="text-xs font-semibold uppercase tracking-wider text-slate-400">
              {folderQuery.trim() && !activeFolderId
                ? `Matching Files (${currentFiles.length})`
                : `Files (${currentFiles.length})`}
            </h2>

            {currentFiles.length === 0 ? (
              <EmptyState
                icon={FolderOpen}
                title={
                  folderQuery.trim()
                    ? `No files match "${folderQuery}"`
                    : activeFolderId
                    ? "This folder has no files yet"
                    : "Select a unit or lab folder above to view files"
                }
                description={
                  activeFolderId
                    ? "Faculty uploads for this folder will appear here automatically."
                    : "Academic resources are organized inside Unit, Notes, and Question Paper folders."
                }
              />
            ) : viewMode === "grid" ? (
              <FileGrid
                files={currentFiles}
                role="student"
                favorites={favorites}
                onPreview={openPreview}
                onDownload={downloadFile}
                onToggleFavorite={toggleFavorite}
              />
            ) : (
              <div className="rounded-xl border border-slate-200/80 bg-white shadow-card overflow-x-auto">
                <table className="w-full text-left border-collapse">
                  <thead>
                    <tr className="border-b border-slate-100 bg-slate-50/70 text-[11px] font-semibold uppercase tracking-wider text-slate-500">
                      <th className="px-4 py-2.5">Name</th>
                      <th className="hidden md:table-cell px-4 py-2.5">Type</th>
                      <th className="hidden sm:table-cell px-4 py-2.5">Size</th>
                      <th className="hidden lg:table-cell px-4 py-2.5">Faculty</th>
                      <th className="hidden md:table-cell px-4 py-2.5">Updated</th>
                      <th className="px-4 py-2.5 text-right">Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {currentFiles.map((file) => (
                      <FileRow
                        key={file.id}
                        file={file}
                        role="student"
                        isFavorite={favorites.includes(file.id)}
                        onPreview={openPreview}
                        onDownload={downloadFile}
                        onToggleFavorite={toggleFavorite}
                      />
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </section>
        </div>
      )}
    </div>
  );
}
