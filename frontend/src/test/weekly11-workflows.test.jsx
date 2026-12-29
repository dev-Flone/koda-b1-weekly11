import { beforeEach, describe, expect, it, vi } from "vitest";
import { fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes, useLocation } from "react-router-dom";

const { mockApi, mockUseAuth } = vi.hoisted(() => ({
  mockApi: { get: vi.fn(), post: vi.fn(), put: vi.fn(), patch: vi.fn() },
  mockUseAuth: vi.fn(),
}));

vi.mock("../services/api", () => ({ default: mockApi }));
vi.mock("../auth/AuthContext", () => ({
  AuthProvider: ({ children }) => children,
  useAuth: mockUseAuth,
}));

import { Protected } from "../App";
import Login from "../pages/Login";
import CreateTicket from "../pages/CreateTicket";
import TicketDetail from "../pages/TicketDetail";
import Approvals from "../pages/Approvals";
import Reports from "../pages/Reports";
import Dashboard from "../pages/Dashboard";
import AuditLogs from "../pages/AuditLogs";
import UserManagement from "../pages/UserManagement";
import Admin from "../pages/Admin";
import Shell from "../components/Shell";

function LocationProbe() {
  const location = useLocation();
  return <output>{location.pathname}{location.state?.notice}</output>;
}

function renderAt(path, element, extraRoutes = null, routePattern = path) {
  return render(
    <MemoryRouter initialEntries={[path]}>
      <Routes>
        <Route path={routePattern} element={element} />
        {extraRoutes}
      </Routes>
    </MemoryRouter>,
  );
}

