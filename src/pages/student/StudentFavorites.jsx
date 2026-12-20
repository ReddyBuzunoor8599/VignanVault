import { useMemo } from "react";
import { Heart } from "lucide-react";
import { useNavigate } from "react-router-dom";
import { useApp } from "../../context/AppContext";
import { FileGrid } from "../../components/shared/FileGrid";
import { EmptyState } from "../../components/ui/empty-state";
import { Button } from "../../components/ui/button";

export function StudentFavorites() {
  const { subjects, files, favorites, openPreview, downloadFile, toggleFavorite } =
    useApp();
  const navigate = useNavigate();

  const favoriteFiles = useMemo(
    () => files.filter((f) => favorites.includes(f.id)),
    [files, favorites]
  );

  return (
    <div className="space-y-6 animate-fade-in">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight text-slate-900">
          Favorites
        </h1>
        <p className="mt-1 text-sm text-slate-500">
          Quick-access bookmarks for important exam notes, slides, and question papers.
        </p>
      </div>

      {favoriteFiles.length === 0 ? (
        <EmptyState
          icon={Heart}
          title="No favorite files yet"
          description="Click the heart icon on any academic resource to bookmark it here."
          action={
            <Button variant="primary" size="sm" onClick={() => navigate("/student/resources")}>
              Explore Resources
            </Button>
          }
        />
      ) : (
        <FileGrid
          files={favoriteFiles}
          role="student"
          favorites={favorites}
          subjects={subjects}
          showSubjectBadge
          onPreview={openPreview}
          onDownload={downloadFile}
          onToggleFavorite={toggleFavorite}
        />
      )}
    </div>
  );
}
