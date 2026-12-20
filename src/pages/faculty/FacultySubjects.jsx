import { useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { FolderOpen, UploadCloud } from "lucide-react";
import { useApp } from "../../context/AppContext";
import {
  getAssignedSubjectsForFaculty,
  getLastUpdatedForSubject,
} from "../../services/resourceService";
import { SubjectCard } from "../../components/shared/SubjectCard";
import { Button } from "../../components/ui/button";
import { UploadModal } from "../../components/faculty/UploadModal";

export function FacultySubjects() {
  const { user, folders, files } = useApp();
  const navigate = useNavigate();
  const [uploadSubjectId, setUploadSubjectId] = useState("");

  const assignedSubjects = useMemo(
    () => getAssignedSubjectsForFaculty(user),
    [user]
  );

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight text-slate-900">
            My Assigned Subjects
          </h1>
          <p className="mt-1 text-sm text-slate-500">
            Only courses assigned to {user?.name} ({user?.employeeId}) appear here.
          </p>
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4">
        {assignedSubjects.map((subject) => (
          <SubjectCard
            key={subject.id}
            subject={subject}
            showFaculty={false}
            fileCount={files.filter((f) => f.subjectId === subject.id).length}
            folderCount={folders.filter((f) => f.subjectId === subject.id).length}
            lastUpdated={getLastUpdatedForSubject(subject.id, files)}
            onClick={() => navigate(`/faculty/manage?subject=${subject.id}`)}
            actionSlot={
              <div className="grid grid-cols-2 gap-2">
                <Button
                  variant="secondary"
                  size="xs"
                  className="w-full"
                  onClick={() => navigate(`/faculty/manage?subject=${subject.id}`)}
                >
                  <FolderOpen className="h-3.5 w-3.5" />
                  Manage
                </Button>
                <Button
                  variant="subtle"
                  size="xs"
                  className="w-full"
                  onClick={() => setUploadSubjectId(subject.id)}
                >
                  <UploadCloud className="h-3.5 w-3.5" />
                  Upload
                </Button>
              </div>
            }
          />
        ))}
      </div>

      <UploadModal
        open={Boolean(uploadSubjectId)}
        onClose={() => setUploadSubjectId("")}
        assignedSubjects={assignedSubjects}
        initialSubjectId={uploadSubjectId}
      />
    </div>
  );
}
