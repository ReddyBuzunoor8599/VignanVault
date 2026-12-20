import { createContext, useContext, useState, useCallback, useMemo } from "react";
import {
  INITIAL_FOLDERS,
  INITIAL_FILES,
  INITIAL_FAVORITES,
  INITIAL_DOWNLOADS,
} from "../data/mockResources";
import { INITIAL_NOTIFICATIONS } from "../data/mockUsers";
import { SUBJECTS } from "../data/mockAcademics";
import {
  getStoredUser,
  loginWithCredentials,
  registerStudentAccount,
  updateUserProfile,
  logoutSession,
} from "../services/authService";
import { getFileExtension } from "../lib/utils";

const AppContext = createContext(null);

export function AppProvider({ children }) {
  const [user, setUser] = useState(() => getStoredUser());
  const [folders, setFolders] = useState(INITIAL_FOLDERS);
  const [files, setFiles] = useState(INITIAL_FILES);
  const [favorites, setFavorites] = useState(INITIAL_FAVORITES);
  const [downloads, setDownloads] = useState(INITIAL_DOWNLOADS);
  const [notificationsByRole, setNotificationsByRole] = useState(INITIAL_NOTIFICATIONS);
  const [toasts, setToasts] = useState([]);
  const [isSearchOpen, setIsSearchOpen] = useState(false);
  const [previewFileId, setPreviewFileId] = useState(null);

  const addToast = useCallback(({ title, description = "", variant = "success" }) => {
    const id = `toast-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`;
    setToasts((prev) => [...prev, { id, title, description, variant }]);
    setTimeout(() => {
      setToasts((prev) => prev.filter((t) => t.id !== id));
    }, 3600);
  }, []);

  const dismissToast = useCallback((id) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
  }, []);

  const login = useCallback(
    async (role, email, password) => {
      const loggedUser = await loginWithCredentials(role, email, password);
      setUser(loggedUser);
      addToast({
        title: `Welcome back, ${loggedUser.name}`,
        description:
          role === "faculty"
            ? "Faculty workspace is ready."
            : "Student portal is ready.",
        variant: "success",
      });
      return loggedUser;
    },
    [addToast]
  );

  const signupStudent = useCallback(
    async (payload) => {
      const newUser = await registerStudentAccount(payload);
      setUser(newUser);
      addToast({
        title: `Welcome to VignanVault, ${newUser.name}`,
        description: "Your student account has been created.",
        variant: "success",
      });
      return newUser;
    },
    [addToast]
  );

  const updateProfile = useCallback(
    async (updates) => {
      const updated = await updateUserProfile(user, updates);
      setUser(updated);
      addToast({
        title: "Profile updated",
        description: "Your account details have been saved.",
        variant: "success",
      });
      return updated;
    },
    [user, addToast]
  );

  const logout = useCallback(() => {
    logoutSession();
    setUser(null);
    setPreviewFileId(null);
    setIsSearchOpen(false);
    addToast({
      title: "Signed out",
      description: "You have been signed out of VignanVault.",
      variant: "info",
    });
  }, [addToast]);

  const toggleFavorite = useCallback(
    (fileId) => {
      setFavorites((prev) => {
        const exists = prev.includes(fileId);
        const file = files.find((f) => f.id === fileId);
        addToast({
          title: exists ? "Removed from Favorites" : "Added to Favorites",
          description: file ? file.name : "",
          variant: "info",
        });
        return exists ? prev.filter((id) => id !== fileId) : [fileId, ...prev];
      });
    },
    [files, addToast]
  );

  const downloadFile = useCallback(
    (file) => {
      if (!file) return;
      const entry = {
        id: `dl-${Date.now()}-${Math.random().toString(36).slice(2, 5)}`,
        fileId: file.id,
        downloadedAt: new Date().toISOString(),
      };
      setDownloads((prev) => [entry, ...prev.filter((d) => d.fileId !== file.id)]);
      setFiles((prev) =>
        prev.map((f) =>
          f.id === file.id ? { ...f, downloads: (f.downloads || 0) + 1 } : f
        )
      );
      addToast({
        title: "Download started",
        description: file.name,
        variant: "success",
      });
    },
    [addToast]
  );

  const clearDownloads = useCallback(() => {
    setDownloads([]);
    addToast({
      title: "Download history cleared",
      description: "Your download list is now empty.",
      variant: "info",
    });
  }, [addToast]);

  const createFolder = useCallback(
    ({ subjectId, name, parentId = null }) => {
      const trimmed = name.trim();
      if (!trimmed) return null;
      const today = new Date().toISOString().split("T")[0];
      const newFolder = {
        id: `fld-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
        subjectId,
        name: trimmed,
        parentId,
        createdAt: today,
        updatedAt: today,
        createdBy: user?.name || "Faculty",
      };
      setFolders((prev) => [newFolder, ...prev]);
      addToast({
        title: "Folder created",
        description: `"${trimmed}" is ready.`,
        variant: "success",
      });
      return newFolder;
    },
    [user, addToast]
  );

  const renameFolder = useCallback(
    (folderId, newName) => {
      const trimmed = newName.trim();
      if (!trimmed) return;
      const today = new Date().toISOString().split("T")[0];
      setFolders((prev) =>
        prev.map((f) =>
          f.id === folderId ? { ...f, name: trimmed, updatedAt: today } : f
        )
      );
      addToast({
        title: "Folder renamed",
        description: `Renamed to "${trimmed}".`,
        variant: "success",
      });
    },
    [addToast]
  );

  const deleteFolder = useCallback(
    (folderId) => {
      const folder = folders.find((f) => f.id === folderId);
      const idsToDelete = new Set([folderId]);
      let added = true;
      while (added) {
        added = false;
        folders.forEach((f) => {
          if (f.parentId && idsToDelete.has(f.parentId) && !idsToDelete.has(f.id)) {
            idsToDelete.add(f.id);
            added = true;
          }
        });
      }
      setFolders((prev) => prev.filter((f) => !idsToDelete.has(f.id)));
      setFiles((prev) => prev.filter((f) => !idsToDelete.has(f.folderId)));
      addToast({
        title: "Folder deleted",
        description: folder ? `"${folder.name}" has been removed.` : "",
        variant: "info",
      });
    },
    [folders, addToast]
  );

  const uploadFiles = useCallback(
    ({ subjectId, folderId, uploadedItems, topic = "Course Material" }) => {
      const today = new Date().toISOString().split("T")[0];
      const newRecords = uploadedItems.map((item, index) => ({
        id: `file-${Date.now()}-${index}-${Math.random().toString(36).slice(2, 5)}`,
        name: item.name,
        subjectId,
        folderId: folderId || null,
        type: getFileExtension(item.name),
        size: item.size || 102400,
        uploadedAt: today,
        uploadedBy: user?.name || "Faculty",
        facultyId: user?.id || "fac-anitha",
        topic: item.topic || topic,
        downloads: 0,
        version: "v1.0",
        description: item.description || "Academic study material uploaded for students.",
      }));
      setFiles((prev) => [...newRecords, ...prev]);
      if (folderId) {
        setFolders((prev) =>
          prev.map((fld) =>
            fld.id === folderId ? { ...fld, updatedAt: today } : fld
          )
        );
      }
      addToast({
        title: `${newRecords.length} ${newRecords.length === 1 ? "file" : "files"} uploaded`,
        description: "Now available in the selected folder.",
        variant: "success",
      });
      return newRecords;
    },
    [user, addToast]
  );

  const replaceFile = useCallback(
    ({ fileId, newName, newSize, note }) => {
      const today = new Date().toISOString().split("T")[0];
      setFiles((prev) =>
        prev.map((f) => {
          if (f.id !== fileId) return f;
          const versionNum = parseFloat((f.version || "v1.0").replace(/^v/i, "")) || 1.0;
          const nextVersion = `v${(versionNum + 0.1).toFixed(1)}`;
          return {
            ...f,
            name: newName || f.name,
            type: getFileExtension(newName || f.name),
            size: newSize || f.size,
            uploadedAt: today,
            version: nextVersion,
            description: note ? `${note} (updated ${today})` : f.description,
          };
        })
      );
      addToast({
        title: "File updated",
        description: newName || "Resource replaced with the new version.",
        variant: "success",
      });
    },
    [addToast]
  );

  const deleteFile = useCallback(
    (fileId) => {
      const target = files.find((f) => f.id === fileId);
      setFiles((prev) => prev.filter((f) => f.id !== fileId));
      setFavorites((prev) => prev.filter((id) => id !== fileId));
      setDownloads((prev) => prev.filter((d) => d.fileId !== fileId));
      if (previewFileId === fileId) {
        setPreviewFileId(null);
      }
      addToast({
        title: "File deleted",
        description: target ? `"${target.name}" has been removed.` : "",
        variant: "info",
      });
    },
    [files, previewFileId, addToast]
  );

  const markAllNotificationsRead = useCallback(() => {
    if (!user?.role) return;
    setNotificationsByRole((prev) => ({
      ...prev,
      [user.role]: (prev[user.role] || []).map((n) => ({ ...n, unread: false })),
    }));
  }, [user]);

  const notifications = useMemo(
    () => (user?.role ? notificationsByRole[user.role] || [] : []),
    [user, notificationsByRole]
  );

  const previewFile = useMemo(
    () => files.find((f) => f.id === previewFileId) || null,
    [files, previewFileId]
  );

  const value = useMemo(
    () => ({
      user,
      subjects: SUBJECTS,
      folders,
      files,
      favorites,
      downloads,
      notifications,
      toasts,
      isSearchOpen,
      setIsSearchOpen,
      previewFile,
      openPreview: (file) =>
        setPreviewFileId(typeof file === "string" ? file : file?.id || null),
      closePreview: () => setPreviewFileId(null),
      login,
      signupStudent,
      updateProfile,
      logout,
      toggleFavorite,
      downloadFile,
      clearDownloads,
      createFolder,
      renameFolder,
      deleteFolder,
      uploadFiles,
      replaceFile,
      deleteFile,
      markAllNotificationsRead,
      addToast,
      dismissToast,
    }),
    [
      user,
      folders,
      files,
      favorites,
      downloads,
      notifications,
      toasts,
      isSearchOpen,
      previewFile,
      login,
      signupStudent,
      updateProfile,
      logout,
      toggleFavorite,
      downloadFile,
      clearDownloads,
      createFolder,
      renameFolder,
      deleteFolder,
      uploadFiles,
      replaceFile,
      deleteFile,
      markAllNotificationsRead,
      addToast,
      dismissToast,
    ]
  );

  return <AppContext.Provider value={value}>{children}</AppContext.Provider>;
}

export function useApp() {
  const ctx = useContext(AppContext);
  if (!ctx) {
    throw new Error("useApp must be used inside AppProvider");
  }
  return ctx;
}
