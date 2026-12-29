import {
  Bell,
  ChevronDown,
  ChevronRight,
  Headset,
  LayoutDashboard,
  LifeBuoy,
  LogOut,
  Menu,
  Plus,
  ShieldCheck,
  Ticket,
  Users,
  Layers3,
  History,
  UserRound,
  Tags,
} from "lucide-react";
import { useEffect, useMemo, useState } from "react";
import { NavLink, Outlet, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";
import api from "../services/api";

export default function Shell() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [drawerOpen, setDrawerOpen] = useState(false);
  const [userMenuOpen, setUserMenuOpen] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);
  const roles = user?.roles || [];
  const isRequester = roles.includes("REQUESTER");
  const isAgent = roles.includes("AGENT");
  const isSupervisor = roles.includes("SUPERVISOR");
  const isAdmin = roles.includes("ADMIN");

  useEffect(() => {
    api
      .get("/notifications/unread-count")
      .then(({ data }) => setUnreadCount(data?.unreadCount || 0))
      .catch(() => {});
  }, [location.pathname]);

  const navGroups = useMemo(() => {
    const workspace = [{ to: "/", label: "Dashboard", icon: LayoutDashboard }];
    if (!isAdmin && (isRequester || isAgent || isSupervisor))
      workspace.push({
        to: "/tickets",
        label: isRequester
          ? "My Tickets"
          : isAgent
            ? "My Assigned Tickets"
            : "Team Tickets",
        icon: Ticket,
      });
    if (!isAdmin && isRequester)
      workspace.push({
        to: "/tickets/new",
        label: "Create Ticket",
        icon: Plus,
      });
    if (isSupervisor && !isAdmin)
      workspace.push({
        to: "/approvals",
        label: "Approval Requests",
        icon: ShieldCheck,
      });
    const groups = [{ label: "Workspace", items: workspace }];
    if (isAdmin)
      groups.push({
        label: "Administration",
        items: [
          { to: "/admin/users", label: "User Management", icon: Users },
          { to: "/admin/teams", label: "Support Teams", icon: Layers3 },
          { to: "/admin/categories", label: "Categories", icon: Tags },
          { to: "/admin/audit", label: "Audit Logs", icon: History },
          { to: "/reports", label: "Reports", icon: LifeBuoy },
        ],
      });
    else if (isSupervisor)
      groups.push({
        label: "Operations",
        items: [{ to: "/reports", label: "Reports", icon: LifeBuoy }],
      });
    groups.push({
      label: "Account",
      items: [
        { to: "/notifications", label: "Notifications", icon: Bell },
        { to: "/profile", label: "My Profile", icon: UserRound },
      ],
    });
    return groups;
  }, [isRequester, isAgent, isSupervisor, isAdmin]);

  const mobileNavigation = useMemo(() => {
    const items = [{ to: "/", label: "Dashboard", icon: LayoutDashboard }];
    if (isAdmin) {
      items.push(
        { to: "/admin/categories", label: "Categories", icon: Tags },
        { to: "/reports", label: "Reports", icon: LifeBuoy },
      );
    } else {
      if (isRequester || isAgent || isSupervisor) {
        items.push({
          to: "/tickets",
          label: isRequester ? "My Tickets" : isAgent ? "My Assigned Tickets" : "Team Tickets",
          icon: Ticket,
        });
      }
      if (isRequester) items.push({ to: "/tickets/new", label: "Create Ticket", icon: Plus });
      if (isSupervisor) {
        items.push(
          { to: "/approvals", label: "Approval Requests", icon: ShieldCheck },
          { to: "/reports", label: "Reports", icon: LifeBuoy },
        );
      }
    }
    items.push({ to: "/notifications", label: "Notifications", icon: Bell });
    return items;
  }, [isAdmin, isRequester, isAgent, isSupervisor]);
  const mobileWorkspaceLabel = isAdmin
    ? "Administrator workspace"
    : isRequester
      ? "Requester workspace"
      : isAgent
        ? "Agent workspace"
        : "Supervisor workspace";

  const pageName = useMemo(() => {
    if (location.pathname === "/") return "Dashboard";
    if (location.pathname.startsWith("/tickets/new")) return "Create Ticket";
    if (location.pathname.startsWith("/tickets/"))
      return `Tickets / ${location.pathname.split("/").at(-1)}`;
    if (location.pathname === "/tickets")
      return isRequester
        ? "My Tickets"
        : isAgent
          ? "My Assigned Tickets"
          : "Team Tickets";
    if (location.pathname.startsWith("/approvals")) return "Approval Requests";
    if (location.pathname === "/reports") return "Reports";
    if (location.pathname === "/notifications") return "Notifications";
    if (location.pathname === "/profile") return "My Profile";
    if (location.pathname.startsWith("/admin/users/"))
      return location.state?.userName || "User detail";
    if (location.pathname.startsWith("/admin/teams/"))
      return location.state?.teamName || "Team detail";
    if (location.pathname.startsWith("/admin/"))
      return (
        {
          users: "User Management",
          teams: "Support Teams",
          categories: "Categories",
          audit: "Audit Logs",
        }[location.pathname.split("/").at(-1)] || "Administration"
      );
    return "Workspace";
  }, [
    location.pathname,
    location.state?.userName,
    location.state?.teamName,
    isRequester,
    isAgent,
  ]);

  function doLogout() {
    logout();
    navigate("/login");
  }

  return (
    <div className="app-shell">
      {drawerOpen && (
        <button
          className="drawer-backdrop"
          aria-label="Close navigation"
          onClick={() => setDrawerOpen(false)}
        />
      )}
      <aside className={`sidebar ${drawerOpen ? "drawer-open" : ""}`}>
        <div className="brand">
          <span className="brand-mark">
            <Headset size={19} strokeWidth={2.2} />
          </span>
          <span>KodaDesk</span>
        </div>
        {navGroups.map((group) => (
          <nav className="nav-group desktop-nav-group" aria-label={group.label} key={group.label}>
            <p className="nav-group-label">{group.label}</p>
            {group.items.map(({ to, label, icon: Icon }) => (
              <NavLink
                key={to}
                to={to}
                end={to === "/"}
                onClick={() => setDrawerOpen(false)}
                className={({ isActive }) => {
                  const isCreateTicketRoute =
                    isRequester &&
                    to === "/tickets" &&
                    location.pathname.startsWith("/tickets/new");
                  const active = isActive && !isCreateTicketRoute;
                  return `nav-item ${active ? "active" : ""}`;
                }}
              >
                <Icon size={18} />
                <span>{label}</span>
              </NavLink>
            ))}
          </nav>
        ))}
        <nav className="mobile-nav-group" aria-label={mobileWorkspaceLabel}>
          <p className="nav-group-label">{mobileWorkspaceLabel}</p>
          {mobileNavigation.map(({ to, label, icon: Icon }) => (
            <NavLink
              key={to}
              to={to}
              end={to === "/"}
              onClick={() => setDrawerOpen(false)}
              className={({ isActive }) => {
                const isCreateTicketRoute = isRequester && to === "/tickets" && location.pathname.startsWith("/tickets/new");
                return `nav-item ${isActive && !isCreateTicketRoute ? "active" : ""}`;
              }}
            >
              <Icon size={18} />
              <span>{label}</span>
            </NavLink>
          ))}
        </nav>
        <button className="drawer-close" aria-label="Close navigation" onClick={() => setDrawerOpen(false)}>
          Close Navigation
        </button>
        <button className="profile-row" onClick={() => navigate("/profile")}>
          <span className="avatar">{user?.fullName?.slice(0, 1) || "U"}</span>
          <span className="profile-copy">
            <strong>{user?.fullName || user?.username}</strong>
            <small>
              {roles
                .map((role) => role[0] + role.slice(1).toLowerCase())
                .join(", ")}
            </small>
          </span>
          <ChevronDown size={16} />
        </button>
      </aside>
      <main className="workspace">
        <header className="topbar">
          <button
            className="icon-button menu-button"
            aria-label={drawerOpen ? "Close navigation" : "Open navigation"}
            aria-expanded={drawerOpen}
            onClick={() => setDrawerOpen((open) => !open)}
          >
            <Menu size={20} />
          </button>
          <div className="mobile-brand">
            <span className="brand-mark">
              <Headset size={17} strokeWidth={2.2} />
            </span>
            <strong>KodaDesk</strong>
          </div>
          <div className="breadcrumbs">
            <span className="workspace-name">
              {isAdmin ? "Administration" : "Workspace"}
            </span>
            <ChevronRight size={14} />
            <strong>{pageName}</strong>
          </div>
          <div className="topbar-actions">
            <button
              className="icon-button notification-trigger"
              aria-label={`Notifications${unreadCount ? `, ${unreadCount} unread` : ""}`}
              onClick={() => navigate("/notifications")}
            >
              <Bell size={18} />
              {unreadCount > 0 && (
                <span className="unread-count">
                  {unreadCount > 9 ? "9+" : unreadCount}
                </span>
              )}
            </button>
            <div className="user-menu-wrap">
              <button
                className="topbar-avatar"
                aria-label="Open account menu"
                aria-expanded={userMenuOpen}
                onClick={() => setUserMenuOpen(!userMenuOpen)}
              >
                {user?.fullName?.slice(0, 1) || "U"}
              </button>
              <button
                className="user-menu-chevron"
                aria-label="Toggle account menu"
                onClick={() => setUserMenuOpen(!userMenuOpen)}
              >
                <ChevronDown size={14} />
              </button>
              {userMenuOpen && (
                <div className="user-menu" role="menu">
                  <div>
                    <strong>{user?.fullName || user?.username}</strong>
                    <small>{user?.email || roles.join(", ")}</small>
                  </div>
                  <button
                    role="menuitem"
                    onClick={() => {
                      setUserMenuOpen(false);
                      navigate("/profile");
                    }}
                  >
                    <UserRound size={16} /> My Profile
                  </button>
                  <button role="menuitem" onClick={doLogout}>
                    <LogOut size={16} /> Sign out
                  </button>
                </div>
              )}
            </div>
          </div>
        </header>
        <div className="page">
          <Outlet />
        </div>
      </main>
    </div>
  );
}
