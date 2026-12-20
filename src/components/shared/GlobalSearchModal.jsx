import { useState, useEffect, useMemo } from "react";
import { Search, Folder, BookOpen, ArrowRight, X } from "lucide-react";
import { useNavigate } from "react-router-dom";
import { useApp } from "../../context/AppContext";
import { searchResources } from "../../services/resourceService";
import { FileTypeIcon } from "./FileTypeIcon";
import { SubjectIcon } from "./SubjectIcon";
import { Badge } from "../ui/badge";
import { formatFileSize } from "../../lib/utils";

export function GlobalSearchModal() {
  const {
    isSearchOpen,
    setIsSearchOpen,
    user,
    subjects,
    folders,
    files,
    openPreview,
  } = useApp();
  const [query, setQuery] = useState("");
  const navigate = useNavigate();

  // Keyboard shortcut Ctrl+K / Cmd+K
  useEffect(() => {
    const onKeyDown = (e) => {
      if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === "k") {
        e.preventDefault();
        setIsSearchOpen((prev) => !prev);
      } else if (e.key === "Escape" && isSearchOpen) {
        setIsSearchOpen(false);
      }
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [isSearchOpen, setIsSearchOpen]);

  useEffect(() => {
    if (!isSearchOpen) setQuery("");
  }, [isSearchOpen]);

  const results = useMemo(
    () =>
      searchResources({
        query,
        role: user?.role,
        user,
        subjects,
        folders,
        files,
      }),
    [query, user, subjects, folders, files]
  );

  if (!isSearchOpen || !user) return null;

  const isFaculty = user.role === "faculty";
  const totalMatches =
    results.subjects.length + results.folders.length + results.files.length;

  const goToSubject = (subjectId) => {
    setIsSearchOpen(false);
    navigate(
      isFaculty
        ? `/faculty/manage?subject=${subjectId}`
        : `/student/explorer?subject=${subjectId}`
    );
  };

  const goToFolder = (folder) => {
    setIsSearchOpen(false);
    navigate(`/faculty/manage?subject=${folder.subjectId}&folder=${folder.id}`);
  };

  const openFile = (file) => {
    setIsSearchOpen(false);
    openPreview(file);
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-start justify-center pt-[10vh] px-4"
      role="dialog"
      aria-modal="true"
    >
      <div
        className="fixed inset-0 bg-slate-900/40 backdrop-blur-[2px]"
        onClick={() => setIsSearchOpen(false)}
      />
      <div className="relative z-10 w-full max-w-2xl rounded-2xl border border-slate-200 bg-white shadow-modal overflow-hidden animate-modal-in">
        <div className="flex items-center gap-3 border-b border-slate-100 px-4 py-3.5">
          <Search className="h-[18px] w-[18px] text-slate-400 shrink-0" />
          <input
            autoFocus
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder={
              isFaculty
                ? "Search assigned subjects, folders, or uploaded files..."
                : "Search subjects, file names, file types (pdf, pptx), or topics..."
            }
            className="flex-1 bg-transparent text-sm text-slate-900 placeholder:text-slate-400 focus:outline-none focus:ring-0"
          />
          {query && (
            <button
              type="button"
              onClick={() => setQuery("")}
              className="rounded-md p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-600"
            >
              <X className="h-3.5 w-3.5" />
            </button>
          )}
          <kbd className="hidden sm:inline-flex items-center rounded border border-slate-200 bg-slate-50 px-1.5 py-0.5 text-[10px] font-medium text-slate-500">
            ESC
          </kbd>
        </div>

        <div className="max-h-[60vh] overflow-y-auto p-2">
          {!query.trim() ? (
            <div className="px-4 py-8 text-center">
              <p className="text-xs font-medium text-slate-600">
                {isFaculty
                  ? "Search across your assigned subjects and folders"
                  : "Quick search across VignanVault academic resources"}
              </p>
              <div className="mt-3 flex flex-wrap justify-center gap-1.5">
                {(isFaculty
                  ? ["Computer Networks", "Unit 3", "Packet Tracer", "pptx"]
                  : ["Computer Networks", "DBMS", "pdf", "Previous Question Papers", "MML"]
                ).map((term) => (
                  <button
                    key={term}
                    type="button"
                    onClick={() => setQuery(term)}
                    className="rounded-full border border-slate-200 bg-slate-50 px-3 py-1 text-[11px] font-medium text-slate-600 hover:border-brand-300 hover:bg-brand-50 hover:text-brand-700 transition-colors"
                  >
                    {term}
                  </button>
                ))}
              </div>
            </div>
          ) : totalMatches === 0 ? (
            <div className="px-4 py-10 text-center">
              <p className="text-sm font-medium text-slate-800">
                No matches for "{query}"
              </p>
              <p className="mt-1 text-xs text-slate-500">
                Try searching by subject code, file extension (e.g., pdf, pptx, zip), or topic.
              </p>
            </div>
          ) : (
            <div className="space-y-4 p-2">
              {results.subjects.length > 0 && (
                <div>
                  <p className="px-2 pb-1.5 text-[11px] font-semibold uppercase tracking-wider text-slate-400">
                    {isFaculty ? "Assigned Subjects" : "Subjects"}
                  </p>
                  <div className="space-y-1">
                    {results.subjects.map((subject) => (
                      <button
                        key={subject.id}
                        type="button"
                        onClick={() => goToSubject(subject.id)}
                        className="flex w-full items-center justify-between gap-3 rounded-lg px-2.5 py-2 text-left transition-colors hover:bg-slate-50"
                      >
                        <div className="flex items-center gap-3 min-w-0">
                          <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-brand-50 text-brand-600">
                            <SubjectIcon name={subject.icon} className="h-4 w-4" />
                          </div>
                          <div className="min-w-0">
                            <p className="text-sm font-medium text-slate-900 truncate">
                              {subject.name}
                            </p>
                            <p className="text-[11px] text-slate-500 truncate">
                              {subject.code} • {subject.facultyName}
                            </p>
                          </div>
                        </div>
                        <ArrowRight className="h-3.5 w-3.5 text-slate-400 shrink-0" />
                      </button>
                    ))}
                  </div>
                </div>
              )}

              {results.folders.length > 0 && (
                <div>
                  <p className="px-2 pb-1.5 text-[11px] font-semibold uppercase tracking-wider text-slate-400">
                    Folders
                  </p>
                  <div className="space-y-1">
                    {results.folders.map((folder) => {
                      const subj = subjects.find((s) => s.id === folder.subjectId);
                      return (
                        <button
                          key={folder.id}
                          type="button"
                          onClick={() => goToFolder(folder)}
                          className="flex w-full items-center justify-between gap-3 rounded-lg px-2.5 py-2 text-left transition-colors hover:bg-slate-50"
                        >
                          <div className="flex items-center gap-3 min-w-0">
                            <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-slate-100 text-brand-600">
                              <Folder className="h-4 w-4" />
                            </div>
                            <div className="min-w-0">
                              <p className="text-sm font-medium text-slate-900 truncate">
                                {folder.name}
                              </p>
                              <p className="text-[11px] text-slate-500 truncate">
                                {subj?.name || "Subject"}
                              </p>
                            </div>
                          </div>
                          <ArrowRight className="h-3.5 w-3.5 text-slate-400 shrink-0" />
                        </button>
                      );
                    })}
                  </div>
                </div>
              )}

              {results.files.length > 0 && (
                <div>
                  <p className="px-2 pb-1.5 text-[11px] font-semibold uppercase tracking-wider text-slate-400">
                    Files
                  </p>
                  <div className="space-y-1">
                    {results.files.map((file) => {
                      const subj = subjects.find((s) => s.id === file.subjectId);
                      return (
                        <button
                          key={file.id}
                          type="button"
                          onClick={() => openFile(file)}
                          className="flex w-full items-center justify-between gap-3 rounded-lg px-2.5 py-2 text-left transition-colors hover:bg-slate-50"
                        >
                          <div className="flex items-center gap-3 min-w-0">
                            <FileTypeIcon type={file.type} size="sm" />
                            <div className="min-w-0">
                              <p className="text-sm font-medium text-slate-900 truncate">
                                {file.name}
                              </p>
                              <p className="text-[11px] text-slate-500 truncate">
                                {subj?.shortName || "Resource"} • {file.topic} • {formatFileSize(file.size)}
                              </p>
                            </div>
                          </div>
                          <Badge variant="neutral" className="uppercase text-[10px] shrink-0">
                            {file.type}
                          </Badge>
                        </button>
                      );
                    })}
                  </div>
                </div>
              )}
            </div>
          )}
        </div>

        <div className="flex items-center justify-between border-t border-slate-100 bg-slate-50/70 px-4 py-2 text-[11px] text-slate-500">
          <span className="inline-flex items-center gap-1.5">
            <BookOpen className="h-3.5 w-3.5 text-slate-400" />
            {isFaculty ? "Scoped to assigned subjects" : "Search across all VignanVault resources"}
          </span>
          <span className="hidden sm:inline">Click any item to open</span>
        </div>
      </div>
    </div>
  );
}