describe("Weekly 11 frontend workflows", () => {
  beforeEach(() => {
    mockApi.get.mockReset();
    mockApi.post.mockReset();
    mockApi.put.mockReset();
    mockApi.patch.mockReset();
    mockUseAuth.mockReset();
  });

  it("assigns a user role through the admin roles endpoint", async () => {
    mockApi.get
      .mockResolvedValueOnce({ data: { id: 8, fullName: "Maya Putri", username: "maya", active: true, roles: ["REQUESTER"] } })
      .mockResolvedValueOnce({ data: { id: 8, roles: ["REQUESTER"] } });
    mockApi.put.mockResolvedValue({ data: { id: 8, roles: ["AGENT", "REQUESTER"] } });

    renderAt("/admin/users/8", <UserManagement userId="8" />);
    const user = userEvent.setup();
    await screen.findByRole("heading", { level: 1, name: "Maya Putri" });
    await user.click(screen.getByLabelText("Agent"));
    await user.click(screen.getByRole("button", { name: "Save Roles" }));

    await waitFor(() => expect(mockApi.put).toHaveBeenCalledWith("/users/8/roles", {
      roles: ["REQUESTER", "AGENT"],
    }));
    expect(await screen.findByRole("status")).toHaveTextContent("Roles saved successfully.");
  });

  it("confirms and sends the backend deactivate action for a user", async () => {
    mockApi.get
      .mockResolvedValueOnce({ data: { id: 8, fullName: "Maya Putri", username: "maya", active: true, roles: ["REQUESTER"] } })
      .mockResolvedValueOnce({ data: { id: 8, roles: ["REQUESTER"] } });
    mockApi.patch.mockResolvedValue({ status: 204 });

    renderAt("/admin/users/8", <UserManagement userId="8" />);
    const user = userEvent.setup();
    await screen.findByRole("heading", { level: 1, name: "Maya Putri" });
    await user.click(screen.getByRole("button", { name: "Deactivate" }));
    await user.click(screen.getByRole("button", { name: "Deactivate account" }));

    await waitFor(() => expect(mockApi.patch).toHaveBeenCalledWith("/users/8/deactivate"));
    expect(await screen.findByText("Inactive")).toBeInTheDocument();
    expect(await screen.findByRole("status")).toHaveTextContent("Account deactivated.");
  });

  it("renders user detail instead of audit logs when opening /admin/users/:userId through Admin", async () => {
    mockApi.get
      .mockResolvedValueOnce({ data: { id: 8, fullName: "Maya Putri", username: "maya", employeeNumber: "EMP-108", active: true, roles: ["REQUESTER"] } })
      .mockResolvedValueOnce({ data: { userId: 8, roles: ["REQUESTER"] } });

    renderAt("/admin/users/8", <Admin />, null, "/admin/users/:userId");

    expect(await screen.findByRole("heading", { level: 1, name: "Maya Putri" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Deactivate" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Save Roles" })).toBeInTheDocument();
    expect(screen.queryByText("System events")).not.toBeInTheDocument();
    expect(mockApi.get.mock.calls.some(([path]) => path === "/audit-logs")).toBe(false);
  });

  it("shows Spring ProblemDetail error messages and closes the status dialog on failure", async () => {
    mockApi.get
      .mockResolvedValueOnce({ data: { id: 1, fullName: "Admin User", username: "admin", active: true, roles: ["ADMIN"] } })
      .mockResolvedValueOnce({ data: { userId: 1, roles: ["ADMIN"] } });
    mockApi.patch.mockRejectedValue({
      response: { status: 409, data: { detail: "The last active administrator cannot be deactivated" } },
    });

    renderAt("/admin/users/1", <UserManagement userId="1" />);
    const user = userEvent.setup();
    await screen.findByRole("heading", { level: 1, name: "Admin User" });
    await user.click(screen.getByRole("button", { name: "Deactivate" }));
    await user.click(screen.getByRole("button", { name: "Deactivate account" }));

    expect(await screen.findByRole("alert")).toHaveTextContent("The last active administrator cannot be deactivated");
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("renders audit logs when opening /admin/audit through Admin and supports role change and actor filters", async () => {
    mockApi.get.mockImplementation((path) => {
      if (path === "/audit-logs") return Promise.resolve({
        data: {
          content: [{ id: 50, actorId: 8, actorName: "Maya", action: "USER_ROLE_CHANGED", entityType: "USER", entityId: "9", createdAt: "2026-12-22T03:15:00Z" }],
          totalElements: 1,
          totalPages: 1,
        },
      });
      if (path === "/users") return Promise.resolve({ data: { content: [{ id: 8, fullName: "Maya" }] } });
      return Promise.resolve({ data: [] });
    });

    renderAt("/admin/audit", <Admin />, null, "/admin/:section");
    const user = userEvent.setup();

    expect(await screen.findByText("AL-0050")).toBeInTheDocument();
    expect(screen.getAllByText("User role changed").length).toBeGreaterThan(0);
    await user.selectOptions(screen.getAllByLabelText("Actor")[0], "8");
    await user.selectOptions(screen.getAllByLabelText("Action")[0], "USER_ROLE_CHANGED");

    await waitFor(() => expect(mockApi.get.mock.calls.some(([path, config]) =>
      path === "/audit-logs" &&
      config?.params?.actorId === "8" &&
      config?.params?.action === "USER_ROLE_CHANGED",
    )).toBe(true));
  });

  it("confirms and sends the backend activate action for an inactive user", async () => {
    mockApi.get
      .mockResolvedValueOnce({ data: { id: 8, fullName: "Maya Putri", username: "maya", active: false, roles: ["REQUESTER"] } })
      .mockResolvedValueOnce({ data: { id: 8, roles: ["REQUESTER"] } });
    mockApi.patch.mockResolvedValue({ status: 204 });

    renderAt("/admin/users/8", <UserManagement userId="8" />);
    const user = userEvent.setup();
    await screen.findByRole("heading", { level: 1, name: "Maya Putri" });
    await user.click(screen.getByRole("button", { name: "Activate" }));
    await user.click(screen.getByRole("button", { name: "Activate account" }));

    await waitFor(() => expect(mockApi.patch).toHaveBeenCalledWith("/users/8/activate"));
    expect(await screen.findByText("Active")).toBeInTheDocument();
    expect(await screen.findByRole("status")).toHaveTextContent("Account activated.");
  });

  it("redirects unauthenticated users from protected routes to login", async () => {
    mockUseAuth.mockReturnValue({
      user: null,
      loading: false,
      sessionExpired: false,
      authError: "",
    });

    renderAt(
      "/private",
      <Protected><p>Private workspace</p></Protected>,
      <Route path="/login" element={<p>Sign in to continue</p>} />,
    );

    expect(await screen.findByText("Sign in to continue")).toBeInTheDocument();
    expect(screen.queryByText("Private workspace")).not.toBeInTheDocument();
  });

  it("submits login credentials through the authentication state", async () => {
    const login = vi.fn().mockResolvedValue({ roles: ["REQUESTER"] });
    mockUseAuth.mockReturnValue({ user: null, login, register: vi.fn() });
    renderAt(
      "/login",
      <Login />,
      <Route path="/" element={<p>Workspace home</p>} />,
    );
    const user = userEvent.setup();

    await user.type(screen.getByLabelText(/Username/), "requester01");
    await user.type(screen.getByLabelText(/^Password/), "secret-pass");
    await user.click(screen.getByRole("button", { name: /sign in/i }));

    await waitFor(() => expect(login).toHaveBeenCalledWith("requester01", "secret-pass"));
    expect(await screen.findByText("Workspace home")).toBeInTheDocument();
  });

  it("uses the reference registration fields and shows the completion screen", async () => {
    const register = vi.fn().mockResolvedValue({ employeeNumber: "EMP-204" });
    mockUseAuth.mockReturnValue({ user: null, login: vi.fn(), register });
    renderAt("/login", <Login />);
    const user = userEvent.setup();

    await user.click(screen.getByRole("button", { name: "Register (Development)" }));
    await user.type(screen.getByLabelText(/Full name/), "Maya Putri");
    await user.type(screen.getByLabelText(/Employee number/), "EMP-204");
    await user.type(screen.getByLabelText(/Username/), "maya");
    await user.type(screen.getByLabelText(/Email/), "maya@example.com");
    await user.type(screen.getByLabelText(/^Password/), "password123");
    await user.type(screen.getByLabelText(/Confirm password/), "password123");
    await user.click(screen.getByRole("button", { name: "Create Account" }));

    await waitFor(() => expect(register).toHaveBeenCalledWith(expect.objectContaining({
      employeeNumber: "EMP-204",
      fullName: "Maya Putri",
    })));
    expect(await screen.findByRole("heading", { name: "Registration Complete" })).toBeInTheDocument();
    expect(screen.getByText("Your Requester account is ready. Sign in to continue.")).toBeInTheDocument();
  });

  it("does not invite duplicate tickets when an initial attachment upload fails", async () => {
    mockApi.get.mockResolvedValue({ data: [{ id: 3, name: "IT", supportTeamId: 2 }] });
    mockApi.post
      .mockResolvedValueOnce({ data: { id: 41 } })
      .mockRejectedValueOnce({ response: { data: { message: "Upload failed" } } });
    renderAt(
      "/tickets/new",
      <CreateTicket />,
      <Route path="/tickets/41" element={<LocationProbe />} />,
    );
    const user = userEvent.setup();
    await user.type(await screen.findByLabelText(/Title \/ Subject/), "Laptop setup");
    await user.selectOptions(screen.getByLabelText(/Category/), "3");
    await user.type(screen.getByLabelText(/Description/), "Prepare a new laptop.");
    const fileInput = document.querySelector('input[type="file"]');
    await user.upload(fileInput, new File(["pdf"], "setup.pdf", { type: "application/pdf" }));
    await user.click(screen.getAllByRole("button", { name: "Submit Ticket" })[0]);

    expect(await screen.findByText(/Ticket created successfully/)).toBeInTheDocument();
    expect(mockApi.post).toHaveBeenCalledTimes(2);
    expect(mockApi.post.mock.calls[0][0]).toBe("/tickets");
  });

  it("sends assignment with the ticket version", async () => {
    const ticket = {
      id: 7, ticketNumber: "KD-0007", title: "Printer issue", description: "No print",
      status: "OPEN", version: 4, requesterName: "Rani", categoryName: "Hardware",
      ticketType: "INCIDENT", supportTeamName: "IT", assigneeName: null,
      priority: "MEDIUM", createdAt: "2026-01-01T00:00:00Z", updatedAt: "2026-01-01T00:00:00Z",
      requiresApproval: false,
    };
    mockUseAuth.mockReturnValue({ user: { roles: ["SUPERVISOR"] } });
    mockApi.get.mockImplementation((path) => {
      if (path === "/tickets/7") return Promise.resolve({ data: ticket });
      if (path.endsWith("assignable-agents")) return Promise.resolve({ data: [{ id: 9, fullName: "Ari", username: "ari" }] });
      return Promise.resolve({ data: [] });
    });
    mockApi.post.mockResolvedValue({ data: {} });
    renderAt("/tickets/7", <TicketDetail />, null, "/tickets/:id");
    const user = userEvent.setup();

    await user.selectOptions(await screen.findByLabelText("Team agent"), "9");
    await user.click(screen.getByRole("button", { name: "Assign Agent" }));

    await waitFor(() => expect(mockApi.post).toHaveBeenCalledWith("/tickets/7/assign", { assigneeId: 9, version: 4 }));
  });

  it("submits a rejection reason for approval decisions", async () => {
    const approval = {
      id: 12, ticketId: 7, ticketNumber: "KD-0007", ticketTitle: "Laptop request",
      requestedByName: "Rani", status: "PENDING", version: 2,
    };
    mockUseAuth.mockReturnValue({ user: { roles: ["SUPERVISOR"] } });
    mockApi.get.mockResolvedValue({ data: approval });
    mockApi.post.mockResolvedValue({ data: { ...approval, status: "REJECTED" } });
    renderAt("/approvals/12", <Approvals />, null, "/approvals/:id");
    const user = userEvent.setup();

    await user.click(await screen.findByRole("button", { name: "Reject" }));
    await user.type(screen.getByLabelText("Reason for rejection"), "Please use the standard device.");
    await user.click(screen.getByRole("button", { name: "Confirm Rejection" }));

    await waitFor(() => expect(mockApi.post).toHaveBeenCalledWith(
      "/approvals/12/reject",
      { version: 2, rejectionReason: "Please use the standard device." },
    ));
  });

  it("downloads the report using the API response filename", async () => {
    mockUseAuth.mockReturnValue({ user: { roles: ["ADMIN"] } });
    mockApi.get.mockImplementation((path) => {
      if (path === "/reports/tickets/preview") return Promise.resolve({ data: { content: [] } });
      if (path === "/reports/tickets") return Promise.resolve({
        data: new Blob(["ticket_number\nKD-0001"]),
        headers: { "content-disposition": 'attachment; filename="tickets.csv"' },
      });
      return Promise.resolve({ data: [] });
    });
    const createObjectURL = vi.fn(() => "blob:test");
    const revokeObjectURL = vi.fn();
    Object.defineProperty(URL, "createObjectURL", { configurable: true, value: createObjectURL });
    Object.defineProperty(URL, "revokeObjectURL", { configurable: true, value: revokeObjectURL });
    const anchorClick = vi.spyOn(HTMLAnchorElement.prototype, "click").mockImplementation(() => {});
    renderAt("/reports", <Reports />);
    const user = userEvent.setup();

    await user.click((await screen.findAllByRole("button", { name: /Export CSV/ }))[0]);

    await waitFor(() => expect(mockApi.get).toHaveBeenCalledWith(
      "/reports/tickets",
      expect.objectContaining({ responseType: "blob" }),
    ));
    expect(createObjectURL).toHaveBeenCalledOnce();
    expect(anchorClick).toHaveBeenCalledOnce();
    expect(revokeObjectURL).toHaveBeenCalledWith("blob:test");
    expect(await screen.findByText("CSV ready")).toBeInTheDocument();
    expect(screen.getByText("tickets.csv has been downloaded.")).toBeInTheDocument();
    anchorClick.mockRestore();
  });

  it("applies the compact mobile report status filter to the preview request", async () => {
    mockUseAuth.mockReturnValue({ user: { roles: ["ADMIN"] } });
    mockApi.get.mockImplementation((path) => path === "/reports/tickets/preview"
      ? Promise.resolve({ data: { content: [{
          id: 31,
          ticketNumber: "KD-0031",
          title: "Access to ERP",
          categoryName: "Access Request",
          status: "OPEN",
          priority: "MEDIUM",
          approvalStatus: "PENDING",
          requiresApproval: true,
          assigneeName: null,
        }] } })
      : Promise.resolve({ data: [] }));
    renderAt("/reports", <Reports />);
    const user = userEvent.setup();
    const scope = await screen.findByRole("region", { name: "Active report scope" });
    expect(await screen.findByText("Awaiting Approval")).toBeInTheDocument();
    expect(screen.getAllByText("Access to ERP").length).toBeGreaterThan(0);

    fireEvent.change(within(scope).getByLabelText("Created Date from"), {
      target: { value: "2026-12-01" },
    });
    await user.selectOptions(within(scope).getByLabelText("Ticket Status"), "IN_PROGRESS");

    await waitFor(() => expect(mockApi.get.mock.calls.some(([path, config]) =>
      path === "/reports/tickets/preview" &&
      config?.params?.status === "IN_PROGRESS" &&
      config?.params?.createdFrom === "2026-12-01T00:00:00+07:00",
    )).toBe(true));
  });

  it("loads approval report previews with the requested status and ticket details", async () => {
    mockApi.get.mockImplementation((path) => {
      if (path === "/reports/approvals/preview") return Promise.resolve({ data: [{
        approvalId: 51,
        ticketNumber: "KD-0051",
        ticketTitle: "New laptop",
        ticketStatus: "OPEN",
        requesterName: "Rani",
        supportTeamName: "IT Support",
        approvalStatus: "PENDING",
      }] });
      if (path === "/categories") return Promise.resolve({ data: [{ id: 8, name: "Hardware" }] });
      return Promise.resolve({ data: [] });
    });
    renderAt("/reports", <Reports />);
    const user = userEvent.setup();

    await user.click(screen.getByRole("tab", { name: "Approval Report" }));

    expect(screen.getAllByText("New laptop").length).toBeGreaterThan(0);
    expect(screen.getAllByText("Awaiting Approval").length).toBeGreaterThan(0);
    await screen.findByRole("option", { name: "Hardware" });
    await user.selectOptions(screen.getByLabelText("Category"), "8");
    await user.click(screen.getByRole("button", { name: "Apply Filters" }));
    await waitFor(() => expect(mockApi.get.mock.calls.some(([path, config]) =>
        path === "/reports/approvals/preview" &&
        config?.params?.page === 0 &&
        config?.params?.categoryId === "8",
      )).toBe(true));
  });

  it("loads administrator dashboard metrics from backend data without requesting tickets", async () => {
    mockUseAuth.mockReturnValue({ user: { fullName: "Maya Putri", roles: ["ADMIN"] } });
    mockApi.get.mockImplementation((path) => {
      if (path === "/users") return Promise.resolve({ data: { totalElements: 4 } });
      if (path === "/support-teams") return Promise.resolve({ data: [{ id: 1, active: true }, { id: 2, active: false }] });
      if (path === "/categories") return Promise.resolve({ data: [{ id: 1 }, { id: 2 }, { id: 3 }] });
      if (path === "/audit-logs") return Promise.resolve({ data: { content: [{ id: 45 }] } });
      return Promise.resolve({ data: [] });
    });

    renderAt("/", <Dashboard />);

    expect(await screen.findByText("Total Users")).toBeInTheDocument();
    expect(screen.getByText("Active Teams")).toBeInTheDocument();
    expect(screen.getByText("Recent Audit Events")).toBeInTheDocument();
    expect(mockApi.get.mock.calls.some(([path]) => path.startsWith("/tickets"))).toBe(false);
  });

  it("renders audit events and applies the mobile filter to the backend request", async () => {
    mockApi.get.mockImplementation((path) => {
      if (path === "/audit-logs") return Promise.resolve({
        data: {
          content: [{ id: 45, actorName: "Maya", action: "TICKET_CREATED", entityType: "TICKET", entityId: "KD-0045", createdAt: "2026-12-22T03:15:00Z" }],
          totalElements: 1,
          totalPages: 1,
        },
      });
      if (path === "/users") return Promise.resolve({ data: { content: [{ id: 8, fullName: "Maya" }] } });
      return Promise.resolve({ data: [] });
    });
    renderAt("/admin/audit", <AuditLogs />);
    const user = userEvent.setup();

    expect(await screen.findByText("AL-0045")).toBeInTheDocument();
    expect(screen.getAllByText("Ticket created").length).toBeGreaterThan(0);
    await user.click(screen.getByRole("button", { name: "Filter" }));
    const dialog = screen.getByRole("dialog");
    await user.selectOptions(within(dialog).getByLabelText("Action"), "TICKET_CREATED");
    await user.click(within(dialog).getByRole("button", { name: "Apply Filters" }));

    await waitFor(() => expect(mockApi.get.mock.calls.some(([path, config]) =>
      path === "/audit-logs" && config?.params?.action === "TICKET_CREATED",
    )).toBe(true));
  });

  it("uses the compact administrator mobile navigation without ticket links", async () => {
    mockUseAuth.mockReturnValue({
      user: { fullName: "Maya Putri", roles: ["ADMIN", "SUPERVISOR"] },
      logout: vi.fn(),
    });
    mockApi.get.mockResolvedValue({ data: { unreadCount: 0 } });
    render(
      <MemoryRouter initialEntries={["/"]}>
        <Routes>
          <Route element={<Shell />}>
            <Route index element={<p>Dashboard content</p>} />
          </Route>
        </Routes>
      </MemoryRouter>,
    );
    const user = userEvent.setup();

    await user.click(screen.getByRole("button", { name: "Open navigation" }));
    const mobileNavigation = screen.getByRole("navigation", { name: "Administrator workspace" });
    expect(within(mobileNavigation).getByRole("link", { name: "Categories" })).toBeInTheDocument();
    expect(within(mobileNavigation).getByRole("link", { name: "Reports" })).toBeInTheDocument();
    expect(within(mobileNavigation).queryByRole("link", { name: "User Management" })).not.toBeInTheDocument();
    expect(within(mobileNavigation).queryByRole("link", { name: /Tickets/ })).not.toBeInTheDocument();
    const desktopWorkspace = screen.getByRole("navigation", { name: "Workspace" });
    expect(within(desktopWorkspace).queryByRole("link", { name: "Approval Requests" })).not.toBeInTheDocument();
    expect(screen.getByText("Close Navigation")).toBeInTheDocument();
  });

  it.each([
    ["REQUESTER", "Requester workspace", ["Dashboard", "My Tickets", "Create Ticket", "Notifications"]],
    ["AGENT", "Agent workspace", ["Dashboard", "My Assigned Tickets", "Notifications"]],
    ["SUPERVISOR", "Supervisor workspace", ["Dashboard", "Team Tickets", "Approval Requests", "Reports", "Notifications"]],
  ])("shows the reference drawer links for %s", async (role, label, links) => {
    mockUseAuth.mockReturnValue({ user: { fullName: "Test User", roles: [role] }, logout: vi.fn() });
    mockApi.get.mockResolvedValue({ data: { unreadCount: 0 } });
    render(
      <MemoryRouter initialEntries={["/"]}>
        <Routes>
          <Route element={<Shell />}><Route index element={<p>Workspace</p>} /></Route>
        </Routes>
      </MemoryRouter>,
    );
    const user = userEvent.setup();

    await user.click(screen.getByRole("button", { name: "Open navigation" }));
    const navigation = screen.getByRole("navigation", { name: label });
    for (const link of links) {
      expect(within(navigation).getByRole("link", { name: link })).toBeInTheDocument();
    }
  });
});
