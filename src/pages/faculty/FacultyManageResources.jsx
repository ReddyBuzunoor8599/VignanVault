import { useState, useMemo, useEffect } from "react";
import { useSearchParams } from "react-router-dom";
import {
  FolderPlus,
  UploadCloud,
  LayoutGrid,
  List,
  Search,
  FolderOpen,
  ShieldAlert,
  ArrowUpDown,
} from "lucide-react";
import { useApp } from "../../context/AppContext";
import {
  getAssignedSubjectsForFaculty,
  sortFiles,
} from "../../services/resourceService";
import { Breadcrumbs } from "../../components/shared/Breadcrumbs";
import { FolderCard } from "../../components/shared/FolderCard";
import { FileGrid } from "../../components/shared/FileGrid";
import { FileRow } from "../../components/shared/FileRow";
import { Select } from "../../components/ui/select";
import { Input } from "../../components/ui/input";
import { Button } from "../../components/ui/button";
import { EmptyState } from "../../components/ui/empty-state";
import { UploadModal } from "../../components/faculty/UploadModal";
import { FolderModal } from "../../components/faculty/FolderModal";
import { ReplaceFileModal } from "../../components/faculty/ReplaceFileModal";
import { ConfirmDialog } from "../../components/shared/ConfirmDialog";
import { cn } from "../../lib/utils";

/**
 * Faculty Resource Manager — strict assigned-subject scoping.
 * Supports: Create Folder, Rename Folder, Delete Folder, Multi-file Upload,
 * Replace File, Delete File, Search, Sort, Grid/List Views.
 */
