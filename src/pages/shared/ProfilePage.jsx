import { useState } from "react";
import {
  Mail,
  Calendar,
  Building2,
  BookOpen,
  IdCard,
  LogOut,
  Pencil,
  Check,
  X,
  Loader2,
  AlertCircle,
} from "lucide-react";
import { useNavigate } from "react-router-dom";
import { useApp } from "../../context/AppContext";
import { Badge } from "../../components/ui/badge";
import { Button } from "../../components/ui/button";
import { Input } from "../../components/ui/input";
import { Select } from "../../components/ui/select";
import { BRANCHES, ACADEMIC_YEARS } from "../../data/mockAcademics";
import { getInitials } from "../../lib/utils";
import {
  getAssignedSubjectsForFaculty,
} from "../../services/resourceService";

function buildInitialForm(user) {
  if (!user) return {};
  if (user.role === "faculty") {
    return {
      name: user.name || "",
      designation: user.designation || "",
      department: user.department || "",
      office: user.office || "",
    };
  }
  return {
    name: user.name || "",
    rollNumber: user.rollNumber || "",
    branchId: user.branchId || "cse",
    yearId: user.yearId || "y2",
    section: user.section || "",
  };
}

export function ProfilePage() {
  const { user, logout, updateProfile } = useApp();
  const navigate = useNavigate();

  const [isEditing, setIsEditing] = useState(false);
  const [form, setForm] = useState(() => buildInitialForm(user));
  const [error, setError] = useState("");
  const [isSaving, setIsSaving] = useState(false);

  if (!user) return null;
  const isFaculty = user.role === "faculty";
  const subjectList = isFaculty
    ? getAssignedSubjectsForFaculty(user)
    : [];

  const handleLogout = () => {
    logout();
    navigate("/login");
  };

  const startEditing = () => {
    setForm(buildInitialForm(user));
    setError("");
    setIsEditing(true);
  };

  const cancelEditing = () => {
    setError("");
    setIsEditing(false);
  };

  const handleSave = async (e) => {
    e.preventDefault();
    if (!form.name?.trim() || form.name.trim().length < 2) {
      setError("Full name must be at least 2 characters.");
      return;
    }
    if (!isFaculty && (!form.rollNumber?.trim() || form.rollNumber.trim().length < 4)) {
      setError("Please enter a valid roll number.");
      return;
    }
    setError("");
    setIsSaving(true);
    try {
      await updateProfile(form);
      setIsEditing(false);
    } catch (err) {
      setError(err?.message || "Failed to save profile changes.");
    } finally {
      setIsSaving(false);
    }
  };

  return (
    <div className={`space-y-6 animate-fade-in ${isFaculty ? "max-w-4xl" : "max-w-2xl"}`}>
      <div>
        <h1 className="text-2xl font-semibold tracking-tight text-slate-900">
          Profile
        </h1>
        <p className="mt-1 text-sm text-slate-500">
          {isFaculty
            ? "Manage your VignanVault account details and view your assigned subjects."
            : "Manage your VignanVault account details."}
        </p>
      </div>

      {/* Identity Card */}
      <div className="rounded-2xl border border-slate-200/80 bg-white p-6 shadow-card flex flex-col sm:flex-row sm:items-center justify-between gap-5">
        <div className="flex items-center gap-4">
          <div className="flex h-16 w-16 shrink-0 items-center justify-center rounded-2xl bg-brand-600 text-lg font-semibold text-white shadow-sm">
            {getInitials(user.name)}
          </div>
          <div>
            <div className="flex items-center flex-wrap gap-2">
              <h2 className="text-lg font-semibold text-slate-900">{user.name}</h2>
              <Badge variant="brand">{isFaculty ? "Faculty" : "Student"}</Badge>
            </div>
            <p className="mt-0.5 text-xs text-slate-500">
              {isFaculty
                ? `${user.designation} • ${user.department}`
                : `${user.branchName} • ${user.yearLabel}${user.section ? ` (${user.section})` : ""}`}
            </p>
          </div>
        </div>
        <div className="flex items-center gap-2 shrink-0">
          {!isEditing && (
            <Button variant="primary" size="sm" onClick={startEditing}>
              <Pencil className="h-3.5 w-3.5" />
              Edit Profile
            </Button>
          )}
          <Button variant="secondary" size="sm" onClick={handleLogout}>
            <LogOut className="h-3.5 w-3.5" />
            Sign Out
          </Button>
        </div>
      </div>

      <div className={`grid grid-cols-1 gap-5 ${isFaculty ? "md:grid-cols-2" : ""}`}>
        {/* Account Details / Edit Form */}
        <div className="rounded-xl border border-slate-200/80 bg-white p-5 shadow-card space-y-4">
          <div className="flex items-center justify-between">
            <h3 className="text-sm font-semibold text-slate-900">
              {isEditing ? "Edit Account Details" : "Account Details"}
            </h3>
            {!isEditing && (
              <button
                type="button"
                onClick={startEditing}
                className="inline-flex items-center gap-1 text-xs font-medium text-brand-600 hover:text-brand-700"
              >
                <Pencil className="h-3 w-3" />
                Edit
              </button>
            )}
          </div>

          {!isEditing ? (
            <dl className="space-y-3 text-xs">
              <div className="flex items-center gap-3">
                <Mail className="h-4 w-4 text-slate-400 shrink-0" />
                <div>
                  <dt className="text-[11px] text-slate-400">Institutional Email</dt>
                  <dd className="font-medium text-slate-800">{user.email}</dd>
                </div>
              </div>
              <div className="flex items-center gap-3">
                <IdCard className="h-4 w-4 text-slate-400 shrink-0" />
                <div>
                  <dt className="text-[11px] text-slate-400">
                    {isFaculty ? "Employee ID" : "Roll Number"}
                  </dt>
                  <dd className="font-medium text-slate-800">
                    {isFaculty ? user.employeeId : user.rollNumber}
                  </dd>
                </div>
              </div>
              <div className="flex items-center gap-3">
                <Building2 className="h-4 w-4 text-slate-400 shrink-0" />
                <div>
                  <dt className="text-[11px] text-slate-400">
                    {isFaculty ? "Office Location" : "Branch & Year"}
                  </dt>
                  <dd className="font-medium text-slate-800">
                    {isFaculty
                      ? user.office || "—"
                      : `${user.branchCode} • ${user.yearLabel}${user.section ? ` (${user.section})` : ""}`}
                  </dd>
                </div>
              </div>
              <div className="flex items-center gap-3">
                <Calendar className="h-4 w-4 text-slate-400 shrink-0" />
                <div>
                  <dt className="text-[11px] text-slate-400">Member Since</dt>
                  <dd className="font-medium text-slate-800">{user.joinedDate}</dd>
                </div>
              </div>
            </dl>
          ) : (
            <form onSubmit={handleSave} className="space-y-3.5" noValidate>
              <div>
                <label className="block text-[11px] font-medium text-slate-600 mb-1">
                  Full Name
                </label>
                <Input
                  value={form.name}
                  onChange={(e) => setForm((p) => ({ ...p, name: e.target.value }))}
                  placeholder="Enter full name"
                />
              </div>

              {isFaculty ? (
                <>
                  <div>
                    <label className="block text-[11px] font-medium text-slate-600 mb-1">
                      Designation
                    </label>
                    <Input
                      value={form.designation}
                      onChange={(e) =>
                        setForm((p) => ({ ...p, designation: e.target.value }))
                      }
                      placeholder="e.g., Associate Professor"
                    />
                  </div>
                  <div>
                    <label className="block text-[11px] font-medium text-slate-600 mb-1">
                      Department
                    </label>
                    <Input
                      value={form.department}
                      onChange={(e) =>
                        setForm((p) => ({ ...p, department: e.target.value }))
                      }
                      placeholder="Department name"
                    />
                  </div>
                  <div>
                    <label className="block text-[11px] font-medium text-slate-600 mb-1">
                      Office Location
                    </label>
                    <Input
                      value={form.office}
                      onChange={(e) =>
                        setForm((p) => ({ ...p, office: e.target.value }))
                      }
                      placeholder="e.g., Block A, Room 308"
                    />
                  </div>
                </>
              ) : (
                <>
                  <div className="grid grid-cols-2 gap-3">
                    <div>
                      <label className="block text-[11px] font-medium text-slate-600 mb-1">
                        Roll Number
                      </label>
                      <Input
                        value={form.rollNumber}
                        className="uppercase"
                        onChange={(e) =>
                          setForm((p) => ({ ...p, rollNumber: e.target.value }))
                        }
                        placeholder="2301A0512"
                      />
                    </div>
                    <div>
                      <label className="block text-[11px] font-medium text-slate-600 mb-1">
                        Section
                      </label>
                      <Input
                        value={form.section}
                        onChange={(e) =>
                          setForm((p) => ({ ...p, section: e.target.value }))
                        }
                        placeholder="e.g., Section A"
                      />
                    </div>
                  </div>
                  <div className="grid grid-cols-2 gap-3">
                    <div>
                      <label className="block text-[11px] font-medium text-slate-600 mb-1">
                        Branch
                      </label>
                      <Select
                        className="w-full text-xs"
                        value={form.branchId}
                        onChange={(e) =>
                          setForm((p) => ({ ...p, branchId: e.target.value }))
                        }
                      >
                        {BRANCHES.map((b) => (
                          <option key={b.id} value={b.id}>
                            {b.code}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <label className="block text-[11px] font-medium text-slate-600 mb-1">
                        Year
                      </label>
                      <Select
                        className="w-full text-xs"
                        value={form.yearId}
                        onChange={(e) =>
                          setForm((p) => ({ ...p, yearId: e.target.value }))
                        }
                      >
                        {ACADEMIC_YEARS.map((y) => (
                          <option key={y.id} value={y.id}>
                            {y.shortLabel}
                          </option>
                        ))}
                      </Select>
                    </div>
                  </div>
                </>
              )}

              <div className="rounded-lg bg-slate-50 border border-slate-100 px-3 py-2 text-[11px] text-slate-500">
                Email (<span className="font-medium text-slate-700">{user.email}</span>) and{" "}
                {isFaculty ? "Employee ID" : "sign-in identity"} stay fixed.
              </div>

              {error && (
                <div
                  role="alert"
                  className="flex items-center gap-2 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700"
                >
                  <AlertCircle className="h-3.5 w-3.5 shrink-0" />
                  <span>{error}</span>
                </div>
              )}

              <div className="flex items-center justify-end gap-2 pt-2 border-t border-slate-100">
                <Button
                  variant="secondary"
                  size="sm"
                  onClick={cancelEditing}
                  disabled={isSaving}
                >
                  <X className="h-3.5 w-3.5" />
                  Cancel
                </Button>
                <Button type="submit" variant="primary" size="sm" disabled={isSaving}>
                  {isSaving ? (
                    <>
                      <Loader2 className="h-3.5 w-3.5 animate-spin" />
                      Saving...
                    </>
                  ) : (
                    <>
                      <Check className="h-3.5 w-3.5" />
                      Save Changes
                    </>
                  )}
                </Button>
              </div>
            </form>
          )}
        </div>

        {/* Subjects Card (Faculty only) */}
        {isFaculty && (
          <div className="rounded-xl border border-slate-200/80 bg-white p-5 shadow-card space-y-4">
            <div className="flex items-center gap-2">
              <BookOpen className="h-4 w-4 text-brand-600" />
              <h3 className="text-sm font-semibold text-slate-900">
                Assigned Subjects ({subjectList.length})
              </h3>
            </div>
            {subjectList.length === 0 ? (
              <p className="text-xs text-slate-500">
                No subjects are assigned to your account yet.
              </p>
            ) : (
              <div className="flex flex-wrap gap-2">
                {subjectList.map((s) => (
                  <Badge key={s.id} variant="outline" className="py-1 px-2.5 text-xs">
                    {s.code} • {s.name}
                  </Badge>
                ))}
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
