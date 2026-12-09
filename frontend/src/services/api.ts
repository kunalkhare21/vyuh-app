
const configuredApiBaseUrl = import.meta.env.VITE_API_BASE_URL?.trim();

export const API_BASE_URL = (
  configuredApiBaseUrl || 'http://localhost:8080/api'
).replace(/\/+$/, '');

export type AuthUser = {
  userId: number;
  fullName: string;
  email: string;
};

export type LoginResponse = AuthUser & {
  accessToken: string;
  tokenType: string;
};

export type PlatformAdminLoginResponse = {
  token: string;
  email: string;
  role: string;
};

export type SignInResult =
  | { kind: 'platform-admin'; response: PlatformAdminLoginResponse }
  | { kind: 'user'; response: LoginResponse };

export type WorkspaceContext = {
  workspaceId: number;
  workspaceName: string;
  role: string;
};

export type Project = {
  id: number;
  name: string;
  projectKey: string;
  description?: string | null;
  workspaceId: number;
};

export type IssueStatus = string;

export type WorkflowCategory = 'TODO' | 'IN_PROGRESS' | 'DONE';

export type WorkflowStatus = {
  id: number;
  statusKey: string;
  name: string;
  category: WorkflowCategory;
  position: number;
  initial: boolean;
  active: boolean;
  createdAt: string;
};

export type WorkflowTransition = {
  id: number;
  fromStatusId: number;
  toStatusId: number;
  name: string;
  enabled: boolean;
  createdAt: string;
  rules: WorkflowTransitionRules | null;
};

export type WorkflowConfiguration = {
  workflowId: number;
  projectId: number;
  name: string;
  description: string | null;
  defaultWorkflow: boolean;
  statuses: WorkflowStatus[];
  transitions: WorkflowTransition[];
};

export type CreateWorkflowStatusRequest = {
  statusKey: string;
  name: string;
  category: WorkflowCategory;
  position: number;
  initial: boolean;
};

export type UpdateWorkflowStatusRequest = {
  name: string;
  category: WorkflowCategory;
  position: number;
};

export type WorkflowTransitionRequest = {
  fromStatusId: number;
  toStatusId: number;
  name: string;
  enabled: boolean;
};
export type WorkflowTransitionRulesRequest = {
  allowedRoles: string[];
  conditions: string[];
  validators: string[];
  requireAssignee: boolean;
  requireAcceptanceCriteria: boolean;
  requireStoryPoints: boolean;
  approvalStages: WorkflowApprovalStage[];
};

export type WorkflowApprovalStage = {
  stageOrder: number;
  name: string;
  approverRole: string | null;
  approverUserId: number | null;
};

export type WorkflowTransitionRules = WorkflowTransitionRulesRequest & {
  id: number;
  transitionId: number;
  createdAt: string;
  updatedAt: string;
};

export type WorkflowApprovalStep = {
  id: number;
  stageOrder: number;
  stageName: string;
  approverRole: string | null;
  approverUserId: number | null;
  approverName: string | null;
  status: 'NOT_STARTED' | 'PENDING' | 'APPROVED' | 'REJECTED';
  actedBy: number | null;
  actedByName: string | null;
  comment: string | null;
  actedAt: string | null;
  canCurrentUserAct: boolean;
};

export type WorkflowApprovalRun = {
  id: number;
  issueId: number;
  transitionName: string;
  fromStatusKey: string;
  toStatusKey: string;
  status: 'PENDING' | 'APPROVED' | 'REJECTED';
  currentStageOrder: number;
  requestedBy: number;
  requesterName: string;
  createdAt: string;
  completedAt: string | null;
  steps: WorkflowApprovalStep[];
};


export type Issue = {
  id: number;
  projectId: number;
  issueKey: string;
  summary: string;
  description?: string | null;
  issueType: 'TASK' | 'BUG' | 'STORY' | 'EPIC' | 'SUB_TASK';
  status: IssueStatus;
  priority: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  reporterId: number;
  assigneeId: number | null;
  createdAt: string | null;
  updatedAt: string | null;
  epicId: number | null;
  parentIssueId: number | null;
  storyPoints: number | null;
  acceptanceCriteria: string | null;
  backlogRank: string | null;
  sprintId: number | null;
  fixVersionId: number | null;
  affectedVersionId: number | null;
  startDate: string | null;
  dueDate: string | null;
};

export type IssueWorklog = {
  id: number;
  projectId: number;
  issueId: number;
  userId: number;
  minutesSpent: number;
  comment: string | null;
  createdAt: string;
  updatedAt: string;
};

export type WorkspaceMember = {
  userId: number;
  fullName: string;
  email: string;
  role: string;
};

export type WorkspaceRole = 'OWNER' | 'ADMIN' | 'MEMBER';

export type WorkspaceDetails = {
  id: number;
  name: string;
  role: WorkspaceRole;
  createdAt: string;
};

export type WorkspaceInvitation = {
  id: number;
  workspaceId: number;
  workspaceName: string;
  inviterUserId: number;
  inviterName: string;
  inviteeUserId: number | null;
  inviteeName: string | null;
  inviteeEmail: string;
  role: WorkspaceRole;
  status: 'PENDING' | 'ACCEPTED' | 'DECLINED' | 'EXPIRED';
  createdAt: string;
  expiresAt: string;
  respondedAt: string | null;
};

export type WorkspaceAdminPermissions = {
  workspaceId: number;
  canRenameWorkspace: boolean;
  canAddMembers: boolean;
  canSendInvitations: boolean;
  canRemoveMembers: boolean;
  canChangeMemberRoles: boolean;
  canManagePermissions: boolean;
  canCreateProjects: boolean;
  canDeleteProjects: boolean;
  canManageProjectSettings: boolean;
};
export type IssueComment = {
  id: number;
  issueId: number;
  userId: number;
  authorName: string;
  content: string;
  createdAt: string;
  updatedAt: string;
  attachments?: IssueAttachment[];
};

export type IssueActivity = {
  id: number;
  issueId: number;
  actorId: number;
  actorName: string;
  action: string;
  fieldName: string | null;
  oldValue: string | null;
  newValue: string | null;
  createdAt: string;
};