export function FacultyManageResources() {
  const [searchParams, setSearchParams] = useSearchParams();
  const {
    user,
    folders,
    files,
    openPreview,
    downloadFile,
    createFolder,
    renameFolder,
    deleteFolder,
    replaceFile,
    deleteFile,
  } = useApp();

  const assignedSubjects = useMemo(
    () => getAssignedSubjectsForFaculty(user),
    [user]
  );

  const requestedSubjectId = searchParams.get("subject");
  const requestedFolderId = searchParams.get("folder") || "";

  const isUnauthorizedSubject =
    Boolean(requestedSubjectId) &&
    !assignedSubjects.some((s) => s.id === requestedSubjectId);

  const activeSubjectId =
    !isUnauthorizedSubject && requestedSubjectId
      ? requestedSubjectId
      : assignedSubjects[0]?.id || "";

  const activeSubject = assignedSubjects.find((s) => s.id === activeSubjectId) || null;
  const activeFolder = folders.find(
    (f) => f.id === requestedFolderId && f.subjectId === activeSubjectId
  ) || null;

  const [viewMode, setViewMode] = useState("grid");
  const [query, setQuery] = useState("");
  const [sortBy, setSortBy] = useState("date");
  const [sortOrder, setSortOrder] = useState("desc");

  // Modals state
  const [uploadOpen, setUploadOpen] = useState(false);
  const [folderModalState, setFolderModalState] = useState({
    open: false,
    mode: "create",
    target: null,
  });
  const [replaceTarget, setReplaceTarget] = useState(null);
  const [deleteFileTarget, setDeleteFileTarget] = useState(null);
  const [deleteFolderTarget, setDeleteFolderTarget] = useState(null);

  useEffect(() => {
    setQuery("");
  }, [activeSubjectId, requestedFolderId]);

  const currentFolders = useMemo(() => {
    if (!activeSubjectId || activeFolder) return [];
    return folders
      .filter((f) => f.subjectId === activeSubjectId && !f.parentId)
      .filter((f) =>
        query.trim() ? f.name.toLowerCase().includes(query.toLowerCase()) : true
      );
  }, [folders, activeSubjectId, activeFolder, query]);

  const currentFiles = useMemo(() => {
    if (!activeSubjectId) return [];
    let list = files.filter((f) => {
      if (f.subjectId !== activeSubjectId) return false;
      if (activeFolder) return f.folderId === activeFolder.id;
      return !f.folderId;
    });
    if (query.trim()) {
      const q = query.toLowerCase();
      list = files.filter(
        (f) =>
          f.subjectId === activeSubjectId &&
          (!activeFolder || f.folderId === activeFolder.id) &&
          (f.name.toLowerCase().includes(q) ||
            (f.topic || "").toLowerCase().includes(q) ||
            f.type.toLowerCase().includes(q))
      );
    }
    return sortFiles(list, sortBy, sortOrder);
  }, [files, activeSubjectId, activeFolder, query, sortBy, sortOrder]);

  if (isUnauthorizedSubject) {
    return (
      <div className="max-w-lg mx-auto py-12 animate-fade-in">
        <EmptyState
          icon={ShieldAlert}
          title="Access Restricted"
          description="You can only manage files and folders inside subjects assigned to your faculty account."
          action={
            <Button
              variant="primary"
              size="sm"
              onClick={() =>
                setSearchParams(
                  assignedSubjects[0] ? { subject: assignedSubjects[0].id } : {}
                )
              }
            >
              Return to Assigned Subjects
            </Button>
          }
        />
      </div>
    );
  }

  const breadcrumbs = [
    {
      label: "Assigned Subjects",
      showHomeIcon: true,
      onClick: () => setSearchParams({ subject: activeSubjectId }),
    },
    ...(activeSubject
      ? [
          {
            label: activeSubject.name,
            onClick: activeFolder
              ? () => setSearchParams({ subject: activeSubjectId })
              : undefined,
          },
        ]
      : []),
    ...(activeFolder ? [{ label: activeFolder.name }] : []),
  ];

  return (
    <div className="space-y-5 animate-fade-in">
      {/* Header & Action Buttons */}
      <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight text-slate-900">
            Manage Resources
          </h1>
          <div className="mt-1.5">
            <Breadcrumbs items={breadcrumbs} />
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <Select
            className="h-9 text-xs font-medium min-w-[200px]"
            value={activeSubjectId}
            onChange={(e) => setSearchParams({ subject: e.target.value })}
          >
            {assignedSubjects.map((s) => (
              <option key={s.id} value={s.id}>
                {s.code} — {s.name}
              </option>
            ))}
          </Select>

          {!activeFolder && (
            <Button
              variant="secondary"
              size="sm"
              onClick={() =>
                setFolderModalState({ open: true, mode: "create", target: null })
              }
            >
              <FolderPlus className="h-3.5 w-3.5" />
              New Folder
            </Button>
          )}

          <Button
            variant="primary"
            size="sm"
            onClick={() => setUploadOpen(true)}
          >
            <UploadCloud className="h-3.5 w-3.5" />
            Upload Files
          </Button>
        </div>
      </div>

      {/* Search, Sort & View Mode */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div className="relative flex-1 max-w-md">
          <Search className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 h-3.5 w-3.5 text-slate-400" />
          <Input
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder={
              activeFolder
                ? `Search in ${activeFolder.name}...`
                : `Search folders or files in ${activeSubject?.shortName || "subject"}...`
            }
            className="pl-8"
          />
        </div>

        <div className="flex items-center gap-2">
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
            title="Toggle sort direction"
          >
            <ArrowUpDown className="h-3.5 w-3.5" />
          </button>

          <div className="inline-flex rounded-lg border border-slate-200 bg-white p-0.5">
            <button
              type="button"
              onClick={() => setViewMode("grid")}
              className={cn(
                "inline-flex h-7 w-7 items-center justify-center rounded-md",
                viewMode === "grid" ? "bg-slate-100 text-slate-900" : "text-slate-400"
              )}
              aria-label="Grid view"
            >
              <LayoutGrid className="h-3.5 w-3.5" />
            </button>
            <button
              type="button"
              onClick={() => setViewMode("list")}
              className={cn(
                "inline-flex h-7 w-7 items-center justify-center rounded-md",
                viewMode === "list" ? "bg-slate-100 text-slate-900" : "text-slate-400"
              )}
              aria-label="List view"
            >
              <List className="h-3.5 w-3.5" />
            </button>
          </div>
        </div>
      </div>

      {/* Folders Section */}
      {!activeFolder && (
        <section className="space-y-3">
          <div className="flex items-center justify-between">
            <h2 className="text-xs font-semibold uppercase tracking-wider text-slate-400">
              Folders ({currentFolders.length})
            </h2>
          </div>
          {currentFolders.length === 0 ? (
            <EmptyState
              icon={FolderOpen}
              title="No folders created yet"
              description="Organize your subject into Unit, Topic, Notes, or Lab folders."
              action={
                <Button
                  variant="secondary"
                  size="sm"
                  onClick={() =>
                    setFolderModalState({ open: true, mode: "create", target: null })
                  }
                >
                  <FolderPlus className="h-3.5 w-3.5" />
                  Create Folder
                </Button>
              }
            />
          ) : (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3">
              {currentFolders.map((folder) => (
                <FolderCard
                  key={folder.id}
                  folder={folder}
                  role="faculty"
                  fileCount={files.filter((f) => f.folderId === folder.id).length}
                  onOpen={(fld) =>
                    setSearchParams({ subject: fld.subjectId, folder: fld.id })
                  }
                  onRename={(fld) =>
                    setFolderModalState({ open: true, mode: "rename", target: fld })
                  }
                  onDelete={(fld) => setDeleteFolderTarget(fld)}
                />
              ))}
            </div>
          )}
        </section>
      )}

      {/* Files Section */}
      <section className="space-y-3">
        <h2 className="text-xs font-semibold uppercase tracking-wider text-slate-400">
          Files ({currentFiles.length})
        </h2>

        {currentFiles.length === 0 ? (
          <EmptyState
            icon={UploadCloud}
            title={
              query.trim()
                ? `No files match "${query}"`
                : activeFolder
                ? `No files inside "${activeFolder.name}" yet`
                : "Select a folder above or upload directly to subject root"
            }
            description="Upload PDFs, slides, documents, spreadsheets, lab archives, images, or video lectures."
            action={
              <Button variant="primary" size="sm" onClick={() => setUploadOpen(true)}>
                <UploadCloud className="h-3.5 w-3.5" />
                Upload Files
              </Button>
            }
          />
        ) : viewMode === "grid" ? (
          <FileGrid
            files={currentFiles}
            role="faculty"
            onPreview={openPreview}
            onDownload={downloadFile}
            onReplace={(file) => setReplaceTarget(file)}
            onDelete={(file) => setDeleteFileTarget(file)}
          />
        ) : (
          <div className="rounded-xl border border-slate-200/80 bg-white shadow-card overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="border-b border-slate-100 bg-slate-50/70 text-[11px] font-semibold uppercase tracking-wider text-slate-500">
                  <th className="px-4 py-2.5">File Name</th>
                  <th className="hidden md:table-cell px-4 py-2.5">Type</th>
                  <th className="hidden sm:table-cell px-4 py-2.5">Size</th>
                  <th className="hidden lg:table-cell px-4 py-2.5">Uploaded By</th>
                  <th className="hidden md:table-cell px-4 py-2.5">Updated</th>
                  <th className="px-4 py-2.5 text-right">Actions</th>
                </tr>
              </thead>
              <tbody>
                {currentFiles.map((file) => (
                  <FileRow
                    key={file.id}
                    file={file}
                    role="faculty"
                    onPreview={openPreview}
                    onDownload={downloadFile}
                    onReplace={(f) => setReplaceTarget(f)}
                    onDelete={(f) => setDeleteFileTarget(f)}
                  />
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {/* Modals */}
      <UploadModal
        open={uploadOpen}
        onClose={() => setUploadOpen(false)}
        assignedSubjects={assignedSubjects}
        initialSubjectId={activeSubjectId}
        initialFolderId={activeFolder?.id || ""}
      />

      <FolderModal
        open={folderModalState.open}
        onClose={() => setFolderModalState({ open: false, mode: "create", target: null })}
        mode={folderModalState.mode}
        initialName={folderModalState.target?.name || ""}
        subjectName={activeSubject?.name || ""}
        onSubmit={(folderName) => {
          if (folderModalState.mode === "rename" && folderModalState.target) {
            renameFolder(folderModalState.target.id, folderName);
          } else {
            createFolder({
              subjectId: activeSubjectId,
              name: folderName,
              parentId: activeFolder?.id || null,
            });
          }
        }}
      />

      <ReplaceFileModal
        open={Boolean(replaceTarget)}
        onClose={() => setReplaceTarget(null)}
        file={replaceTarget}
        onReplace={(payload) => replaceFile(payload)}
      />

      <ConfirmDialog
        open={Boolean(deleteFileTarget)}
        onClose={() => setDeleteFileTarget(null)}
        destructive
        title="Delete File"
        description={`Remove "${deleteFileTarget?.name}" from this subject? This action cannot be undone.`}
        confirmLabel="Delete File"
        onConfirm={() => {
          if (deleteFileTarget) deleteFile(deleteFileTarget.id);
        }}
      />

      <ConfirmDialog
        open={Boolean(deleteFolderTarget)}
        onClose={() => setDeleteFolderTarget(null)}
        destructive
        title="Delete Folder"
        description={`Delete "${deleteFolderTarget?.name}" and all files inside it? This action cannot be undone.`}
        confirmLabel="Delete Folder"
        onConfirm={() => {
          if (deleteFolderTarget) deleteFolder(deleteFolderTarget.id);
        }}
      />
    </div>
  );
}
