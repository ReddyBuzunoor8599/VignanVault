import { BrowserRouter, Routes, Route, Navigate } from "react-router-dom";
import { AppProvider, useApp } from "./context/AppContext";
import { ToastContainer } from "./components/shared/ToastContainer";
import { LoginPage } from "./pages/LoginPage";
import { StudentLayout } from "./components/layout/StudentLayout";
import { FacultyLayout } from "./components/layout/FacultyLayout";
import { StudentOverview } from "./pages/student/StudentOverview";
import { StudentSubjects } from "./pages/student/StudentSubjects";
import { StudentExplorer } from "./pages/student/StudentExplorer";
import { StudentAllResources } from "./pages/student/StudentAllResources";
import { StudentRecentFiles } from "./pages/student/StudentRecentFiles";
import { StudentDownloads } from "./pages/student/StudentDownloads";
import { StudentFavorites } from "./pages/student/StudentFavorites";
import { FacultyOverview } from "./pages/faculty/FacultyOverview";
import { FacultySubjects } from "./pages/faculty/FacultySubjects";
import { FacultyManageResources } from "./pages/faculty/FacultyManageResources";
import { FacultyUploadPage } from "./pages/faculty/FacultyUploadPage";
import { FacultyRecentUploads } from "./pages/faculty/FacultyRecentUploads";
import { ProfilePage } from "./pages/shared/ProfilePage";
import { NotFoundPage } from "./pages/shared/NotFoundPage";

function ProtectedRoute({ allowedRole, children }) {
  const { user } = useApp();
  if (!user) {
    return <Navigate to="/login" replace />;
  }
  if (allowedRole && user.role !== allowedRole) {
    return <Navigate to={user.role === "faculty" ? "/faculty" : "/student"} replace />;
  }
  return children;
}

function RootRedirect() {
  const { user } = useApp();
  if (!user) return <Navigate to="/login" replace />;
  return <Navigate to={user.role === "faculty" ? "/faculty" : "/student"} replace />;
}

export default function App() {
  return (
    <AppProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/" element={<RootRedirect />} />
          <Route path="/login" element={<LoginPage />} />

          {/* Student Portal Routes (Read/Download Only) */}
          <Route
            path="/student"
            element={
              <ProtectedRoute allowedRole="student">
                <StudentLayout />
              </ProtectedRoute>
            }
          >
            <Route index element={<StudentOverview />} />
            <Route path="subjects" element={<StudentSubjects />} />
            <Route path="explorer" element={<StudentExplorer />} />
            <Route path="resources" element={<StudentAllResources />} />
            <Route path="recent" element={<StudentRecentFiles />} />
            <Route path="downloads" element={<StudentDownloads />} />
            <Route path="favorites" element={<StudentFavorites />} />
            <Route path="profile" element={<ProfilePage />} />
          </Route>

          {/* Faculty Workspace Routes (Assigned Subjects Management) */}
          <Route
            path="/faculty"
            element={
              <ProtectedRoute allowedRole="faculty">
                <FacultyLayout />
              </ProtectedRoute>
            }
          >
            <Route index element={<FacultyOverview />} />
            <Route path="subjects" element={<FacultySubjects />} />
            <Route path="manage" element={<FacultyManageResources />} />
            <Route path="upload" element={<FacultyUploadPage />} />
            <Route path="recent" element={<FacultyRecentUploads />} />
            <Route path="profile" element={<ProfilePage />} />
          </Route>

          <Route path="*" element={<NotFoundPage />} />
        </Routes>
        <ToastContainer />
      </BrowserRouter>
    </AppProvider>
  );
}