export type IssueAttachment = {
  id: number;
  issueId: number;
  commentId: number | null;
  uploaderId: number;
  uploaderName: string;
  fileName: string;
  contentType: string;
  fileSize: number;
  createdAt: string;
  downloadUrl: string;
};

export type IssueWatcher = {
  userId: number;
  fullName: string;
  email: string;
  watching: boolean;
};

export type Notification = {
  id: number;
  workspaceId: number;
  issueId: number | null;
  projectId: number | null;
  actorUserId: number | null;
  actorName: string;
  type: string;
  title: string;
  message: string;
  read: boolean;
  createdAt: string;
  readAt: string | null;
};

export type NotificationPreferences = {
  workspaceId: number;
  userId: number;
  mentionsEnabled: boolean;
  commentsEnabled: boolean;
  assignmentsEnabled: boolean;
  issueUpdatesEnabled: boolean;
  workflowApprovalsEnabled: boolean;
  emailEnabled: boolean;
  emailDeliveryAvailable: boolean;
  updatedAt: string | null;
};

export type WorkloadMemberSummary = {
  userId: number;
  fullName: string;
  email: string;
  role: string;
  assignedIssueCount: number;
  storyPoints: number;
  estimatedMinutes: number;
  completedIssueCount: number;
  blockedIssueCount: number;
  overdueIssueCount: number;
  loadPercent: number;
  workloadStatus: 'OVERLOADED' | 'BALANCED' | 'UNDERUTILIZED';
};

export type WorkloadOverview = {
  workspaceId: number;
  projectId: number | null;
  sprintId: number | null;
  memberId: number | null;
  periodLabel: string;
  totalMembers: number;
  totalIssues: number;
  totalStoryPoints: number;
  totalEstimatedMinutes: number;
  capacityMinutes: number;
  teamUtilizationPercent: number;
  overdueIssues: number;
  blockedIssues: number;
  members: WorkloadMemberSummary[];
  overloadedMembers: WorkloadMemberSummary[];
  underutilizedMembers: WorkloadMemberSummary[];
};

export type ReleaseVersion = {
  id: number;
  projectId: number;
  name: string;
  version: string;
  description: string | null;
  releaseDate: string | null;
  status: 'UNRELEASED' | 'RELEASED';
  issueCount: number;
  completedIssueCount: number;
  remainingIssueCount: number;
  overdueIssueCount: number;
  completedStoryPoints: number;
  remainingStoryPoints: number;
  createdAt: string | null;
  updatedAt: string | null;
};

export type EpicRoadmapItem = {
  epicId: number;
  issueKey: string;
  summary: string;
  startDate: string | null;
  dueDate: string | null;
  issueCount: number;
  completedIssueCount: number;
  totalStoryPoints: number;
  completedStoryPoints: number;
};

export type IssueDependency = {
  id: number;
  issueId: number;
  linkedIssueId: number;
  linkType: 'BLOCKS' | 'BLOCKED_BY' | 'RELATES_TO';
  linkedIssueKey: string;
  linkedIssueSummary: string;
  linkedIssueStatus: string;
  createdAt: string | null;
};

export type SprintCapacityMember = {
  userId: number;
  fullName: string;
  email: string;
  capacityPoints: number | null;
  assignedStoryPoints: number;
  remainingPoints: number | null;
  overCapacity: boolean;
};

export type SprintCapacity = {
  sprintId: number;
  sprintName: string;
  totalCapacityPoints: number;
  totalAssignedStoryPoints: number;
  members: SprintCapacityMember[];
};

export type SprintStatus = 'FUTURE' | 'ACTIVE' | 'COMPLETED';

export type Sprint = {
  id: number;
  projectId: number;
  name: string;
  goal: string | null;
  status: SprintStatus;
  startDate: string | null;
  endDate: string | null;
  createdBy: number;
  startedAt: string | null;
  completedAt: string | null;
  createdAt: string;
  updatedAt: string;
  totalIssueCount: number;
  completedIssueCount: number;
};

export type SprintReportIssueSnapshot = {
  issueId: number | null;
  issueKey: string;
  summary: string;
  issueType: string;
  priority: string;
  status: string;
  storyPoints: number | null;
  assigneeId: number | null;
};

export type SprintReportHistoryEvent = {
  id: number;
  issueId: number | null;
  issueKey: string;
  summary: string;
  eventType: string;
  issueStatus: string;
  storyPoints: number | null;
  actorUserId: number | null;
  eventAt: string;
};

export type SprintReportDailyProgress = {
  date: string;
  remainingStoryPoints: number;
  idealRemainingStoryPoints: number | null;
  completedStoryPoints: number;
  totalScopeStoryPoints: number;
};

export type SprintReport = {
  sprintId: number;
  sprintName: string;
  sprintStatus: SprintStatus;
  sprintGoal: string | null;
  startDate: string | null;
  endDate: string | null;
  startedAt: string | null;
  completedAt: string | null;
  committedBaselineAvailable: boolean;
  committedIssueCount: number;
  committedStoryPoints: number;
  completedIssueCount: number;
  completedStoryPoints: number;
  completionPercentage: number | null;
  carriedOverIssueCount: number;
  carriedOverStoryPoints: number;
  addedIssueCount: number;
  removedIssueCount: number;
  movedOutIssueCount: number;
  committedIssues: SprintReportIssueSnapshot[];
  completedIssues: SprintReportIssueSnapshot[];
  scopeChanges: SprintReportHistoryEvent[];
  carriedOverIssues: SprintReportHistoryEvent[];
  dailyProgress: SprintReportDailyProgress[];
};
export type SwimlaneMode = 'NONE' | 'ASSIGNEE' | 'PRIORITY' | 'EPIC';

