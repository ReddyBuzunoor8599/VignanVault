import { useState, useMemo } from "react";
import { useNavigate } from "react-router-dom";
import {
  GraduationCap,
  Briefcase,
  ArrowRight,
  Lock,
  Mail,
  User,
  IdCard,
  CheckCircle2,
  Eye,
  EyeOff,
  Loader2,
  AlertCircle,
} from "lucide-react";
import { Logo } from "../components/shared/Logo";
import { Button } from "../components/ui/button";
import { Input } from "../components/ui/input";
import { Select } from "../components/ui/select";
import { Dialog } from "../components/ui/dialog";
import { BRANCHES, ACADEMIC_YEARS, SEMESTERS } from "../data/mockAcademics";
import { useApp } from "../context/AppContext";
import { cn } from "../lib/utils";

export function LoginPage() {
  const [role, setRole] = useState("student");
  const [authMode, setAuthMode] = useState("login"); // "login" | "signup" (student only)

  // Login form state
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);

  // Student Sign Up form state
  const [fullName, setFullName] = useState("");
  const [signupEmail, setSignupEmail] = useState("");
  const [rollNumber, setRollNumber] = useState("");
  const [branchId, setBranchId] = useState("cse");
  const [yearId, setYearId] = useState("y2");
  const [semesterId, setSemesterId] = useState("2-1");
  const [signupPassword, setSignupPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [showSignupPassword, setShowSignupPassword] = useState(false);

  const [error, setError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [forgotOpen, setForgotOpen] = useState(false);
  const [resetEmail, setResetEmail] = useState("");
  const [resetSent, setResetSent] = useState(false);

  const { login, signupStudent } = useApp();
  const navigate = useNavigate();

  const availableSemesters = useMemo(
    () => SEMESTERS.filter((s) => s.yearId === yearId),
    [yearId]
  );

  const handleRoleSwitch = (nextRole) => {
    setRole(nextRole);
    setError("");
    if (nextRole === "faculty") {
      setAuthMode("login");
    }
  };

  const handleModeSwitch = (nextMode) => {
    setAuthMode(nextMode);
    setError("");
  };

  const handleYearChange = (nextYearId) => {
    setYearId(nextYearId);
    const firstSem = SEMESTERS.find((s) => s.yearId === nextYearId);
    if (firstSem) setSemesterId(firstSem.id);
  };

  // Unlimited failed login attempts: no lockout or cooldown ever applied
  const handleLoginSubmit = async (e) => {
    e.preventDefault();
    const trimmedEmail = email.trim();
    if (!trimmedEmail || !trimmedEmail.includes("@")) {
      setError("Please enter a valid institutional email address.");
      return;
    }
    if (!password) {
      setError("Please enter your password.");
      return;
    }
    setError("");
    setIsSubmitting(true);
    try {
      await login(role, trimmedEmail, password);
      navigate(role === "faculty" ? "/faculty" : "/student");
    } catch (err) {
      setError(err?.message || "Incorrect email or password. Please try again.");
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleSignupSubmit = async (e) => {
    e.preventDefault();
    if (fullName.trim().length < 2) {
      setError("Please enter your full name.");
      return;
    }
    if (!signupEmail.trim() || !signupEmail.includes("@")) {
      setError("Please enter a valid email address.");
      return;
    }
    if (rollNumber.trim().length < 4) {
      setError("Please enter your roll number.");
      return;
    }
    if (signupPassword.length < 6) {
      setError("Password must be at least 6 characters long.");
      return;
    }
    if (signupPassword !== confirmPassword) {
      setError("Passwords do not match. Please re-enter them.");
      return;
    }

    setError("");
    setIsSubmitting(true);
    try {
      await signupStudent({
        name: fullName,
        email: signupEmail,
        rollNumber,
        branchId,
        yearId,
        semesterId,
        password: signupPassword,
      });
      navigate("/student");
    } catch (err) {
      setError(err?.message || "Could not create your account. Please try again.");
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleForgotSubmit = (e) => {
    e.preventDefault();
    if (!resetEmail.includes("@")) return;
    setResetSent(true);
  };

  const isSignup = role === "student" && authMode === "signup";

  return (
    <div className="min-h-screen bg-[#F7F8FA] flex flex-col items-center justify-center px-4 py-10 sm:px-6">
      {/* Centered Auth Panel */}
      <main className="w-full max-w-[440px]">
        <div className="mb-7 flex justify-center">
          <Logo size="md" showSubtitle />
        </div>

        <div className="rounded-2xl border border-slate-200/80 bg-white p-6 sm:p-8 shadow-card">
            <div className="space-y-1.5">
              <h2 className="text-xl font-semibold tracking-tight text-slate-900">
                {isSignup ? "Create Student Account" : "Sign in to VignanVault"}
              </h2>
              <p className="text-xs text-slate-500 leading-relaxed">
                {isSignup
                  ? "Register with your academic details to access notes, slides, and lab manuals."
                  : "Choose your role and enter your credentials to continue."}
              </p>
            </div>

            {/* Role Selection Cards */}
            <div className="mt-5 grid grid-cols-2 gap-2.5">
              <button
                type="button"
                onClick={() => handleRoleSwitch("student")}
                className={cn(
                  "flex flex-col items-start rounded-xl border p-3.5 text-left transition-all duration-150",
                  role === "student"
                    ? "border-brand-600 bg-brand-50/60 ring-1 ring-brand-600/20"
                    : "border-slate-200 bg-white hover:border-slate-300 hover:bg-slate-50"
                )}
              >
                <div
                  className={cn(
                    "flex h-8 w-8 items-center justify-center rounded-lg",
                    role === "student"
                      ? "bg-brand-600 text-white"
                      : "bg-slate-100 text-slate-500"
                  )}
                >
                  <GraduationCap className="h-4 w-4" />
                </div>
                <span className="mt-2.5 text-xs font-semibold text-slate-900">
                  Student
                </span>
                <span className="mt-0.5 text-[11px] text-slate-500">
                  Browse & download
                </span>
              </button>

              <button
                type="button"
                onClick={() => handleRoleSwitch("faculty")}
                className={cn(
                  "flex flex-col items-start rounded-xl border p-3.5 text-left transition-all duration-150",
                  role === "faculty"
                    ? "border-brand-600 bg-brand-50/60 ring-1 ring-brand-600/20"
                    : "border-slate-200 bg-white hover:border-slate-300 hover:bg-slate-50"
                )}
              >
                <div
                  className={cn(
                    "flex h-8 w-8 items-center justify-center rounded-lg",
                    role === "faculty"
                      ? "bg-brand-600 text-white"
                      : "bg-slate-100 text-slate-500"
                  )}
                >
                  <Briefcase className="h-4 w-4" />
                </div>
                <span className="mt-2.5 text-xs font-semibold text-slate-900">
                  Faculty
                </span>
                <span className="mt-0.5 text-[11px] text-slate-500">
                  Upload & manage
                </span>
              </button>
            </div>

            {/* Student Sign In / Sign Up Switcher */}
            {role === "student" && (
              <div className="mt-4 grid grid-cols-2 rounded-lg bg-slate-100 p-1">
                <button
                  type="button"
                  onClick={() => handleModeSwitch("login")}
                  className={cn(
                    "rounded-md py-1.5 text-xs font-medium transition-all",
                    authMode === "login"
                      ? "bg-white text-slate-900 shadow-sm"
                      : "text-slate-500 hover:text-slate-800"
                  )}
                >
                  Sign In
                </button>
                <button
                  type="button"
                  onClick={() => handleModeSwitch("signup")}
                  className={cn(
                    "rounded-md py-1.5 text-xs font-medium transition-all",
                    authMode === "signup"
                      ? "bg-white text-slate-900 shadow-sm"
                      : "text-slate-500 hover:text-slate-800"
                  )}
                >
                  Sign Up
                </button>
              </div>
            )}

            {/* Login Form */}
            {!isSignup ? (
              <form onSubmit={handleLoginSubmit} className="mt-5 space-y-4" noValidate>
                <div>
                  <label
                    htmlFor="login-email"
                    className="block text-xs font-medium text-slate-700 mb-1.5"
                  >
                    Institutional Email
                  </label>
                  <div className="relative">
                    <Mail className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-slate-400" />
                    <Input
                      id="login-email"
                      type="email"
                      value={email}
                      onChange={(e) => {
                        setEmail(e.target.value);
                        if (error) setError("");
                      }}
                      placeholder={
                        role === "faculty"
                          ? "anitha.rao@vignan.edu.in"
                          : "nikhil.sharma@vignan.edu.in"
                      }
                      className="pl-9 h-10"
                      autoComplete="email"
                    />
                  </div>
                </div>

                <div>
                  <div className="flex items-center justify-between mb-1.5">
                    <label
                      htmlFor="login-password"
                      className="block text-xs font-medium text-slate-700"
                    >
                      Password
                    </label>
                    <button
                      type="button"
                      onClick={() => {
                        setResetEmail(email);
                        setResetSent(false);
                        setForgotOpen(true);
                      }}
                      className="text-[11px] font-medium text-brand-600 hover:text-brand-700"
                    >
                      Forgot password?
                    </button>
                  </div>
                  <div className="relative">
                    <Lock className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-slate-400" />
                    <Input
                      id="login-password"
                      type={showPassword ? "text" : "password"}
                      value={password}
                      onChange={(e) => {
                        setPassword(e.target.value);
                        if (error) setError("");
                      }}
                      placeholder="Enter your password"
                      className="pl-9 pr-9 h-10"
                      autoComplete="current-password"
                    />
                    <button
                      type="button"
                      onClick={() => setShowPassword((p) => !p)}
                      className="absolute right-2.5 top-1/2 -translate-y-1/2 p-1 text-slate-400 hover:text-slate-600"
                      aria-label={showPassword ? "Hide password" : "Show password"}
                    >
                      {showPassword ? (
                        <EyeOff className="h-4 w-4" />
                      ) : (
                        <Eye className="h-4 w-4" />
                      )}
                    </button>
                  </div>
                </div>

                {error && (
                  <div
                    role="alert"
                    className="flex items-start gap-2 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700"
                  >
                    <AlertCircle className="h-4 w-4 shrink-0 mt-0.5" />
                    <span>{error}</span>
                  </div>
                )}

                <Button
                  type="submit"
                  variant="primary"
                  size="lg"
                  className="w-full"
                  disabled={isSubmitting}
                >
                  {isSubmitting ? (
                    <>
                      <Loader2 className="h-4 w-4 animate-spin" />
                      Signing in...
                    </>
                  ) : (
                    <>
                      Sign In as {role === "faculty" ? "Faculty" : "Student"}
                      <ArrowRight className="h-4 w-4" />
                    </>
                  )}
                </Button>

                {role === "student" && (
                  <p className="text-center text-xs text-slate-500 pt-1">
                    New student?{" "}
                    <button
                      type="button"
                      onClick={() => handleModeSwitch("signup")}
                      className="font-semibold text-brand-600 hover:text-brand-700"
                    >
                      Create an account
                    </button>
                  </p>
                )}
              </form>
            ) : (
              /* Student Sign Up Form */
              <form onSubmit={handleSignupSubmit} className="mt-5 space-y-3.5" noValidate>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                  <div>
                    <label
                      htmlFor="signup-name"
                      className="block text-xs font-medium text-slate-700 mb-1"
                    >
                      Full Name
                    </label>
                    <div className="relative">
                      <User className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 h-3.5 w-3.5 text-slate-400" />
                      <Input
                        id="signup-name"
                        value={fullName}
                        onChange={(e) => {
                          setFullName(e.target.value);
                          if (error) setError("");
                        }}
                        placeholder="Your full name"
                        className="pl-8"
                      />
                    </div>
                  </div>
                  <div>
                    <label
                      htmlFor="signup-roll"
                      className="block text-xs font-medium text-slate-700 mb-1"
                    >
                      Roll Number
                    </label>
                    <div className="relative">
                      <IdCard className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 h-3.5 w-3.5 text-slate-400" />
                      <Input
                        id="signup-roll"
                        value={rollNumber}
                        onChange={(e) => {
                          setRollNumber(e.target.value);
                          if (error) setError("");
                        }}
                        placeholder="2301A0512"
                        className="pl-8 uppercase"
                      />
                    </div>
                  </div>
                </div>

                <div>
                  <label
                    htmlFor="signup-email"
                    className="block text-xs font-medium text-slate-700 mb-1"
                  >
                    Institutional Email
                  </label>
                  <div className="relative">
                    <Mail className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 h-3.5 w-3.5 text-slate-400" />
                    <Input
                      id="signup-email"
                      type="email"
                      value={signupEmail}
                      onChange={(e) => {
                        setSignupEmail(e.target.value);
                        if (error) setError("");
                      }}
                      placeholder="name@vignan.edu.in"
                      className="pl-8"
                      autoComplete="email"
                    />
                  </div>
                </div>

                <div className="grid grid-cols-3 gap-2.5">
                  <div>
                    <label className="block text-xs font-medium text-slate-700 mb-1">
                      Branch
                    </label>
                    <Select
                      className="w-full text-xs"
                      value={branchId}
                      onChange={(e) => setBranchId(e.target.value)}
                    >
                      {BRANCHES.map((b) => (
                        <option key={b.id} value={b.id}>
                          {b.code}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div>
                    <label className="block text-xs font-medium text-slate-700 mb-1">
                      Year
                    </label>
                    <Select
                      className="w-full text-xs"
                      value={yearId}
                      onChange={(e) => handleYearChange(e.target.value)}
                    >
                      {ACADEMIC_YEARS.map((y) => (
                        <option key={y.id} value={y.id}>
                          {y.shortLabel}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div>
                    <label className="block text-xs font-medium text-slate-700 mb-1">
                      Semester
                    </label>
                    <Select
                      className="w-full text-xs"
                      value={semesterId}
                      onChange={(e) => setSemesterId(e.target.value)}
                    >
                      {availableSemesters.map((s) => (
                        <option key={s.id} value={s.id}>
                          {s.id}
                        </option>
                      ))}
                    </Select>
                  </div>
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                  <div>
                    <label
                      htmlFor="signup-password"
                      className="block text-xs font-medium text-slate-700 mb-1"
                    >
                      Password
                    </label>
                    <div className="relative">
                      <Input
                        id="signup-password"
                        type={showSignupPassword ? "text" : "password"}
                        value={signupPassword}
                        onChange={(e) => {
                          setSignupPassword(e.target.value);
                          if (error) setError("");
                        }}
                        placeholder="Min 6 characters"
                        className="pr-8"
                        autoComplete="new-password"
                      />
                      <button
                        type="button"
                        onClick={() => setShowSignupPassword((p) => !p)}
                        className="absolute right-2 top-1/2 -translate-y-1/2 p-1 text-slate-400 hover:text-slate-600"
                        aria-label={showSignupPassword ? "Hide password" : "Show password"}
                      >
                        {showSignupPassword ? (
                          <EyeOff className="h-3.5 w-3.5" />
                        ) : (
                          <Eye className="h-3.5 w-3.5" />
                        )}
                      </button>
                    </div>
                  </div>
                  <div>
                    <label
                      htmlFor="signup-confirm"
                      className="block text-xs font-medium text-slate-700 mb-1"
                    >
                      Confirm Password
                    </label>
                    <Input
                      id="signup-confirm"
                      type={showSignupPassword ? "text" : "password"}
                      value={confirmPassword}
                      onChange={(e) => {
                        setConfirmPassword(e.target.value);
                        if (error) setError("");
                      }}
                      placeholder="Re-enter password"
                      autoComplete="new-password"
                    />
                  </div>
                </div>

                {error && (
                  <div
                    role="alert"
                    className="flex items-start gap-2 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700"
                  >
                    <AlertCircle className="h-4 w-4 shrink-0 mt-0.5" />
                    <span>{error}</span>
                  </div>
                )}

                <Button
                  type="submit"
                  variant="primary"
                  size="lg"
                  className="w-full"
                  disabled={isSubmitting}
                >
                  {isSubmitting ? (
                    <>
                      <Loader2 className="h-4 w-4 animate-spin" />
                      Creating Account...
                    </>
                  ) : (
                    <>
                      Create Student Account
                      <ArrowRight className="h-4 w-4" />
                    </>
                  )}
                </Button>

                <p className="text-center text-xs text-slate-500 pt-1">
                  Already have an account?{" "}
                  <button
                    type="button"
                    onClick={() => handleModeSwitch("login")}
                    className="font-semibold text-brand-600 hover:text-brand-700"
                  >
                    Sign in
                  </button>
                </p>
              </form>
            )}
        </div>
      </main>

      {/* Forgot Password Dialog */}
      <Dialog
        open={forgotOpen}
        onClose={() => setForgotOpen(false)}
        title="Reset Password"
        description="Enter your institutional email address to receive a password reset link."
        maxWidth="max-w-md"
      >
        <div className="p-5">
          {resetSent ? (
            <div className="text-center py-4 space-y-3">
              <div className="mx-auto flex h-11 w-11 items-center justify-center rounded-full bg-emerald-50 text-emerald-600">
                <CheckCircle2 className="h-5 w-5" />
              </div>
              <p className="text-sm font-semibold text-slate-900">
                Check your inbox
              </p>
              <p className="text-xs text-slate-500 leading-relaxed">
                If an account exists for{" "}
                <strong className="text-slate-700">{resetEmail}</strong>, a password reset link has been sent.
              </p>
              <Button variant="primary" size="sm" onClick={() => setForgotOpen(false)}>
                Back to Sign In
              </Button>
            </div>
          ) : (
            <form onSubmit={handleForgotSubmit} className="space-y-4">
              <div>
                <label className="block text-xs font-medium text-slate-700 mb-1.5">
                  Email Address
                </label>
                <Input
                  type="email"
                  required
                  value={resetEmail}
                  onChange={(e) => setResetEmail(e.target.value)}
                  placeholder="name@vignan.edu.in"
                />
              </div>
              <div className="flex justify-end gap-2">
                <Button
                  variant="secondary"
                  size="sm"
                  onClick={() => setForgotOpen(false)}
                >
                  Cancel
                </Button>
                <Button type="submit" variant="primary" size="sm">
                  Send Reset Link
                </Button>
              </div>
            </form>
          )}
        </div>
      </Dialog>
    </div>
  );
}
