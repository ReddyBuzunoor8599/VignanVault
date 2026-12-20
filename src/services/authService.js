import { DEMO_USERS } from "../data/mockUsers";
import { getBranchById, getYearById } from "../data/mockAcademics";

const SESSION_KEY = "vignanvault_session";
const STUDENTS_KEY = "vignanvault_registered_students";
const PROFILE_OVERRIDES_KEY = "vignanvault_profile_overrides";

const DEFAULT_PASSWORDS = {
  [DEMO_USERS.student.email.toLowerCase()]: "vignan2026",
  [DEMO_USERS.faculty.email.toLowerCase()]: "vignan2026",
};

function readRegisteredStudents() {
  try {
    const raw = localStorage.getItem(STUDENTS_KEY);
    const parsed = raw ? JSON.parse(raw) : [];
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

function saveRegisteredStudents(list) {
  try {
    localStorage.setItem(STUDENTS_KEY, JSON.stringify(list));
  } catch {
    // Ignore storage errors
  }
}

function readProfileOverrides() {
  try {
    const raw = localStorage.getItem(PROFILE_OVERRIDES_KEY);
    const parsed = raw ? JSON.parse(raw) : {};
    return parsed && typeof parsed === "object" ? parsed : {};
  } catch {
    return {};
  }
}

function saveProfileOverrides(overrides) {
  try {
    localStorage.setItem(PROFILE_OVERRIDES_KEY, JSON.stringify(overrides));
  } catch {
    // Ignore storage errors
  }
}

function applyOverrides(user) {
  if (!user) return null;
  const overrides = readProfileOverrides();
  const key = user.email?.toLowerCase();
  const patch = key ? overrides[key] : null;
  return patch ? { ...user, ...patch } : user;
}

function sanitizeUser(user) {
  if (!user) return null;
  const { password, ...safeUser } = user;
  return safeUser;
}

export function getStoredUser() {
  try {
    const raw = localStorage.getItem(SESSION_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw);
    if (!parsed?.role || !parsed?.email) return null;

    const emailLower = parsed.email.toLowerCase();
    if (parsed.role === "faculty" && emailLower === DEMO_USERS.faculty.email.toLowerCase()) {
      return applyOverrides(sanitizeUser(DEMO_USERS.faculty));
    }
    if (parsed.role === "student") {
      if (emailLower === DEMO_USERS.student.email.toLowerCase()) {
        return applyOverrides(sanitizeUser(DEMO_USERS.student));
      }
      const match = readRegisteredStudents().find(
        (s) => s.email.toLowerCase() === emailLower
      );
      return sanitizeUser(match) || null;
    }
    return null;
  } catch {
    return null;
  }
}

function persistSession(user) {
  try {
    localStorage.setItem(
      SESSION_KEY,
      JSON.stringify({ role: user.role, email: user.email })
    );
  } catch {
    // Ignore storage errors
  }
}

/**
 * Authenticates a student or faculty member.
 * Unlimited failed login attempts are allowed — no lockout or cooldown is ever applied.
 */
export async function loginWithCredentials(role, email, password) {
  await new Promise((resolve) => setTimeout(resolve, 320));
  const normalizedEmail = (email || "").trim().toLowerCase();
  const enteredPassword = password || "";

  if (role === "faculty") {
    const facultyEmail = DEMO_USERS.faculty.email.toLowerCase();
    if (
      normalizedEmail !== facultyEmail ||
      enteredPassword !== DEFAULT_PASSWORDS[facultyEmail]
    ) {
      throw new Error("Incorrect email or password. Please try again.");
    }
    const safeUser = applyOverrides(sanitizeUser(DEMO_USERS.faculty));
    persistSession(safeUser);
    return safeUser;
  }

  // Student login: check default student account first, then newly registered accounts
  const defaultStudentEmail = DEMO_USERS.student.email.toLowerCase();
  if (normalizedEmail === defaultStudentEmail) {
    if (enteredPassword !== DEFAULT_PASSWORDS[defaultStudentEmail]) {
      throw new Error("Incorrect email or password. Please try again.");
    }
    const safeUser = applyOverrides(sanitizeUser(DEMO_USERS.student));
    persistSession(safeUser);
    return safeUser;
  }

  const students = readRegisteredStudents();
  const found = students.find((s) => s.email.toLowerCase() === normalizedEmail);
  if (!found || found.password !== enteredPassword) {
    throw new Error("Incorrect email or password. Please try again.");
  }

  const safeUser = sanitizeUser(found);
  persistSession(safeUser);
  return safeUser;
}

/**
 * Registers a new student account and starts their session immediately.
 */
export async function registerStudentAccount({
  name,
  email,
  rollNumber,
  branchId,
  yearId,
  semesterId,
  password,
}) {
  await new Promise((resolve) => setTimeout(resolve, 360));
  const normalizedEmail = (email || "").trim().toLowerCase();
  const existing = readRegisteredStudents();

  if (
    normalizedEmail === DEMO_USERS.student.email.toLowerCase() ||
    normalizedEmail === DEMO_USERS.faculty.email.toLowerCase() ||
    existing.some((s) => s.email.toLowerCase() === normalizedEmail)
  ) {
    throw new Error("An account with this email already exists. Please sign in instead.");
  }

  const branch = getBranchById(branchId);
  const year = getYearById(yearId);
  const joinedDate = new Date().toLocaleDateString("en-IN", {
    month: "short",
    year: "numeric",
  });

  const newStudent = {
    id: `stu-${Date.now()}`,
    role: "student",
    name: name.trim(),
    email: normalizedEmail,
    rollNumber: rollNumber.trim().toUpperCase(),
    branchId: branch.id,
    branchCode: branch.code,
    branchName: branch.name,
    yearId: year.id,
    yearLabel: year.label,
    semesterId,
    semesterLabel: semesterId,
    section: "",
    phone: "",
    joinedDate,
    password,
  };

  saveRegisteredStudents([newStudent, ...existing]);
  const safeUser = sanitizeUser(newStudent);
  persistSession(safeUser);
  return safeUser;
}

export async function updateUserProfile(currentUser, updates) {
  await new Promise((resolve) => setTimeout(resolve, 200));
  if (!currentUser) throw new Error("No active account.");

  const emailLower = currentUser.email.toLowerCase();
  let nextFields = {};

  if (currentUser.role === "faculty") {
    nextFields = {
      name: (updates.name || "").trim(),
      designation: (updates.designation || "").trim(),
      department: (updates.department || "").trim(),
      office: (updates.office || "").trim(),
      phone: (updates.phone || "").trim(),
    };
  } else {
    const branch = getBranchById(updates.branchId || currentUser.branchId);
    const year = getYearById(updates.yearId || currentUser.yearId);
    nextFields = {
      name: (updates.name || "").trim(),
      rollNumber: (updates.rollNumber || "").trim().toUpperCase(),
      branchId: branch.id,
      branchCode: branch.code,
      branchName: branch.name,
      yearId: year.id,
      yearLabel: year.label,
      semesterId: updates.semesterId || currentUser.semesterId,
      semesterLabel: updates.semesterId || currentUser.semesterLabel,
      section: (updates.section || "").trim(),
      phone: (updates.phone || "").trim(),
    };
  }

  const updatedUser = { ...currentUser, ...nextFields };

  // Update registered student record if applicable, otherwise save override for default account
  const students = readRegisteredStudents();
  const idx = students.findIndex((s) => s.email.toLowerCase() === emailLower);
  if (idx !== -1) {
    students[idx] = { ...students[idx], ...nextFields };
    saveRegisteredStudents(students);
  } else {
    const overrides = readProfileOverrides();
    overrides[emailLower] = { ...(overrides[emailLower] || {}), ...nextFields };
    saveProfileOverrides(overrides);
  }

  return sanitizeUser(updatedUser);
}

export function logoutSession() {
  try {
    localStorage.removeItem(SESSION_KEY);
  } catch {
    // Ignore
  }
}
