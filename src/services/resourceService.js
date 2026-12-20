import { SUBJECTS } from "../data/mockAcademics";

/**
 * Resource query, search, and sorting helpers.
 * Mirrors the shape of a future REST service client.
 */

export function getSubjectsForStudent(branchId, yearId, semesterId) {
  return SUBJECTS.filter(
    (s) =>
      (!branchId || s.branchId === branchId) &&
      (!yearId || s.yearId === yearId) &&
      (!semesterId || s.semesterId === semesterId)
  );
}

export function getAssignedSubjectsForFaculty(facultyUser) {
  if (!facultyUser?.assignedSubjectIds) return [];
  return SUBJECTS.filter((s) => facultyUser.assignedSubjectIds.includes(s.id));
}

export function getLastUpdatedForSubject(subjectId, files) {
  const subjectFiles = files.filter((f) => f.subjectId === subjectId);
  if (subjectFiles.length === 0) return null;
  const sorted = [...subjectFiles].sort(
    (a, b) => new Date(b.uploadedAt) - new Date(a.uploadedAt)
  );
  return sorted[0].uploadedAt;
}

export function sortFiles(files, sortBy = "date", sortOrder = "desc") {
  const multiplier = sortOrder === "asc" ? 1 : -1;
  return [...files].sort((a, b) => {
    if (sortBy === "name") {
      return a.name.localeCompare(b.name) * multiplier;
    }
    if (sortBy === "type") {
      return a.type.localeCompare(b.type) * multiplier;
    }
    if (sortBy === "size") {
      return (a.size - b.size) * multiplier;
    }
    return (new Date(a.uploadedAt) - new Date(b.uploadedAt)) * multiplier;
  });
}

export function searchResources({ query, role, user, subjects, folders, files }) {
  const q = (query || "").trim().toLowerCase();
  if (!q) {
    return { subjects: [], folders: [], files: [] };
  }

  const scopedSubjects =
    role === "faculty"
      ? subjects.filter((s) => user?.assignedSubjectIds?.includes(s.id))
      : subjects;
  const scopedSubjectIds = new Set(scopedSubjects.map((s) => s.id));

  const matchedSubjects = scopedSubjects.filter(
    (s) =>
      s.name.toLowerCase().includes(q) ||
      s.shortName.toLowerCase().includes(q) ||
      s.code.toLowerCase().includes(q) ||
      s.facultyName.toLowerCase().includes(q)
  );

  const matchedFolders =
    role === "faculty"
      ? folders.filter(
          (f) =>
            scopedSubjectIds.has(f.subjectId) && f.name.toLowerCase().includes(q)
        )
      : [];

  const matchedFiles = files.filter((f) => {
    if (role === "faculty" && !scopedSubjectIds.has(f.subjectId)) return false;
    const subj = subjects.find((s) => s.id === f.subjectId);
    return (
      f.name.toLowerCase().includes(q) ||
      f.type.toLowerCase().includes(q) ||
      (f.topic || "").toLowerCase().includes(q) ||
      (f.uploadedBy || "").toLowerCase().includes(q) ||
      (subj?.name || "").toLowerCase().includes(q) ||
      (subj?.shortName || "").toLowerCase().includes(q)
    );
  });

  return {
    subjects: matchedSubjects.slice(0, 6),
    folders: matchedFolders.slice(0, 6),
    files: matchedFiles.slice(0, 12),
  };
}
