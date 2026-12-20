# VignanVault — College Academic File Management Platform (Frontend)

Modern, responsive college-wide academic resource management platform built with **React**, **JavaScript (JSX)**, **HTML**, **CSS (Tailwind CSS)**, **Vite**, **React Router**, and **Lucide React**.

> **Phase 1 (Frontend Only):** All authentication, uploads, folder changes, downloads, and notifications are simulated in local frontend state using centralized mock data. No backend or database is connected yet.

## Tech Stack

- **React 18** (JavaScript / `.jsx` — no TypeScript)
- **Vite 5**
- **Tailwind CSS 3** (clean minimal SaaS styling, custom deep navy/indigo `brand` palette)
- **React Router v6**
- **Lucide React** icons

## Folder Structure

```text
src/
  data/          # Centralized mock data (branches, years, semesters, subjects, users, folders, files)
  services/      # Simulated auth & resource query/search/sort layer (future Spring Boot API boundary)
  context/       # AppContext state (auth session, folders, files, favorites, downloads, toasts)
  lib/           # Utility helpers (cn, file size/date formatting, extension validation)
  components/
    ui/          # Reusable UI primitives (Button, Card, Badge, Input, Select, Dialog, Progress, etc.)
    shared/      # Logo, FileTypeIcon, SubjectCard, FolderCard, FileGrid, FileRow, Breadcrumbs, Search, Preview
    layout/      # Responsive AppShell, StudentLayout, FacultyLayout
    faculty/     # UploadModal (drag-and-drop multi-file), FolderModal, ReplaceFileModal
  pages/
    LoginPage.jsx
    student/     # Overview, Subjects, Explorer, All Resources, Recent Files, Downloads, Favorites
    faculty/     # Overview, Subjects, Manage Resources, Upload Page, Recent Uploads
    shared/      # ProfilePage, NotFoundPage
```

## Getting Started

1. Make sure **Node.js (LTS)** is installed:
   ```powershell
   winget install --id OpenJS.NodeJS.LTS -e
   ```
   *(Restart your terminal after installation so `node` and `npm` are on `PATH`.)*

2. Install dependencies:
   ```powershell
   npm install
   ```

3. Run the development server:
   ```powershell
   npm run dev
   ```

4. Build for production:
   ```powershell
   npm run build
   ```

## Demo Login Accounts

- **Student Demo:** `nikhil.sharma@vignan.edu.in` (CSE, 2nd Year, Semester 2-1) — Read, preview, download, and favorite access only.
- **Faculty Demo:** `anitha.rao@vignan.edu.in` (Dr. Anitha Rao) — Manages 4 assigned subjects (Computer Networks, Operating Systems, Computer Networks Lab, Compiler Design) with full folder and file management controls.

Any password with 4+ characters works in demo mode.

## Key Features Implemented

- **Role-based Login & Routing:** Dedicated student and faculty layouts with route guards.
- **Student Portal:** Overview dashboard, Branch → Year → Semester subject browser, Google Drive-inspired file explorer with breadcrumbs/sorting/grid+list views, global search (`Ctrl+K`), favorites, and simulated download history.
- **Faculty Workspace:** Assigned-subjects overview with demo storage usage, resource manager with folder create/rename/delete, multi-file drag-and-drop upload panel (supporting PDF, DOC, DOCX, PPT, PPTX, XLS, XLSX, TXT, CSV, ZIP, RAR, JPG, JPEG, PNG, MP4, MP3), progress simulation, file replace, and delete confirmation dialogs.
- **UI Role Enforcement:** Students never see upload, rename, replace, or delete controls. Faculty are strictly scoped to their assigned subjects.
