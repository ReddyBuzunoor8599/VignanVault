import { useState } from "react";
import { NavLink, useNavigate } from "react-router-dom";
import { Menu, X, Search, LogOut } from "lucide-react";
import { Logo } from "../shared/Logo";
import { NotificationPopover } from "../shared/NotificationPopover";
import { useApp } from "../../context/AppContext";
import { cn, getInitials } from "../../lib/utils";

/**
 * Shared SaaS workspace shell used by both StudentLayout and FacultyLayout.
 * Responsive desktop sidebar + mobile slide-over drawer.
 */
export function AppShell({ navItems = [], roleLabel, roleSubLabel, headerMeta, children }) {
  const { user, logout, setIsSearchOpen } = useApp();
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate("/login");
  };

  const renderNavLinks = (onNavigate) => (
    <nav className="flex-1 space-y-1 px-3 py-4 overflow-y-auto">
      <p className="px-3 pb-2 text-[10px] font-semibold uppercase tracking-wider text-slate-400">
        {roleLabel}
      </p>
      {navItems.map((item) => {
        const Icon = item.icon;
        return (
          <NavLink
            key={item.to}
            to={item.to}
            end={item.end}
            onClick={onNavigate}
            className={({ isActive }) =>
              cn(
                "flex items-center gap-2.5 rounded-lg px-3 py-2 text-[13px] font-medium transition-all duration-150",
                isActive
                  ? "bg-brand-50 text-brand-700 shadow-[inset_0_0_0_1px_rgba(30,58,138,0.1)]"
                  : "text-slate-600 hover:bg-slate-100/80 hover:text-slate-900"
              )
            }
          >
            {({ isActive }) => (
              <>
                <Icon
                  className={cn(
                    "h-4 w-4 shrink-0 stroke-[1.8]",
                    isActive ? "text-brand-600" : "text-slate-400"
                  )}
                />
                <span className="truncate flex-1">{item.label}</span>
                {item.badge !== undefined && item.badge > 0 && (
                  <span
                    className={cn(
                      "rounded-full px-1.5 py-0.5 text-[10px] font-semibold tabular-nums",
                      isActive
                        ? "bg-brand-100 text-brand-700"
                        : "bg-slate-100 text-slate-500"
                    )}
                  >
                    {item.badge}
                  </span>
                )}
              </>
            )}
          </NavLink>
        );
      })}
    </nav>
  );

  const sidebarFooter = (
    <div className="border-t border-slate-100 p-3 space-y-2">
      <div className="flex items-center gap-2.5 rounded-xl bg-slate-50 border border-slate-200/60 px-3 py-2.5">
        <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-brand-600 text-[11px] font-semibold text-white">
          {getInitials(user?.name)}
        </div>
        <div className="min-w-0 flex-1">
          <p className="text-xs font-semibold text-slate-900 truncate">{user?.name}</p>
          <p className="text-[11px] text-slate-500 truncate">{roleSubLabel}</p>
        </div>
      </div>
      <button
        type="button"
        onClick={handleLogout}
        className="flex w-full items-center gap-2 rounded-lg px-3 py-2 text-xs font-medium text-slate-600 transition-colors hover:bg-red-50 hover:text-red-600"
      >
        <LogOut className="h-3.5 w-3.5" />
        Sign out
      </button>
    </div>
  );

  return (
    <div className="min-h-screen bg-[#F7F8FA] flex">
      {/* Desktop Sidebar */}
      <aside className="hidden lg:flex lg:w-[248px] lg:flex-col lg:fixed lg:inset-y-0 border-r border-slate-200/80 bg-white z-30">
        <div className="flex h-16 items-center px-5 border-b border-slate-100">
          <Logo size="sm" showSubtitle />
        </div>
        {renderNavLinks()}
        {sidebarFooter}
      </aside>

      {/* Mobile Drawer Overlay */}
      {sidebarOpen && (
        <div className="fixed inset-0 z-50 lg:hidden flex">
          <div
            className="fixed inset-0 bg-slate-900/40 backdrop-blur-[2px]"
            onClick={() => setSidebarOpen(false)}
          />
          <aside className="relative z-10 flex w-72 max-w-[82vw] flex-col bg-white shadow-modal animate-fade-in">
            <div className="flex h-16 items-center justify-between px-4 border-b border-slate-100">
              <Logo size="sm" showSubtitle />
              <button
                type="button"
                onClick={() => setSidebarOpen(false)}
                className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 hover:text-slate-700"
                aria-label="Close navigation"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
            {renderNavLinks(() => setSidebarOpen(false))}
            {sidebarFooter}
          </aside>
        </div>
      )}

      {/* Main Content Area */}
      <div className="flex-1 lg:pl-[248px] flex flex-col min-w-0">
        {/* Sticky Top Header */}
        <header className="sticky top-0 z-20 flex h-16 items-center justify-between gap-3 border-b border-slate-200/80 bg-white/90 backdrop-blur-md px-4 sm:px-6 lg:px-8">
          <div className="flex items-center gap-3 min-w-0">
            <button
              type="button"
              onClick={() => setSidebarOpen(true)}
              className="lg:hidden inline-flex h-9 w-9 shrink-0 items-center justify-center rounded-lg border border-slate-200 bg-white text-slate-600 hover:bg-slate-50"
              aria-label="Open navigation"
            >
              <Menu className="h-4 w-4" />
            </button>
            <div className="min-w-0 hidden sm:block">
              <p className="text-xs font-medium text-slate-500 truncate">{headerMeta}</p>
            </div>
            <div className="sm:hidden">
              <Logo size="sm" />
            </div>
          </div>

          <div className="flex items-center gap-2.5">
            {/* Global Search Trigger */}
            <button
              type="button"
              onClick={() => setIsSearchOpen(true)}
              className="inline-flex h-9 items-center gap-2 rounded-lg border border-slate-200/90 bg-slate-50/70 px-3 text-xs text-slate-500 transition-colors hover:border-slate-300 hover:bg-white sm:w-64 lg:w-72"
            >
              <Search className="h-3.5 w-3.5 text-slate-400 shrink-0" />
              <span className="hidden sm:inline truncate flex-1 text-left">
                Search resources...
              </span>
              <kbd className="hidden md:inline-flex items-center rounded border border-slate-200 bg-white px-1.5 py-0.5 text-[10px] font-medium text-slate-400">
                Ctrl K
              </kbd>
            </button>

            <NotificationPopover />

            <button
              type="button"
              onClick={() =>
                navigate(user?.role === "faculty" ? "/faculty/profile" : "/student/profile")
              }
              className="inline-flex items-center gap-2 rounded-lg border border-slate-200/80 bg-white p-1 pr-2.5 text-left transition-colors hover:bg-slate-50"
              title="Open profile"
            >
              <div className="flex h-7 w-7 items-center justify-center rounded-md bg-brand-600 text-[11px] font-semibold text-white">
                {getInitials(user?.name)}
              </div>
              <span className="hidden md:inline text-xs font-medium text-slate-700 max-w-[110px] truncate">
                {user?.name?.split(" ")[0]}
              </span>
            </button>
          </div>
        </header>

        {/* Page Content */}
        <main className="flex-1 w-full max-w-[1380px] mx-auto px-4 sm:px-6 lg:px-8 py-6 sm:py-8">
          {children}
        </main>
      </div>
    </div>
  );
}