export type KanbanSettings = {
  wipOpen: number | null;
  wipInProgress: number | null;
  wipInReview: number | null;
  wipDone: number | null;
  swimlaneMode: SwimlaneMode;
};
export type KanbanBoardFilters = {
  query: string;
  statusKeys: string[];
  priorities: string[];
  issueTypes: string[];
  assigneeId: number | null;
  sprintId: number | null;
};
export type KanbanBoardColumn = {
  statusId: number;
  statusKey: string;
  title: string;
  position: number;
};
export type KanbanBoard = {
  id: number;
  projectId: number;
  name: string;
  description: string | null;
  visibility: 'PRIVATE' | 'SHARED';
  createdBy: number | null;
  filters: KanbanBoardFilters;
  columns: KanbanBoardColumn[];
  wipLimits: Record<string, number>;
  wipPolicy: 'WARNING' | 'BLOCK';
  canManage: boolean;
  createdAt: string;
  updatedAt: string;
};
export type KanbanBoardList = {
  boards: KanbanBoard[];
  selectedBoardId: number;
};
export type KanbanBoardRequest = {
  name: string;
  description: string | null;
  visibility: 'PRIVATE' | 'SHARED';
  filters: KanbanBoardFilters;
  columns: Array<{
    statusId: number;
    title: string;
    position: number;
  }>;
  wipLimits: Record<string, number>;
  wipPolicy: 'WARNING' | 'BLOCK';
};
export type SprintRequest = {
  name: string;
  goal?: string | null;
  startDate?: string | null;
  endDate?: string | null;
};

const TOKEN_KEY = 'vyuh_access_token';
const USER_KEY = 'vyuh_user';
const WORKSPACE_KEY = 'vyuh_workspace';
const PLATFORM_ADMIN_API_BASE_KEY = 'vyuh_platform_admin_api_base';
const PLATFORM_ADMIN_TOKEN_KEY = 'vyuh_platform_admin_token';
const PLATFORM_ADMIN_EMAIL_KEY = 'vyuh_platform_admin_email';
const PLATFORM_ADMIN_ROLE_KEY = 'vyuh_platform_admin_role';

function getJwtExpiration(token: string): number | null {
  try {
    const payload = token.split('.')[1];
    if (!payload) return null;

    const base64 = payload.replace(/-/g, '+').replace(/_/g, '/');
    const decoded = JSON.parse(atob(base64)) as { exp?: number };

    return typeof decoded.exp === 'number' ? decoded.exp : null;
  } catch {
    return null;
  }
}

export function getToken(): string | null {
  const token = localStorage.getItem(TOKEN_KEY);
  if (!token) return null;

  const expiration = getJwtExpiration(token);

  if (!expiration || expiration * 1000 <= Date.now()) {
    clearSession();
    return null;
  }

  return token;
}

export function getStoredUser(): AuthUser | null {
  const value = localStorage.getItem(USER_KEY);
  if (!value) return null;

  try {
    return JSON.parse(value) as AuthUser;
  } catch {
    localStorage.removeItem(USER_KEY);
    return null;
  }
}

export function getStoredWorkspace(): Pick<
  WorkspaceContext,
  'workspaceId' | 'workspaceName' | 'role'
> | null {
  const value = localStorage.getItem(WORKSPACE_KEY);
  if (!value) return null;

  try {
    return JSON.parse(value) as Pick<
      WorkspaceContext,
      'workspaceId' | 'workspaceName' | 'role'
    >;
  } catch {
    localStorage.removeItem(WORKSPACE_KEY);
    return null;
  }
}

export function saveLogin(response: LoginResponse): void {
  localStorage.setItem(TOKEN_KEY, response.accessToken);
  localStorage.setItem(
    USER_KEY,
    JSON.stringify({
      userId: response.userId,
      fullName: response.fullName,
      email: response.email,
    })
  );
}

export function savePlatformAdminLogin(
  response: PlatformAdminLoginResponse
): void {
  sessionStorage.setItem(PLATFORM_ADMIN_API_BASE_KEY, API_BASE_URL);
  sessionStorage.setItem(PLATFORM_ADMIN_TOKEN_KEY, response.token);
  sessionStorage.setItem(PLATFORM_ADMIN_EMAIL_KEY, response.email);
  sessionStorage.setItem(PLATFORM_ADMIN_ROLE_KEY, response.role);
}

export function clearPlatformAdminLogin(): void {
  sessionStorage.removeItem(PLATFORM_ADMIN_API_BASE_KEY);
  sessionStorage.removeItem(PLATFORM_ADMIN_TOKEN_KEY);
  sessionStorage.removeItem(PLATFORM_ADMIN_EMAIL_KEY);
  sessionStorage.removeItem(PLATFORM_ADMIN_ROLE_KEY);
}

export function saveWorkspace(
  workspace: Pick<
    WorkspaceContext,
    'workspaceId' | 'workspaceName' | 'role'
  >
): void {
  localStorage.setItem(WORKSPACE_KEY, JSON.stringify(workspace));
}

export function clearSession(): void {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
  localStorage.removeItem(WORKSPACE_KEY);
}

type ApiRequestOptions = RequestInit & { anonymous?: boolean };

export class ApiRequestError extends Error {
  constructor(message: string, readonly status: number) {
    super(message);
    this.name = 'ApiRequestError';
  }
}

async function parseJsonResponse<T>(response: Response): Promise<T> {
  const responseText = await response.text();

  if (!response.ok) {
    let message = `Request failed (${response.status})`;

    if (responseText.trim()) {
      try {
        const data = JSON.parse(responseText) as {
          message?: string;
          detail?: string;
        };
        message = data.message || data.detail || message;
      } catch {
        message = responseText;
      }
    }

    throw new ApiRequestError(message, response.status);
  }

  if (!responseText.trim()) return undefined as T;

  try {
    return JSON.parse(responseText) as T;
  } catch {
    throw new Error('Server returned an invalid JSON response.');
  }
}

async function request<T>(
  path: string,
  options: ApiRequestOptions = {}
): Promise<T> {
  const { anonymous = false, ...requestOptions } = options;
  const token = anonymous ? null : getToken();
  const isFormData = typeof FormData !== 'undefined' && options.body instanceof FormData;

  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...requestOptions,
    headers: {
      ...(!isFormData && options.body ? { 'Content-Type': 'application/json' } : {}),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...options.headers,
    },
  });

  if (response.status === 401 && token) {
    const expiration = getJwtExpiration(token);
    if (!expiration || expiration * 1000 <= Date.now()) clearSession();
  }

  return parseJsonResponse<T>(response);
}

