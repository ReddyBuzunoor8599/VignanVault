import { useMemo } from "react";
import { Clock } from "lucide-react";
import { useApp } from "../../context/AppContext";
import { FileRow } from "../../components/shared/FileRow";
import { EmptyState } from "../../components/ui/empty-state";

export function StudentRecentFiles() {
  const { subjects, files, favorites, openPreview, downloadFile, toggleFavorite } =
    useApp();

  const recentFiles = useMemo(
    () =>
      [...files]
        .sort((a, b) => new Date(b.uploadedAt) - new Date(a.uploadedAt))
        .slice(0, 20),
    [files]
  );

  return (
    <div className="space-y-6 animate-fade-in">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight text-slate-900">
          Recent Files
        </h1>
        <p className="mt-1 text-sm text-slate-500">
          Most recently uploaded academic materials across departments.
        </p>
      </div>

      {recentFiles.length === 0 ? (
        <EmptyState
          icon={Clock}
          title="No recent files"
          description="Newly uploaded lecture materials will appear here."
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
