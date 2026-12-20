import { useState } from "react";
import { Outlet } from "react-router-dom";
import {
  LayoutDashboard,
  BookOpen,
  FolderKanban,
  UploadCloud,
  History,
  User,
} from "lucide-react";
import { AppShell } from "./AppShell";
import { useApp } from "../../context/AppContext";
import { FilePreviewModal } from "../shared/FilePreviewModal";
import { GlobalSearchModal } from "../shared/GlobalSearchModal";
import { ReplaceFileModal } from "../faculty/ReplaceFileModal";
import { ConfirmDialog } from "../shared/ConfirmDialog";

export function FacultyLayout() {
  const { user, replaceFile, deleteFile } = useApp();
  const [replaceTarget, setReplaceTarget] = useState(null);
  const [deleteTarget, setDeleteTarget] = useState(null);

  const navItems = [
    { label: "Overview", to: "/faculty", icon: LayoutDashboard, end: true },
    { label: "My Subjects", to: "/faculty/subjects", icon: BookOpen },
    { label: "Manage Resources", to: "/faculty/manage", icon: FolderKanban },
    { label: "Upload Files", to: "/faculty/upload", icon: UploadCloud },
    { label: "Recent Uploads", to: "/faculty/recent", icon: History },
    { label: "Profile", to: "/faculty/profile", icon: User },
  ];

  return (
    <>
      <AppShell
        navItems={navItems}
        roleLabel="Faculty Workspace"
        roleSubLabel={`${user?.branchCode} • ${user?.assignedSubjectIds?.length || 0} subjects`}
        headerMeta={`${user?.designation || "Faculty"}  •  Department of ${user?.department || "CSE"}`}
      >
        <Outlet />
      </AppShell>

      <FilePreviewModal
        onRequestReplace={(file) => setReplaceTarget(file)}
        onRequestDelete={(file) => setDeleteTarget(file)}
      />
      <GlobalSearchModal />

      <ReplaceFileModal
        open={Boolean(replaceTarget)}
        onClose={() => setReplaceTarget(null)}
        file={replaceTarget}
        onReplace={(payload) => replaceFile(payload)}
      />

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        onClose={() => setDeleteTarget(null)}
        destructive
        title="Delete Resource"
        description={`Are you sure you want to delete "${deleteTarget?.name}"?`}
        confirmLabel="Delete File"
        onConfirm={() => {
          if (deleteTarget) deleteFile(deleteTarget.id);
        }}
      />
    </>
  );
}
