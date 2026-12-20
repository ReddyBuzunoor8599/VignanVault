import { Outlet } from "react-router-dom";
import {
  LayoutDashboard,
  BookOpen,
  FolderArchive,
  Clock,
  Download,
  Heart,
  User,
} from "lucide-react";
import { AppShell } from "./AppShell";
import { useApp } from "../../context/AppContext";
import { FilePreviewModal } from "../shared/FilePreviewModal";
import { GlobalSearchModal } from "../shared/GlobalSearchModal";

export function StudentLayout() {
  const { user, favorites, downloads } = useApp();

  const navItems = [
    { label: "Overview", to: "/student", icon: LayoutDashboard, end: true },
    { label: "My Subjects", to: "/student/subjects", icon: BookOpen },
    { label: "All Resources", to: "/student/resources", icon: FolderArchive },
    { label: "Recent Files", to: "/student/recent", icon: Clock },
    { label: "Downloads", to: "/student/downloads", icon: Download, badge: downloads.length },
    { label: "Favorites", to: "/student/favorites", icon: Heart, badge: favorites.length },
    { label: "Profile", to: "/student/profile", icon: User },
  ];

  return (
    <>
      <AppShell
        navItems={navItems}
        roleLabel="Student Portal"
        roleSubLabel={`${user?.branchCode} • Sem ${user?.semesterLabel}`}
        headerMeta={`${user?.branchName}  •  ${user?.yearLabel}  •  Semester ${user?.semesterLabel}`}
      >
        <Outlet />
      </AppShell>
      {/* Students strictly have preview/download/favorite only — no replace/delete handlers */}
      <FilePreviewModal />
      <GlobalSearchModal />
    </>
  );
}
