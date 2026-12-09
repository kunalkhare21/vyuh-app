import { useEffect, useRef, useState, type FormEvent } from 'react';
import {
  Activity, CheckCircle2, FolderKanban, LayoutDashboard, LogOut,
  Settings, ShieldCheck, Trash2, Users
} from 'lucide-react';
import { clearPlatformAdminLogin, platformAdminRequest } from './services/api';

type AdminView = 'overview' | 'modules' | 'workspaces' | 'admins' | 'settings';
type Plan = 'FREE' | 'PAID';

type Overview = {
  users: number;
  workspaces: number;
  enabledModules: number;
  totalModules: number;
};

type PlatformModule = {
  moduleKey: string;
  name: string;
  category: string;
  description: string;
  enabled: boolean;
  freeEnabled: boolean;
  paidEnabled: boolean;
  displayOrder: number;
};

type WorkspaceSummary = {
  id: number;
  name: string;
  subscriptionTier: Plan;
  memberCount: number;
  createdAt: string | null;
};

type OrganizationEmployee = {
  userId: number;
  fullName: string;
  email: string;
  role: string;
  accountStatus: string;
  createdAt: string | null;
};

type PlatformAdminSummary = {
  id: number | null;
  email: string;
  role: string;
  createdByEmail: string | null;
  createdAt: string | null;
};

type PlatformSettings = {
  maintenanceMode: boolean;
};

type FlashMessage = {
  text: string;
  isError: boolean;
};

const viewNames: Record<AdminView, string> = {
  overview: 'Overview',
  modules: 'Modules & plans',
  workspaces: 'Organizations',
  admins: 'Platform admins',
  settings: 'Platform settings'
};

function isAdminView(value: string): value is AdminView {
  return value in viewNames;
}

function dateLabel(value: string | null): string {
  if (!value) return '—';
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? '—' : date.toLocaleDateString();
}

function errorText(error: unknown): string {
  return error instanceof Error ? error.message : 'The request could not be completed.';
}

function formText(form: FormData, name: string): string {
  return String(form.get(name) ?? '').trim();
}