export async function platformAdminRequest<T>(
  path: string,
  options: RequestInit = {}
): Promise<T> {
  const token = sessionStorage.getItem(PLATFORM_ADMIN_TOKEN_KEY);
  if (!token) {
    clearPlatformAdminLogin();
    window.location.replace('/');
    throw new ApiRequestError('Sign in to continue.', 401);
  }

  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...options,
    headers: {
      Accept: 'application/json',
      ...(options.body ? { 'Content-Type': 'application/json' } : {}),
      ...options.headers,
      Authorization: `Bearer ${token}`,
    },
  });

  if (response.status === 401) {
    clearPlatformAdminLogin();
    window.location.replace('/');
  }

  return parseJsonResponse<T>(response);
}

async function signIn(email: string, password: string): Promise<SignInResult> {
  try {
    const response = await request<PlatformAdminLoginResponse>(
      '/platform-admin/auth/login',
      {
        method: 'POST',
        body: JSON.stringify({ email, password }),
        anonymous: true,
      }
    );
    return { kind: 'platform-admin', response };
  } catch (error) {
    if (!(error instanceof ApiRequestError) || error.status !== 401) {
      throw error;
    }
  }

  try {
    const response = await request<LoginResponse>('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password }),
    });
    return { kind: 'user', response };
  } catch (error) {
    if (error instanceof ApiRequestError && error.status === 401) {
      throw new ApiRequestError('Invalid email or password.', 401);
    }
    throw error;
  }
}

async function requestBlob(path: string): Promise<Blob> {
  const token = getToken();
  const response = await fetch(`${API_BASE_URL}${path}`, {
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  });
  if (!response.ok) {
    const body = await response.text();
    let message = `Request failed (${response.status})`;
    if (body.trim()) {
      try {
        const data = JSON.parse(body) as { message?: string; detail?: string };
        message = data.message || data.detail || message;
      } catch {
        message = body;
      }
    }
    if (response.status === 401 && token) {
      const expiration = getJwtExpiration(token);
      if (!expiration || expiration * 1000 <= Date.now()) clearSession();
    }
    throw new Error(message);
  }
  return response.blob();
}

