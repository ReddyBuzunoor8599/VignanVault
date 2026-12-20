import { useState, useMemo } from "react";
import { useNavigate } from "react-router-dom";
import { BookOpen, Search } from "lucide-react";
import { useApp } from "../../context/AppContext";
import {
  BRANCHES,
  ACADEMIC_YEARS,
  SEMESTERS,
} from "../../data/mockAcademics";
import { getLastUpdatedForSubject } from "../../services/resourceService";
import { SubjectCard } from "../../components/shared/SubjectCard";
import { Select } from "../../components/ui/select";
import { Input } from "../../components/ui/input";
import { EmptyState } from "../../components/ui/empty-state";
import { cn } from "../../lib/utils";

export function StudentSubjects() {
  const { user, subjects, folders, files } = useApp();
  const navigate = useNavigate();

  const [branchId, setBranchId] = useState(user?.branchId || "cse");
  const [yearId, setYearId] = useState(user?.yearId || "y2");
  const [semesterId, setSemesterId] = useState(user?.semesterId || "2-1");
  const [typeFilter, setTypeFilter] = useState("all");
  const [query, setQuery] = useState("");

  const availableSemesters = useMemo(
    () => SEMESTERS.filter((s) => s.yearId === yearId),
    [yearId]
  );

  const handleYearChange = (nextYearId) => {
    setYearId(nextYearId);
    const firstSem = SEMESTERS.find((s) => s.yearId === nextYearId);
    if (firstSem) setSemesterId(firstSem.id);
  };

  const filteredSubjects = useMemo(() => {
    return subjects.filter((s) => {
      if (s.branchId !== branchId) return false;
      if (s.yearId !== yearId) return false;
      if (s.semesterId !== semesterId) return false;
      if (typeFilter !== "all" && s.type.toLowerCase() !== typeFilter) return false;
      if (query.trim()) {
        const q = query.toLowerCase();
        return (
          s.name.toLowerCase().includes(q) ||
          s.code.toLowerCase().includes(q) ||
          s.shortName.toLowerCase().includes(q) ||
          s.facultyName.toLowerCase().includes(q)
        );
      }
      return true;
    });
  }, [subjects, branchId, yearId, semesterId, typeFilter, query]);

  return (
    <div className="space-y-6 animate-fade-in">
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight text-slate-900">
            Academic Subjects
          </h1>
          <p className="mt-1 text-sm text-slate-500">
            Browse subjects by branch, academic year, and semester. Click any subject to open its file explorer.
          </p>
        </div>
      </div>

      {/* Filters Toolbar */}
      <div className="rounded-xl border border-slate-200/80 bg-white p-4 shadow-card space-y-3">
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
          <div>
            <label className="block text-[11px] font-medium text-slate-500 mb-1">
              Branch
            </label>
            <Select
              className="w-full"
              value={branchId}
              onChange={(e) => setBranchId(e.target.value)}
            >
              {BRANCHES.map((b) => (
                <option key={b.id} value={b.id}>
                  {b.code} — {b.name}
                </option>
              ))}
            </Select>
          </div>
          <div>
            <label className="block text-[11px] font-medium text-slate-500 mb-1">
              Academic Year
            </label>
            <Select
              className="w-full"
              value={yearId}
              onChange={(e) => handleYearChange(e.target.value)}
            >
              {ACADEMIC_YEARS.map((y) => (
                <option key={y.id} value={y.id}>
                  {y.label}
                </option>
              ))}
            </Select>
          </div>
          <div>
            <label className="block text-[11px] font-medium text-slate-500 mb-1">
              Semester
            </label>
            <Select
              className="w-full"
              value={semesterId}
              onChange={(e) => setSemesterId(e.target.value)}
            >
              {availableSemesters.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.label}
                </option>
              ))}
            </Select>
          </div>
          <div>
            <label className="block text-[11px] font-medium text-slate-500 mb-1">
              Filter Subject
            </label>
            <div className="relative">
              <Search className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 h-3.5 w-3.5 text-slate-400" />
              <Input
                value={query}
                onChange={(e) => setQuery(e.target.value)}
                placeholder="Name, code, faculty..."
                className="pl-8"
              />
            </div>
          </div>
        </div>

        <div className="flex items-center justify-between pt-2 border-t border-slate-100">
          <div className="inline-flex items-center rounded-lg bg-slate-100 p-0.5">
            {[
              { id: "all", label: "All" },
              { id: "theory", label: "Theory" },
              { id: "lab", label: "Labs" },
            ].map((tab) => (
              <button
                key={tab.id}
                type="button"
                onClick={() => setTypeFilter(tab.id)}
                className={cn(
                  "rounded-md px-3 py-1 text-xs font-medium transition-all",
                  typeFilter === tab.id
                    ? "bg-white text-slate-900 shadow-sm"
                    : "text-slate-500 hover:text-slate-800"
                )}
              >
                {tab.label}
              </button>
            ))}
          </div>
          <span className="text-xs text-slate-500 tabular-nums">
            {filteredSubjects.length}{" "}
            {filteredSubjects.length === 1 ? "subject" : "subjects"} found
          </span>
        </div>
      </div>

      {/* Subject Cards Grid */}
      {filteredSubjects.length === 0 ? (
        <EmptyState
          icon={BookOpen}
          title="No subjects found for this filter"
          description="Try switching back to CSE • 2nd Year • Semester 2-1 to view the complete set of seeded sample courses."
        />
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4">
          {filteredSubjects.map((subject) => (
            <SubjectCard
              key={subject.id}
              subject={subject}
              fileCount={files.filter((f) => f.subjectId === subject.id).length}
              folderCount={folders.filter((f) => f.subjectId === subject.id).length}
              lastUpdated={getLastUpdatedForSubject(subject.id, files)}
              onClick={() => navigate(`/student/explorer?subject=${subject.id}`)}
            />
          ))}
        </div>
      )}
    </div>
  );
}