export default function PlatformAdminDashboard() {
  const token = sessionStorage.getItem('vyuh_platform_admin_token');
  const role = sessionStorage.getItem('vyuh_platform_admin_role');
  const email = sessionStorage.getItem('vyuh_platform_admin_email') || 'Platform admin';
  const isPrimaryAdmin = role === 'PRIMARY_SUPER_ADMIN';
  const membersRef = useRef<HTMLElement>(null);

  const [activeView, setActiveView] = useState<AdminView>(() => {
    const hash = window.location.hash.slice(1);
    return isAdminView(hash) && (hash !== 'admins' || isPrimaryAdmin)
      ? hash
      : 'overview';
  });
  const [message, setMessage] = useState<FlashMessage | null>(null);
  const [overview, setOverview] = useState<Overview | null>(null);
  const [modules, setModules] = useState<PlatformModule[]>([]);
  const [workspaces, setWorkspaces] = useState<WorkspaceSummary[]>([]);
  const [platformAdmins, setPlatformAdmins] = useState<PlatformAdminSummary[]>([]);
  const [maintenanceMode, setMaintenanceMode] = useState(false);
  const [selectedWorkspace, setSelectedWorkspace] = useState<WorkspaceSummary | null>(null);
  const [employees, setEmployees] = useState<OrganizationEmployee[]>([]);
  const [workspacePlans, setWorkspacePlans] = useState<Record<number, Plan>>({});
  const [initialLoading, setInitialLoading] = useState(true);
  const [creatingModule, setCreatingModule] = useState(false);
  const [creatingWorkspace, setCreatingWorkspace] = useState(false);
  const [creatingAdmin, setCreatingAdmin] = useState(false);
  const [savingSettings, setSavingSettings] = useState(false);
  const [savingModuleKey, setSavingModuleKey] = useState<string | null>(null);
  const [savingWorkspaceId, setSavingWorkspaceId] = useState<number | null>(null);
  const [loadingEmployeesId, setLoadingEmployeesId] = useState<number | null>(null);
  const [removingAdminId, setRemovingAdminId] = useState<number | null>(null);

  function showMessage(text: string, isError = false) {
    setMessage({ text, isError });
  }

  useEffect(() => {
    if (!message) return;
    const timer = window.setTimeout(() => setMessage(null), 5000);
    return () => window.clearTimeout(timer);
  }, [message]);

  useEffect(() => {
    if (!token || !role) {
      clearPlatformAdminLogin();
      window.location.replace('/');
      return;
    }

    let active = true;
    async function loadDashboard() {
      setInitialLoading(true);
      try {
        const [overviewResult, moduleResult, workspaceResult, settingsResult] =
          await Promise.all([
            platformAdminRequest<Overview>('/platform-admin/overview'),
            platformAdminRequest<PlatformModule[]>('/platform-admin/modules'),
            platformAdminRequest<WorkspaceSummary[]>('/platform-admin/workspaces'),
            platformAdminRequest<PlatformSettings>('/platform-admin/settings')
          ]);
        const adminResult = isPrimaryAdmin
          ? await platformAdminRequest<PlatformAdminSummary[]>('/platform-admin/admins')
          : [];

        if (!active) return;
        setOverview(overviewResult);
        setModules(moduleResult);
        setWorkspaces(workspaceResult);
        setPlatformAdmins(adminResult);
        setMaintenanceMode(settingsResult.maintenanceMode);
      } catch (error) {
        if (active) showMessage(errorText(error), true);
      } finally {
        if (active) setInitialLoading(false);
      }
    }

    void loadDashboard();
    return () => {
      active = false;
    };
  }, [isPrimaryAdmin, role, token]);

  useEffect(() => {
    function syncViewFromHash() {
      const hash = window.location.hash.slice(1);
      const requestedView = isAdminView(hash) ? hash : 'overview';
      setActiveView(requestedView === 'admins' && !isPrimaryAdmin
        ? 'overview'
        : requestedView);
    }

    window.addEventListener('hashchange', syncViewFromHash);
    return () => window.removeEventListener('hashchange', syncViewFromHash);
  }, [isPrimaryAdmin]);

  function switchView(view: AdminView) {
    const safeView = view === 'admins' && !isPrimaryAdmin ? 'overview' : view;
    setActiveView(safeView);
    if (window.location.hash !== `#${safeView}`) {
      window.history.replaceState(null, '', `${window.location.pathname}#${safeView}`);
    }
  }

  function signOut() {
    clearPlatformAdminLogin();
    window.location.assign('/');
  }

  async function refreshOverview() {
    setOverview(await platformAdminRequest<Overview>('/platform-admin/overview'));
  }

  async function saveModule(module: PlatformModule) {
    setSavingModuleKey(module.moduleKey);
    try {
      await platformAdminRequest(
        `/platform-admin/modules/${encodeURIComponent(module.moduleKey)}`,
        {
          method: 'PUT',
          body: JSON.stringify({
            name: module.name,
            category: module.category,
            description: module.description,
            displayOrder: module.displayOrder,
            enabled: module.enabled,
            freeEnabled: module.freeEnabled,
            paidEnabled: module.paidEnabled
          })
        }
      );
      await Promise.all([
        refreshOverview(),
        platformAdminRequest<PlatformModule[]>('/platform-admin/modules')
          .then(setModules)
      ]);
      showMessage(`${module.name} access updated.`);
    } catch (error) {
      showMessage(errorText(error), true);
    } finally {
      setSavingModuleKey(null);
    }
  }

  async function createModule(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const fields = new FormData(form);
    setCreatingModule(true);
    try {
      await platformAdminRequest('/platform-admin/modules', {
        method: 'POST',
        body: JSON.stringify({
          moduleKey: formText(fields, 'moduleKey'),
          name: formText(fields, 'name'),
          category: formText(fields, 'category'),
          description: formText(fields, 'description'),
          displayOrder: Number(fields.get('displayOrder')),
          enabled: fields.has('enabled'),
          freeEnabled: fields.has('freeEnabled'),
          paidEnabled: fields.has('paidEnabled')
        })
      });
      form.reset();
      await Promise.all([
        platformAdminRequest<PlatformModule[]>('/platform-admin/modules')
          .then(setModules),
        refreshOverview()
      ]);
      showMessage('Module added to the catalog.');
    } catch (error) {
      showMessage(errorText(error), true);
    } finally {
      setCreatingModule(false);
    }
  }

  async function loadEmployees(workspace: WorkspaceSummary) {
    setLoadingEmployeesId(workspace.id);
    try {
      const result = await platformAdminRequest<OrganizationEmployee[]>(
        `/platform-admin/workspaces/${workspace.id}/members`
      );
      setSelectedWorkspace(workspace);
      setEmployees(result);
      window.setTimeout(() => {
        membersRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' });
      }, 0);
    } catch (error) {
      showMessage(errorText(error), true);
    } finally {
      setLoadingEmployeesId(null);
    }
  }

  async function saveWorkspacePlan(workspace: WorkspaceSummary) {
    const plan = workspacePlans[workspace.id] ?? workspace.subscriptionTier;
    setSavingWorkspaceId(workspace.id);
    try {
      const result = await platformAdminRequest<WorkspaceSummary>(
        `/platform-admin/workspaces/${workspace.id}/plan`,
        { method: 'PUT', body: JSON.stringify({ plan }) }
      );
      setWorkspaces(current => current.map(item => item.id === result.id ? result : item));
      showMessage(`Plan updated for ${workspace.name}.`);
    } catch (error) {
      showMessage(errorText(error), true);
    } finally {
      setSavingWorkspaceId(null);
    }
  }

  async function createWorkspace(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const fields = new FormData(form);
    setCreatingWorkspace(true);
    try {
      const result = await platformAdminRequest<{
        adminEmail: string;
      }>('/platform-admin/workspaces', {
        method: 'POST',
        body: JSON.stringify({
          workspaceName: formText(fields, 'workspaceName'),
          adminFullName: formText(fields, 'adminFullName'),
          adminEmail: formText(fields, 'adminEmail'),
          adminPassword: String(fields.get('adminPassword') ?? ''),
          plan: formText(fields, 'plan')
        })
      });
      form.reset();
      const [workspaceResult, overviewResult] = await Promise.all([
        platformAdminRequest<WorkspaceSummary[]>('/platform-admin/workspaces'),
        platformAdminRequest<Overview>('/platform-admin/overview')
      ]);
      setWorkspaces(workspaceResult);
      setOverview(overviewResult);
      showMessage(`Organization created. The first admin account is ${result.adminEmail}. Share its initial password securely.`);
    } catch (error) {
      showMessage(errorText(error), true);
    } finally {
      setCreatingWorkspace(false);
    }
  }

  async function loadPlatformAdmins() {
    setPlatformAdmins(
      await platformAdminRequest<PlatformAdminSummary[]>('/platform-admin/admins')
    );
  }

  async function createPlatformAdmin(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!isPrimaryAdmin) return;
    const form = event.currentTarget;
    const fields = new FormData(form);
    setCreatingAdmin(true);
    try {
      await platformAdminRequest('/platform-admin/admins', {
        method: 'POST',
        body: JSON.stringify({
          email: formText(fields, 'email'),
          password: String(fields.get('password') ?? '')
        })
      });
      form.reset();
      await loadPlatformAdmins();
      showMessage('Secondary platform admin created. Share the initial password securely.');
    } catch (error) {
      showMessage(errorText(error), true);
    } finally {
      setCreatingAdmin(false);
    }
  }

  async function removePlatformAdmin(admin: PlatformAdminSummary) {
    if (!isPrimaryAdmin || !admin.id) return;
    if (!window.confirm(`Remove platform admin ${admin.email}?`)) return;
    setRemovingAdminId(admin.id);
    try {
      await platformAdminRequest(`/platform-admin/admins/${admin.id}`, {
        method: 'DELETE'
      });
      await loadPlatformAdmins();
      showMessage('Platform admin removed.');
    } catch (error) {
      showMessage(errorText(error), true);
    } finally {
      setRemovingAdminId(null);
    }
  }

  async function saveSettings(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setSavingSettings(true);
    try {
      const result = await platformAdminRequest<PlatformSettings>(
        '/platform-admin/settings',
        {
          method: 'PUT',
          body: JSON.stringify({ maintenanceMode })
        }
      );
      setMaintenanceMode(result.maintenanceMode);
      showMessage('Platform settings saved.');
    } catch (error) {
      showMessage(errorText(error), true);
    } finally {
      setSavingSettings(false);
    }
  }

  if (!token || !role) return null;

  const navigation = [
    { key: 'overview' as const, label: 'Overview', icon: LayoutDashboard },
    { key: 'modules' as const, label: 'Modules & plans', icon: FolderKanban },
    { key: 'workspaces' as const, label: 'Organizations', icon: Users },
    ...(isPrimaryAdmin
      ? [{ key: 'admins' as const, label: 'Platform admins', icon: ShieldCheck }]
      : []),
    { key: 'settings' as const, label: 'Platform settings', icon: Settings }
  ];

  return (
    <div className="admin-page">
      <aside className="sidebar">
        <a className="brand" href="/platform-admin/dashboard.html">
          <span className="brand-mark">V</span>
          <span>VYUH<small>PLATFORM</small></span>
        </a>
        <p className="sidebar-label">CONTROL CENTER</p>
        <nav className="side-nav" aria-label="Platform administration">
          {navigation.map(({ key, label, icon: Icon }) => (
            <button
              key={key}
              type="button"
              className={`nav-link${activeView === key ? ' active' : ''}`}
              onClick={() => switchView(key)}
            >
              <span><Icon size={16} aria-hidden="true" /></span>
              {label}
            </button>
          ))}
        </nav>
        <div className="sidebar-footer">
          <span className="status-dot" />
          <span>Platform control plane</span>
        </div>
      </aside>

      <main className="admin-main">
        <header className="topbar">
          <div>
            <p className="eyebrow">VYUH ADMINISTRATION</p>
            <h1>{viewNames[activeView]}</h1>
          </div>
          <div className="admin-identity">
            <span>{email}{isPrimaryAdmin ? ' · Primary super admin' : ' · Platform admin'}</span>
            <button className="button button-outline" type="button" onClick={signOut}>
              <LogOut size={15} aria-hidden="true" /> Sign out
            </button>
          </div>
        </header>

        {message && (
          <div className={`global-message${message.isError ? ' error' : ' info'}`} role="status">
            {message.text}
          </div>
        )}

        {activeView === 'overview' && (
          <section className="view-panel active">
            <div className="intro-panel">
              <div>
                <p className="eyebrow">PLATFORM HEALTH</p>
                <h2>Manage Vyuh from one place.</h2>
                <p>Control modules and plans, then provision customer organizations and their first organization admin.</p>
              </div>
              <span className="intro-symbol">V</span>
            </div>
            <div className="stat-grid">
              <article className="stat-card">
                <span>Registered users</span>
                <strong>{initialLoading ? '—' : overview?.users ?? 0}</strong>
                <small>Across the platform</small>
              </article>
              <article className="stat-card">
                <span>Organizations</span>
                <strong>{initialLoading ? '—' : overview?.workspaces ?? 0}</strong>
                <small>Customer tenants</small>
              </article>
              <article className="stat-card">
                <span>Enabled modules</span>
                <strong>{initialLoading ? '—' : overview?.enabledModules ?? 0}</strong>
                <small>{overview ? `${overview.totalModules} modules configured` : 'Modules configured'}</small>
              </article>
            </div>
            <article className="notice-card">
              <div className="notice-icon"><Activity size={15} aria-hidden="true" /></div>
              <div>
                <h3>Plan and billing note</h3>
                <p>Free/Paid access is enforced by the API. Workspace plans are assigned manually; no payment provider or automatic billing is connected.</p>
              </div>
            </article>
            <div className="section-title">
              <div><p className="eyebrow">QUICK ACCESS</p><h2>Platform controls</h2></div>
            </div>
            <div className="quick-grid">
              <button type="button" className="quick-card" onClick={() => switchView('modules')}>
                <span><FolderKanban size={18} /></span>
                <strong>Module access</strong>
                <small>Enable or restrict features by plan</small>
              </button>
              <button type="button" className="quick-card" onClick={() => switchView('workspaces')}>
                <span><Users size={18} /></span>
                <strong>Organizations</strong>
                <small>Create tenants and assign plans</small>
              </button>
              <button type="button" className="quick-card" onClick={() => switchView('settings')}>
                <span><Settings size={18} /></span>
                <strong>Platform settings</strong>
                <small>Maintenance and access policy</small>
              </button>
            </div>
          </section>
        )}

        {activeView === 'modules' && (
          <section className="view-panel active">
            <div className="section-title">
              <div>
                <p className="eyebrow">FEATURE CATALOG</p>
                <h2>Modules &amp; plan access</h2>
                <p>Global switches apply to every workspace. Tier switches decide whether Free and Paid workspaces can use each module.</p>
              </div>
            </div>
            <div className="module-list" aria-live="polite">
              {modules.length === 0 && !initialLoading
                ? <p className="empty-cell">No modules are configured.</p>
                : modules.map(module => (
                  <article className="module-card" key={module.moduleKey}>
                    <div className="module-head">
                      <div className="module-title">
                        <div>
                          <h3>{module.name}</h3>
                          <p>{module.description}</p>
                          <span className="module-key">{module.moduleKey}</span>
                        </div>
                      </div>
                      <span className="module-category">{module.category}</span>
                    </div>
                    <div className="module-controls">
                      {([
                        ['enabled', 'Module enabled'],
                        ['freeEnabled', 'Free plan'],
                        ['paidEnabled', 'Paid plan']
                      ] as const).map(([field, label]) => (
                        <label
                          key={field}
                          className={`check-control${field === 'enabled' ? ' global-switch' : ''}`}
                        >
                          <input
                            type="checkbox"
                            checked={module[field]}
                            onChange={event => setModules(current => current.map(item =>
                              item.moduleKey === module.moduleKey
                                ? { ...item, [field]: event.target.checked }
                                : item
                            ))}
                          />
                          <span>{label}</span>
                        </label>
                      ))}
                      <button
                        type="button"
                        className="button button-outline"
                        disabled={savingModuleKey === module.moduleKey}
                        onClick={() => void saveModule(module)}
                      >
                        {savingModuleKey === module.moduleKey ? 'Saving…' : 'Save access'}
                      </button>
                    </div>
                  </article>
                ))}
            </div>
            <details className="create-panel">
              <summary><span>Add a module to the catalog</span><span className="summary-help">For future features</span></summary>
              <form className="create-module-form" onSubmit={createModule}>
                <label>Module key<input name="moduleKey" pattern="[a-z][a-z0-9-]{1,79}" placeholder="example-module" required /></label>
                <label>Name<input name="name" maxLength={120} required /></label>
                <label>Category<input name="category" maxLength={80} placeholder="Collaboration" required /></label>
                <label className="wide-field">Description<input name="description" maxLength={300} required /></label>
                <label>Display order<input name="displayOrder" type="number" min={0} defaultValue={100} required /></label>
                <div className="create-checks">
                  <label><input name="enabled" type="checkbox" defaultChecked /> Enabled</label>
                  <label><input name="freeEnabled" type="checkbox" defaultChecked /> Free</label>
                  <label><input name="paidEnabled" type="checkbox" defaultChecked /> Paid</label>
                </div>
                <button className="button button-primary" type="submit" disabled={creatingModule}>
                  {creatingModule ? 'Adding…' : 'Add module'}
                </button>
              </form>
            </details>
            <p className="field-hint">Adding a catalog entry does not create application functionality. Future API endpoints must also be connected to the module access guard.</p>
          </section>
        )}

        {activeView === 'workspaces' && (
          <section className="view-panel active">
            <div className="section-title">
              <div>
                <p className="eyebrow">CUSTOMER ACCOUNTS</p>
                <h2>Organizations</h2>
                <p>Each organization is a tenant workspace. Create it here and provision its first administrator.</p>
              </div>
            </div>
            <form className="create-panel create-module-form" onSubmit={createWorkspace}>
              <h3 className="wide-field">Create an organization</h3>
              <label>Organization name<input name="workspaceName" required maxLength={120} placeholder="e.g. Acme Projects" /></label>
              <label>Organization admin name<input name="adminFullName" required maxLength={120} autoComplete="name" placeholder="Full name" /></label>
              <label>Organization admin email<input name="adminEmail" type="email" required maxLength={254} autoComplete="email" placeholder="admin@company.com" /></label>
              <label>Initial password<input name="adminPassword" type="password" required minLength={8} maxLength={72} autoComplete="new-password" placeholder="At least 8 characters" /></label>
              <label>Plan<select name="plan" required defaultValue="FREE"><option value="FREE">Free</option><option value="PAID">Paid</option></select></label>
              <p className="field-hint wide-field">Use a unique email address. Share the initial password securely with the account owner.</p>
              <button className="button button-primary" type="submit" disabled={creatingWorkspace}>
                {creatingWorkspace ? 'Creating…' : 'Create organization'}
              </button>
            </form>
            <div className="table-wrap">
              <table>
                <thead><tr><th>Organization</th><th>Employees</th><th>Created</th><th>Plan</th><th /></tr></thead>
                <tbody>
                  {workspaces.length === 0
                    ? <tr><td colSpan={5} className="empty-cell">{initialLoading ? 'Loading organizations…' : 'No organizations have been created yet.'}</td></tr>
                    : workspaces.map(workspace => (
                      <tr key={workspace.id}>
                        <td>
                          <span className="workspace-name">{workspace.name}</span>
                          <span className="workspace-id">Organization #{workspace.id}</span>
                        </td>
                        <td>{workspace.memberCount}</td>
                        <td>{dateLabel(workspace.createdAt)}</td>
                        <td>
                          <select
                            className="plan-select"
                            aria-label={`Plan for ${workspace.name}`}
                            value={workspacePlans[workspace.id] ?? workspace.subscriptionTier}
                            onChange={event => setWorkspacePlans(current => ({
                              ...current,
                              [workspace.id]: event.target.value as Plan
                            }))}
                          >
                            <option value="FREE">Free</option>
                            <option value="PAID">Paid</option>
                          </select>
                        </td>
                        <td className="table-actions">
                          <button
                            className="button button-outline"
                            type="button"
                            disabled={loadingEmployeesId === workspace.id}
                            onClick={() => void loadEmployees(workspace)}
                          >
                            {loadingEmployeesId === workspace.id ? 'Loading…' : 'View employees'}
                          </button>
                          <button
                            className="button button-outline save-plan"
                            type="button"
                            disabled={savingWorkspaceId === workspace.id}
                            onClick={() => void saveWorkspacePlan(workspace)}
                          >
                            {savingWorkspaceId === workspace.id ? 'Saving…' : 'Save'}
                          </button>
                        </td>
                      </tr>
                    ))}
                </tbody>
              </table>
            </div>
            {selectedWorkspace && (
              <section className="organization-members" ref={membersRef}>
                <div className="section-title">
                  <div>
                    <p className="eyebrow">ORGANIZATION USERS</p>
                    <h2>{selectedWorkspace.name} employees ({employees.length})</h2>
                  </div>
                </div>
                <div className="table-wrap">
                  <table>
                    <thead><tr><th>Name</th><th>Email</th><th>Workspace role</th><th>Account status</th><th>Created</th></tr></thead>
                    <tbody>
                      {employees.length === 0
                        ? <tr><td colSpan={5} className="empty-cell">No employees are assigned to this organization.</td></tr>
                        : employees.map(employee => (
                          <tr key={employee.userId}>
                            <td>{employee.fullName}</td>
                            <td>{employee.email}</td>
                            <td>{employee.role}</td>
                            <td>{employee.accountStatus}</td>
                            <td>{dateLabel(employee.createdAt)}</td>
                          </tr>
                        ))}
                    </tbody>
                  </table>
                </div>
              </section>
            )}
          </section>
        )}

        {activeView === 'admins' && isPrimaryAdmin && (
          <section className="view-panel active">
            <div className="section-title">
              <div>
                <p className="eyebrow">PLATFORM ACCESS</p>
                <h2>Platform admins</h2>
                <p>The primary super admin manages these accounts. Secondary admins can manage organizations and modules, but cannot create or remove platform admins.</p>
              </div>
            </div>
            <form className="create-panel create-module-form" onSubmit={createPlatformAdmin}>
              <h3>Create a secondary platform admin</h3>
              <label>Admin email<input name="email" type="email" required maxLength={254} autoComplete="email" /></label>
              <label>Initial password<input name="password" type="password" required minLength={12} maxLength={72} autoComplete="new-password" placeholder="At least 12 characters" /></label>
              <p className="field-hint wide-field">The primary super admin is protected and cannot be deleted. Share this initial password securely.</p>
              <button className="button button-primary" type="submit" disabled={creatingAdmin}>
                {creatingAdmin ? 'Creating…' : 'Create platform admin'}
              </button>
            </form>
            <div className="table-wrap">
              <table>
                <thead><tr><th>Email</th><th>Role</th><th>Created by</th><th>Created</th><th /></tr></thead>
                <tbody>
                  {platformAdmins.length === 0
                    ? <tr><td colSpan={5} className="empty-cell">{initialLoading ? 'Loading admins…' : 'No platform admin accounts found.'}</td></tr>
                    : platformAdmins.map(admin => (
                      <tr key={admin.id ?? admin.email}>
                        <td>{admin.email}</td>
                        <td>{admin.role === 'PRIMARY_SUPER_ADMIN' ? 'Primary Super Admin' : 'Platform Admin'}</td>
                        <td>{admin.createdByEmail || 'System configuration'}</td>
                        <td>{dateLabel(admin.createdAt)}</td>
                        <td className="table-actions">
                          {admin.id
                            ? <button className="button button-outline danger-button" type="button" disabled={removingAdminId === admin.id} onClick={() => void removePlatformAdmin(admin)}>
                                <Trash2 size={14} /> {removingAdminId === admin.id ? 'Removing…' : 'Remove'}
                              </button>
                            : <span>Protected</span>}
                        </td>
                      </tr>
                    ))}
                </tbody>
              </table>
            </div>
          </section>
        )}

        {activeView === 'settings' && (
          <section className="view-panel active">
            <div className="section-title">
              <div>
                <p className="eyebrow">PLATFORM CONFIGURATION</p>
                <h2>Platform settings</h2>
                <p>Maintenance mode blocks regular API traffic while keeping this dashboard available. Sign-ups are managed through organization provisioning.</p>
              </div>
            </div>
            <form className="settings-card" onSubmit={saveSettings}>
              <label className="setting-row">
                <span><strong>Maintenance mode</strong><small>Temporarily return a maintenance response from regular API endpoints.</small></span>
                <input type="checkbox" checked={maintenanceMode} onChange={event => setMaintenanceMode(event.target.checked)} />
              </label>
              <button className="button button-primary" type="submit" disabled={savingSettings}>
                {savingSettings ? 'Saving…' : 'Save settings'}
              </button>
            </form>
            <article className="notice-card">
              <div className="notice-icon">i</div>
              <div><h3>Closed, organization-based onboarding</h3><p>Public sign-up is disabled. Create organizations here; account owners can create their own team accounts from Vyuh.</p></div>
            </article>
            <article className="notice-card warning-card">
              <div className="notice-icon">!</div>
              <div><h3>Admin credentials are server-managed</h3><p>Set or rotate <code>PLATFORM_ADMIN_EMAIL</code> and <code>PLATFORM_ADMIN_PASSWORD</code> in the backend environment, then restart the backend. Do not reuse an app account password.</p></div>
            </article>
          </section>
        )}
      </main>
    </div>
  );
}