export const api = {
  signIn,

  login(email: string, password: string) {
    return request<LoginResponse>('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password }),
    });
  },

  getWorkspace(workspaceId: number) {
    return request<WorkspaceDetails>(
      `/workspaces/${workspaceId}`
    );
  },

  listWorkspaces() {
    return request<WorkspaceDetails[]>('/workspaces');
  },

  listWorkspaceMembers(workspaceId: number) {
    return request<WorkspaceMember[]>(
      `/workspaces/${workspaceId}/members`
    );
  },

  addWorkspaceMember(workspaceId: number, email: string) {
    return request<WorkspaceMember>(
      `/workspaces/${workspaceId}/members`,
      {
        method: 'POST',
        body: JSON.stringify({ email }),
      }
    );
  },

  createWorkspaceMemberAccount(
    workspaceId: number,
    data: { fullName: string; email: string; password: string }
  ) {
    return request<WorkspaceMember>(
      `/workspaces/${workspaceId}/members/accounts`,
      {
        method: 'POST',
        body: JSON.stringify(data),
      }
    );
  },

  updateWorkspaceMemberRole(
    workspaceId: number,
    userId: number,
    role: WorkspaceRole
  ) {
    return request<WorkspaceMember>(
      `/workspaces/${workspaceId}/members/${userId}/role`,
      {
        method: 'PATCH',
        body: JSON.stringify({ role }),
      }
    );
  },

  removeWorkspaceMember(workspaceId: number, userId: number) {
    return request<void>(
      `/workspaces/${workspaceId}/members/${userId}`,
      { method: 'DELETE' }
    );
  },

  createWorkspaceInvitation(
    workspaceId: number,
    email: string,
    role: WorkspaceRole
  ) {
    return request<WorkspaceInvitation>(
      `/workspaces/${workspaceId}/invitations`,
      {
        method: 'POST',
        body: JSON.stringify({ email, role }),
      }
    );
  },

  listMyInvitations() {
    return request<WorkspaceInvitation[]>('/workspaces/invitations');
  },

  acceptWorkspaceInvitation(invitationId: number) {
    return request<WorkspaceInvitation>(
      `/workspaces/invitations/${invitationId}/accept`,
      { method: 'POST' }
    );
  },

  declineWorkspaceInvitation(invitationId: number) {
    return request<WorkspaceInvitation>(
      `/workspaces/invitations/${invitationId}/decline`,
      { method: 'POST' }
    );
  },

  getWorkspaceAdminPermissions(workspaceId: number) {
    return request<WorkspaceAdminPermissions>(
      `/workspaces/${workspaceId}/admin-permissions`
    );
  },

  updateWorkspaceAdminPermissions(
    workspaceId: number,
    permissions: Omit<WorkspaceAdminPermissions, 'workspaceId'>
  ) {
    return request<WorkspaceAdminPermissions>(
      `/workspaces/${workspaceId}/admin-permissions`,
      {
        method: 'PUT',
        body: JSON.stringify(permissions),
      }
    );
  },
  listProjects(workspaceId: number) {
    return request<Project[]>(`/workspaces/${workspaceId}/projects`);
  },

  createProject(
    workspaceId: number,
    data: {
      name: string;
      projectKey: string;
      description?: string;
    }
  ) {
    return request<Project>(`/workspaces/${workspaceId}/projects`, {
      method: 'POST',
      body: JSON.stringify(data),
    });
  },

  listIssues(workspaceId: number, projectId: number) {
    return request<Issue[]>(
      `/workspaces/${workspaceId}/projects/${projectId}/issues`
    );
  },

  searchIssues(
    workspaceId: number,
    projectId: number,
    filters: {
      query?: string;
      status?: string;
      priority?: string;
      issueType?: string;
    } = {}
  ) {
    const params = new URLSearchParams();

    if (filters.query) params.set('query', filters.query);
    if (filters.status) params.set('status', filters.status);
    if (filters.priority) params.set('priority', filters.priority);
    if (filters.issueType) params.set('issueType', filters.issueType);

    return request<Issue[]>(
      `/workspaces/${workspaceId}/projects/${projectId}/issues/search${params.size ? `?${params.toString()}` : ''}`
    );
  },

  exportIssuesCsv(
    workspaceId: number,
    projectId: number,
    filters: {
      query?: string;
      status?: string;
      priority?: string;
      issueType?: string;
    } = {}
  ) {
    const params = new URLSearchParams();

    if (filters.query) params.set('query', filters.query);
    if (filters.status) params.set('status', filters.status);
    if (filters.priority) params.set('priority', filters.priority);
    if (filters.issueType) params.set('issueType', filters.issueType);

    const token = getToken();
    const queryString = params.size ? `?${params.toString()}` : '';

    return fetch(`${API_BASE_URL}/workspaces/${workspaceId}/projects/${projectId}/issues/export${queryString}`, {
      headers: {
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
    }).then(async (response) => {
      if (!response.ok) {
        const text = await response.text();
        throw new Error(text || 'Could not export issues.');
      }
      return response.text();
    });
  },

  createIssue(
    workspaceId: number,
    projectId: number,
    data: {
      summary: string;
      description?: string;
      issueType: Issue['issueType'];
      priority: Issue['priority'];
      assigneeId?: number;
      epicId?: number | null;
      parentIssueId?: number | null;
      storyPoints?: number | null;
      acceptanceCriteria?: string | null;
      backlogRank?: string | null;
    }
  ) {
    return request<Issue>(
      `/workspaces/${workspaceId}/projects/${projectId}/issues`,
      {
        method: 'POST',
        body: JSON.stringify(data),
      }
    );
  },

  updateIssue(
    workspaceId: number,
    projectId: number,
    issueId: number,
    data: {
      summary: string;
      description?: string | null;
      issueType: Issue['issueType'];
      priority: Issue['priority'];
      assigneeId: number | null;
      epicId: number | null;
      parentIssueId: number | null;
      storyPoints: number | null;
      acceptanceCriteria: string | null;
      backlogRank: string | null;
    sprintId: number | null;
    }
  ) {
    return request<Issue>(
      `/workspaces/${workspaceId}/projects/${projectId}/issues/${issueId}`,
      {
        method: 'PUT',
        body: JSON.stringify(data),
      }
    );
  },

  changeIssueStatus(
    workspaceId: number,
    projectId: number,
    issueId: number,
    status: IssueStatus
  ) {
    return request<Issue>(
      `/workspaces/${workspaceId}/projects/${projectId}/issues/${issueId}/status`,
      {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      }
    );
  },

  listComments(
    workspaceId: number,
    projectId: number,
    issueId: number
  ) {
    return request<IssueComment[]>(
      `/workspaces/${workspaceId}/projects/${projectId}/issues/${issueId}/comments`
    );
  },

  createComment(
    workspaceId: number,
    projectId: number,
    issueId: number,
    content: string,
    mentionedUserIds: number[] = []
  ) {
    return request<IssueComment>(
      `/workspaces/${workspaceId}/projects/${projectId}/issues/${issueId}/comments`,
      {
        method: 'POST',
        body: JSON.stringify({ content, mentionedUserIds }),
      }
    );
  },

  updateComment(
    workspaceId: number,
    projectId: number,
    issueId: number,
    commentId: number,
    content: string
  ) {
    return request<IssueComment>(
      `/workspaces/${workspaceId}/projects/${projectId}/issues/${issueId}/comments/${commentId}`,
      {
        method: 'PUT',
        body: JSON.stringify({ content }),
      }
    );
  },

  deleteComment(
    workspaceId: number,
    projectId: number,
    issueId: number,
    commentId: number
  ) {
    return request<void>(
      `/workspaces/${workspaceId}/projects/${projectId}/issues/${issueId}/comments/${commentId}`,
      { method: 'DELETE' }
    );
  },

  listIssueActivity(
    workspaceId: number,
    projectId: number,
    issueId: number
  ) {
    return request<IssueActivity[]>(
      `/workspaces/${workspaceId}/projects/${projectId}/issues/${issueId}/activity`
    );
  },

  listIssueAttachments(
    workspaceId: number,
    projectId: number,
    issueId: number
  ) {
    return request<IssueAttachment[]>(
      `/workspaces/${workspaceId}/projects/${projectId}/issues/${issueId}/attachments`
    );
  },

  listCommentAttachments(
    workspaceId: number,
    projectId: number,
    issueId: number,
    commentId: number
  ) {
    return request<IssueAttachment[]>(
      `/workspaces/${workspaceId}/projects/${projectId}/issues/${issueId}/comments/${commentId}/attachments`
    );
  },

  uploadCommentAttachment(
    workspaceId: number,
    projectId: number,
    issueId: number,
    commentId: number,
    file: File
  ) {
    const formData = new FormData();
    formData.append('file', file);
    return request<IssueAttachment>(
      `/workspaces/${workspaceId}/projects/${projectId}/issues/${issueId}/comments/${commentId}/attachments`,
      { method: 'POST', body: formData }
    );
  },

  listIssueWorklogs(
    workspaceId: number,
    projectId: number,
    issueId: number
  ) {
    return request<IssueWorklog[]>(
      `/workspaces/${workspaceId}/projects/${projectId}/issues/${issueId}/worklogs`
    );
  },

  createIssueWorklog(
    workspaceId: number,
    projectId: number,
    issueId: number,
    data: {
      minutesSpent: number;
      comment?: string | null;
    }
  ) {
    return request<IssueWorklog>(
      `/workspaces/${workspaceId}/projects/${projectId}/issues/${issueId}/worklogs`,
      {
        method: 'POST',
        body: JSON.stringify(data),
      }
    );
  },

  updateIssueWorklog(
    workspaceId: number,
    projectId: number,
    issueId: number,
    worklogId: number,
    data: {
      minutesSpent: number;
      comment?: string | null;
    }
  ) {
    return request<IssueWorklog>(
      `/workspaces/${workspaceId}/projects/${projectId}/issues/${issueId}/worklogs/${worklogId}`,
      {
        method: 'PUT',
        body: JSON.stringify(data),
      }
    );
  },

  deleteIssueWorklog(
    workspaceId: number,
    projectId: number,
    issueId: number,
    worklogId: number
  ) {
    return request<void>(
      `/workspaces/${workspaceId}/projects/${projectId}/issues/${issueId}/worklogs/${worklogId}`,
      { method: 'DELETE' }
    );
  },

  uploadIssueAttachment(
    workspaceId: number,
    projectId: number,
    issueId: number,
    file: File
  ) {
    const formData = new FormData();
    formData.append('file', file);

    return request<IssueAttachment>(
      `/workspaces/${workspaceId}/projects/${projectId}/issues/${issueId}/attachments`,
      {
        method: 'POST',
        body: formData,
      }
    );
  },

  deleteIssueAttachment(
    workspaceId: number,
    projectId: number,
    issueId: number,
    attachmentId: number
  ) {
    return request<void>(
      `/workspaces/${workspaceId}/projects/${projectId}/issues/${issueId}/attachments/${attachmentId}`,
      { method: 'DELETE' }
    );
  },

  downloadIssueAttachment(
    workspaceId: number,
    projectId: number,
    issueId: number,
    attachmentId: number
  ) {
    return requestBlob(
      `/workspaces/${workspaceId}/projects/${projectId}/issues/${issueId}/attachments/${attachmentId}/download`
    );
  },

  downloadCommentAttachment(
    workspaceId: number,
    projectId: number,
    issueId: number,
    commentId: number,
    attachmentId: number
  ) {
    return requestBlob(
      `/workspaces/${workspaceId}/projects/${projectId}/issues/${issueId}/comments/${commentId}/attachments/${attachmentId}/download`
    );
  },

  deleteCommentAttachment(
    workspaceId: number,
    projectId: number,
    issueId: number,
    commentId: number,
    attachmentId: number
  ) {
    return request<void>(
      `/workspaces/${workspaceId}/projects/${projectId}/issues/${issueId}/comments/${commentId}/attachments/${attachmentId}`,
      { method: 'DELETE' }
    );
  },

  listIssueWatchers(
    workspaceId: number,
    projectId: number,
    issueId: number
  ) {
    return request<IssueWatcher[]>(
      `/workspaces/${workspaceId}/projects/${projectId}/issues/${issueId}/watchers`
    );
  },

  toggleIssueWatch(
    workspaceId: number,
    projectId: number,
    issueId: number
  ) {
    return request<IssueWatcher>(
      `/workspaces/${workspaceId}/projects/${projectId}/issues/${issueId}/watchers/toggle`,
      { method: 'POST' }
    );
  },

  listNotifications(workspaceId: number) {
    return request<Notification[]>(`/workspaces/${workspaceId}/notifications`);
  },

  getNotificationPreferences(workspaceId: number) {
    return request<NotificationPreferences>(
      `/workspaces/${workspaceId}/notification-preferences`
    );
  },

  updateNotificationPreferences(
    workspaceId: number,
    preferences: Pick<
      NotificationPreferences,
      'mentionsEnabled' | 'commentsEnabled' | 'assignmentsEnabled' |
      'issueUpdatesEnabled' | 'workflowApprovalsEnabled' | 'emailEnabled'
    >
  ) {
    return request<NotificationPreferences>(
      `/workspaces/${workspaceId}/notification-preferences`,
      { method: 'PUT', body: JSON.stringify(preferences) }
    );
  },

  getWorkloadOverview(
    workspaceId: number,
    filters: {
      projectId?: number | null;
      sprintId?: number | null;
      memberId?: number | null;
      fromDate?: string | null;
      toDate?: string | null;
    } = {}
  ) {
    const params = new URLSearchParams();

    if (filters.projectId != null) params.set('projectId', String(filters.projectId));
    if (filters.sprintId != null) params.set('sprintId', String(filters.sprintId));
    if (filters.memberId != null) params.set('memberId', String(filters.memberId));
    if (filters.fromDate) params.set('fromDate', filters.fromDate);
    if (filters.toDate) params.set('toDate', filters.toDate);

    return request<WorkloadOverview>(
      `/workspaces/${workspaceId}/workload${params.size ? `?${params.toString()}` : ''}`
    );
  },

  markNotificationRead(workspaceId: number, notificationId: number) {
    return request<void>(`/workspaces/${workspaceId}/notifications/${notificationId}/read`, {
      method: 'POST',
    });
  },

  markNotificationUnread(workspaceId: number, notificationId: number) {
    return request<void>(
      `/workspaces/${workspaceId}/notifications/${notificationId}/unread`,
      { method: 'POST' }
    );
  },

  markAllNotificationsRead(workspaceId: number) {
    return request<void>(
      `/workspaces/${workspaceId}/notifications/read-all`,
      { method: 'POST' }
    );
  },

  listReleaseVersions(workspaceId: number, projectId: number) {
    return request<ReleaseVersion[]>(
      `/workspaces/${workspaceId}/projects/${projectId}/planning/versions`
    );
  },

  createReleaseVersion(
    workspaceId: number,
    projectId: number,
    data: {
      name: string;
      version: string;
      description?: string | null;
      releaseDate?: string | null;
      status?: ReleaseVersion['status'];
    }
  ) {
    return request<ReleaseVersion>(
      `/workspaces/${workspaceId}/projects/${projectId}/planning/versions`,
      { method: 'POST', body: JSON.stringify(data) }
    );
  },

  updateReleaseVersion(
    workspaceId: number,
    projectId: number,
    versionId: number,
    data: {
      name: string;
      version: string;
      description?: string | null;
      releaseDate?: string | null;
      status?: ReleaseVersion['status'];
    }
  ) {
    return request<ReleaseVersion>(
      `/workspaces/${workspaceId}/projects/${projectId}/planning/versions/${versionId}`,
      { method: 'PUT', body: JSON.stringify(data) }
    );
  },

  deleteReleaseVersion(workspaceId: number, projectId: number, versionId: number) {
    return request<void>(
      `/workspaces/${workspaceId}/projects/${projectId}/planning/versions/${versionId}`,
      { method: 'DELETE' }
    );
  },

  getEpicRoadmap(workspaceId: number, projectId: number) {
    return request<EpicRoadmapItem[]>(
      `/workspaces/${workspaceId}/projects/${projectId}/planning/roadmap`
    );
  },

  getPlanningIssues(
    workspaceId: number,
    projectId: number,
    filters: {
      epicId?: number | null;
      sprintId?: number | null;
      releaseId?: number | null;
      status?: string;
    } = {}
  ) {
    const params = new URLSearchParams();
    if (filters.epicId != null) params.set('epicId', String(filters.epicId));
    if (filters.sprintId != null) params.set('sprintId', String(filters.sprintId));
    if (filters.releaseId != null) params.set('releaseId', String(filters.releaseId));
    if (filters.status) params.set('status', filters.status);
    return request<Issue[]>(
      `/workspaces/${workspaceId}/projects/${projectId}/planning/issues${params.size ? `?${params.toString()}` : ''}`
    );
  },

  reorderBacklog(workspaceId: number, projectId: number, issueIds: number[]) {
    return request<Issue[]>(
      `/workspaces/${workspaceId}/projects/${projectId}/planning/backlog/order`,
      { method: 'PUT', body: JSON.stringify({ issueIds }) }
    );
  },

  updateIssuePlanning(
    workspaceId: number,
    projectId: number,
    issueId: number,
    data: {
      fixVersionId: number | null;
      affectedVersionId: number | null;
      startDate: string | null;
      dueDate: string | null;
    }
  ) {
    return request<Issue>(
      `/workspaces/${workspaceId}/projects/${projectId}/planning/issues/${issueId}`,
      { method: 'PUT', body: JSON.stringify(data) }
    );
  },

  listIssueDependencies(workspaceId: number, projectId: number, issueId: number) {
    return request<IssueDependency[]>(
      `/workspaces/${workspaceId}/projects/${projectId}/planning/issues/${issueId}/dependencies`
    );
  },

  createIssueDependency(
    workspaceId: number,
    projectId: number,
    issueId: number,
    linkedIssueId: number,
    linkType: IssueDependency['linkType']
  ) {
    return request<IssueDependency>(
      `/workspaces/${workspaceId}/projects/${projectId}/planning/issues/${issueId}/dependencies`,
      { method: 'POST', body: JSON.stringify({ linkedIssueId, linkType }) }
    );
  },

  deleteIssueDependency(workspaceId: number, projectId: number, dependencyId: number) {
    return request<void>(
      `/workspaces/${workspaceId}/projects/${projectId}/planning/dependencies/${dependencyId}`,
      { method: 'DELETE' }
    );
  },

  getSprintCapacity(workspaceId: number, projectId: number, sprintId: number) {
    return request<SprintCapacity>(
      `/workspaces/${workspaceId}/projects/${projectId}/planning/sprints/${sprintId}/capacity`
    );
  },

  updateSprintCapacity(
    workspaceId: number,
    projectId: number,
    sprintId: number,
    members: Array<{ userId: number; capacityPoints: number }>
  ) {
    return request<SprintCapacity>(
      `/workspaces/${workspaceId}/projects/${projectId}/planning/sprints/${sprintId}/capacity`,
      { method: 'PUT', body: JSON.stringify({ members }) }
    );
  },

  listSprints(workspaceId: number, projectId: number) {
    return request<Sprint[]>(
      `/workspaces/${workspaceId}/projects/${projectId}/sprints`
    );
  },

  createSprint(
    workspaceId: number,
    projectId: number,
    data: SprintRequest
  ) {
    return request<Sprint>(
      `/workspaces/${workspaceId}/projects/${projectId}/sprints`,
      {
        method: 'POST',
        body: JSON.stringify(data),
      }
    );
  },

  updateSprint(
    workspaceId: number,
    projectId: number,
    sprintId: number,
    data: SprintRequest
  ) {
    return request<Sprint>(
      `/workspaces/${workspaceId}/projects/${projectId}/sprints/${sprintId}`,
      {
        method: 'PUT',
        body: JSON.stringify(data),
      }
    );
  },

  deleteSprint(
    workspaceId: number,
    projectId: number,
    sprintId: number
  ) {
    return request<void>(
      `/workspaces/${workspaceId}/projects/${projectId}/sprints/${sprintId}`,
      { method: 'DELETE' }
    );
  },

  startSprint(
    workspaceId: number,
    projectId: number,
    sprintId: number
  ) {
    return request<Sprint>(
      `/workspaces/${workspaceId}/projects/${projectId}/sprints/${sprintId}/start`,
      { method: 'POST' }
    );
  },

  completeSprint(
    workspaceId: number,
    projectId: number,
    sprintId: number
  ) {
    return request<Sprint>(
      `/workspaces/${workspaceId}/projects/${projectId}/sprints/${sprintId}/complete`,
      { method: 'POST' }
    );
  },

  getSprintReport(
    workspaceId: number,
    projectId: number,
    sprintId: number
  ) {
    return request<SprintReport>(
      `/workspaces/${workspaceId}/projects/${projectId}/sprints/${sprintId}/report`
    );
  },
  getWorkflowConfiguration(workspaceId: number, projectId: number) {
    return request<WorkflowConfiguration>(
      `/workspaces/${workspaceId}/projects/${projectId}/workflow`
    );
  },

  createWorkflowStatus(
    workspaceId: number,
    projectId: number,
    data: CreateWorkflowStatusRequest
  ) {
    return request<WorkflowStatus>(
      `/workspaces/${workspaceId}/projects/${projectId}/workflow/statuses`,
      {
        method: 'POST',
        body: JSON.stringify(data),
      }
    );
  },

  updateWorkflowStatus(
    workspaceId: number,
    projectId: number,
    statusId: number,
    data: UpdateWorkflowStatusRequest
  ) {
    return request<WorkflowStatus>(
      `/workspaces/${workspaceId}/projects/${projectId}/workflow/statuses/${statusId}`,
      {
        method: 'PUT',
        body: JSON.stringify(data),
      }
    );
  },

  setWorkflowStatusActive(
    workspaceId: number,
    projectId: number,
    statusId: number,
    active: boolean
  ) {
    return request<WorkflowStatus>(
      `/workspaces/${workspaceId}/projects/${projectId}/workflow/statuses/${statusId}/active`,
      {
        method: 'PATCH',
        body: JSON.stringify({ active }),
      }
    );
  },

  setInitialWorkflowStatus(
    workspaceId: number,
    projectId: number,
    statusId: number
  ) {
    return request<WorkflowStatus>(
      `/workspaces/${workspaceId}/projects/${projectId}/workflow/statuses/${statusId}/initial`,
      { method: 'PUT' }
    );
  },

  saveWorkflowTransition(
    workspaceId: number,
    projectId: number,
    data: WorkflowTransitionRequest
  ) {
    return request<WorkflowTransition>(
      `/workspaces/${workspaceId}/projects/${projectId}/workflow/transitions`,
      {
        method: 'PUT',
        body: JSON.stringify(data),
      }
    );
  },
  saveWorkflowTransitionRules(
    workspaceId: number,
    projectId: number,
    transitionId: number,
    data: WorkflowTransitionRulesRequest
  ) {
    return request<WorkflowTransitionRules>(
      `/workspaces/${workspaceId}/projects/${projectId}/workflow/transitions/${transitionId}/rules`,
      {
        method: 'PUT',
        body: JSON.stringify(data),
      }
    );
  },

  listWorkflowApprovals(
    workspaceId: number,
    projectId: number,
    issueId: number
  ) {
    return request<WorkflowApprovalRun[]>(
      `/workspaces/${workspaceId}/projects/${projectId}/issues/${issueId}/workflow/approvals`
    );
  },

  requestWorkflowApproval(
    workspaceId: number,
    projectId: number,
    issueId: number,
    transitionId: number
  ) {
    return request<WorkflowApprovalRun>(
      `/workspaces/${workspaceId}/projects/${projectId}/issues/${issueId}/workflow/transitions/${transitionId}/request-approval`,
      { method: 'POST' }
    );
  },

  approveWorkflowStage(
    workspaceId: number,
    projectId: number,
    issueId: number,
    runId: number,
    comment: string
  ) {
    return request<WorkflowApprovalRun>(
      `/workspaces/${workspaceId}/projects/${projectId}/issues/${issueId}/workflow/approvals/${runId}/approve`,
      {
        method: 'POST',
        body: JSON.stringify({ comment }),
      }
    );
  },

  rejectWorkflowStage(
    workspaceId: number,
    projectId: number,
    issueId: number,
    runId: number,
    comment: string
  ) {
    return request<WorkflowApprovalRun>(
      `/workspaces/${workspaceId}/projects/${projectId}/issues/${issueId}/workflow/approvals/${runId}/reject`,
      {
        method: 'POST',
        body: JSON.stringify({ comment }),
      }
    );
  },

  getKanbanSettings(workspaceId: number, projectId: number) {
    return request<KanbanSettings>(
      `/workspaces/${workspaceId}/projects/${projectId}/kanban-settings`
    );
  },

  updateKanbanSettings(
    workspaceId: number,
    projectId: number,
    settings: Pick<KanbanSettings, 'wipOpen' | 'wipInProgress' | 'wipInReview' | 'wipDone'>
  ) {
    return request<KanbanSettings>(
      `/workspaces/${workspaceId}/projects/${projectId}/kanban-settings`,
      {
        method: 'PUT',
        body: JSON.stringify(settings),
      }
    );
  },

  updateKanbanPreference(
    workspaceId: number,
    projectId: number,
    swimlaneMode: SwimlaneMode
  ) {
    return request<KanbanSettings>(
      `/workspaces/${workspaceId}/projects/${projectId}/kanban-settings/preference`,
      {
        method: 'PUT',
        body: JSON.stringify({ swimlaneMode }),
      }
    );
  },
  listKanbanBoards(workspaceId: number, projectId: number) {
    return request<KanbanBoardList>(
      `/workspaces/${workspaceId}/projects/${projectId}/kanban/boards`
    );
  },

  createKanbanBoard(
    workspaceId: number,
    projectId: number,
    board: KanbanBoardRequest
  ) {
    return request<KanbanBoard>(
      `/workspaces/${workspaceId}/projects/${projectId}/kanban/boards`,
      { method: 'POST', body: JSON.stringify(board) }
    );
  },

  updateKanbanBoard(
    workspaceId: number,
    projectId: number,
    boardId: number,
    board: KanbanBoardRequest
  ) {
    return request<KanbanBoard>(
      `/workspaces/${workspaceId}/projects/${projectId}/kanban/boards/${boardId}`,
      { method: 'PUT', body: JSON.stringify(board) }
    );
  },

  duplicateKanbanBoard(
    workspaceId: number,
    projectId: number,
    boardId: number,
    name: string
  ) {
    return request<KanbanBoard>(
      `/workspaces/${workspaceId}/projects/${projectId}/kanban/boards/${boardId}/duplicate`,
      { method: 'POST', body: JSON.stringify({ name }) }
    );
  },

  deleteKanbanBoard(
    workspaceId: number,
    projectId: number,
    boardId: number
  ) {
    return request<void>(
      `/workspaces/${workspaceId}/projects/${projectId}/kanban/boards/${boardId}`,
      { method: 'DELETE' }
    );
  },

  selectKanbanBoard(
    workspaceId: number,
    projectId: number,
    boardId: number
  ) {
    return request<KanbanBoardList>(
      `/workspaces/${workspaceId}/projects/${projectId}/kanban/boards/${boardId}/select`,
      { method: 'POST' }
    );
  },

  moveKanbanIssue(
    workspaceId: number,
    projectId: number,
    boardId: number,
    issueId: number,
    statusId: number
  ) {
    return request<Issue>(
      `/workspaces/${workspaceId}/projects/${projectId}/kanban/boards/${boardId}/issues/${issueId}/move`,
      { method: 'POST', body: JSON.stringify({ statusId }) }
    );
  },

  getBacklog(workspaceId: number, projectId: number) {
    return request<Issue[]>(
      `/workspaces/${workspaceId}/projects/${projectId}/backlog`
    );
  },

  getSprintIssues(
    workspaceId: number,
    projectId: number,
    sprintId: number
  ) {
    return request<Issue[]>(
      `/workspaces/${workspaceId}/projects/${projectId}/sprints/${sprintId}/issues`
    );
  },

  addIssueToSprint(
    workspaceId: number,
    projectId: number,
    sprintId: number,
    issueId: number
  ) {
    return request<Issue>(
      `/workspaces/${workspaceId}/projects/${projectId}/sprints/${sprintId}/issues/${issueId}`,
      { method: 'POST' }
    );
  },

  removeIssueFromSprint(
    workspaceId: number,
    projectId: number,
    sprintId: number,
    issueId: number
  ) {
    return request<Issue>(
      `/workspaces/${workspaceId}/projects/${projectId}/sprints/${sprintId}/issues/${issueId}`,
      { method: 'DELETE' }
    );
  },
};


