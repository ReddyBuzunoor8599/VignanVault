import { useState, useMemo } from "react";
import { Search, LayoutGrid, List, FolderArchive } from "lucide-react";
import { useApp } from "../../context/AppContext";
import { sortFiles } from "../../services/resourceService";
import { FileGrid } from "../../components/shared/FileGrid";
import { FileRow } from "../../components/shared/FileRow";
import { Select } from "../../components/ui/select";
import { Input } from "../../components/ui/input";
import { EmptyState } from "../../components/ui/empty-state";
import { cn } from "../../lib/utils";

export function StudentAllResources() {
  const { subjects, files, favorites, openPreview, downloadFile, toggleFavorite } =
    useApp();

  const [query, setQuery] = useState("");
  const [subjectFilter, setSubjectFilter] = useState("all");
  const [typeFilter, setTypeFilter] = useState("all");
  const [sortBy, setSortBy] = useState("date");
  const [viewMode, setViewMode] = useState("list");

  const availableTypes = useMemo(
    () => Array.from(new Set(files.map((f) => f.type))).sort(),
    [files]
  );

  const filtered = useMemo(() => {
    const list = files.filter((f) => {
      if (subjectFilter !== "all" && f.subjectId !== subjectFilter) return false;
      if (typeFilter !== "all" && f.type !== typeFilter) return false;
      if (query.trim()) {
        const q = query.toLowerCase();
        const subj = subjects.find((s) => s.id === f.subjectId);
        return (
          f.name.toLowerCase().includes(q) ||
          (f.topic || "").toLowerCase().includes(q) ||
          f.uploadedBy.toLowerCase().includes(q) ||
          (subj?.name || "").toLowerCase().includes(q) ||
          (subj?.shortName || "").toLowerCase().includes(q)
        );
      }
      return true;
    });
    return sortFiles(list, sortBy, sortBy === "name" ? "asc" : "desc");
  }, [files, subjects, query, subjectFilter, typeFilter, sortBy]);

  return (
    <div className="space-y-6 animate-fade-in">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight text-slate-900">
          All Academic Resources
        </h1>
        <p className="mt-1 text-sm text-slate-500">
          Browse and filter all notes, presentations, question papers, datasets, and lab files across VignanVault.
        </p>
      </div>

      {/* Filter Bar */}
      <div className="rounded-xl border border-slate-200/80 bg-white p-4 shadow-card flex flex-col lg:flex-row gap-3">
        <div className="relative flex-1">
          <Search className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 h-3.5 w-3.5 text-slate-400" />
          <Input
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search by file name, topic, subject, or faculty..."
            className="pl-8"
          />
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <Select
            className="text-xs"
            value={subjectFilter}
            onChange={(e) => setSubjectFilter(e.target.value)}
          >
            <option value="all">All Subjects</option>
            {subjects.map((s) => (
              <option key={s.id} value={s.id}>
                {s.shortName} — {s.name}
              </option>
            ))}
          </Select>

          <Select
            className="text-xs uppercase"
            value={typeFilter}
            onChange={(e) => setTypeFilter(e.target.value)}
          >
            <option value="all" className="normal-case">
              All Types
            </option>
            {availableTypes.map((t) => (
              <option key={t} value={t}>
                {t.toUpperCase()}
              </option>
            ))}
          </Select>

          <Select
            className="text-xs"
            value={sortBy}
            onChange={(e) => setSortBy(e.target.value)}
          >
            <option value="date">Newest First</option>
            <option value="name">Name (A–Z)</option>
            <option value="type">File Type</option>
            <option value="size">File Size</option>
          </Select>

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

      <p className="text-xs text-slate-500 tabular-nums">
        Showing <strong className="font-semibold text-slate-800">{filtered.length}</strong>{" "}
        academic {filtered.length === 1 ? "resource" : "resources"}
      </p>

      {filtered.length === 0 ? (
        <EmptyState
          icon={FolderArchive}
          title="No matching resources found"
          description="Try clearing a filter or searching with another keyword."
        />
      ) : viewMode === "grid" ? (
        <FileGrid
          files={filtered}
          role="student"
          favorites={favorites}
          subjects={subjects}
          showSubjectBadge
          onPreview={openPreview}
          onDownload={downloadFile}
          onToggleFavorite={toggleFavorite}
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
              {filtered.map((file) => {
                const subj = subjects.find((s) => s.id === file.subjectId);
                return (
                  <FileRow
                    key={file.id}
                    file={file}
                    role="student"
                    subjectName={subj?.shortName}
                    isFavorite={favorites.includes(file.id)}
                    onPreview={openPreview}
                    onDownload={downloadFile}
                    onToggleFavorite={toggleFavorite}
                  />
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
