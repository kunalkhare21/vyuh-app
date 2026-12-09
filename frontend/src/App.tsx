import { useEffect, useState, type ChangeEvent, type FormEvent } from 'react';
import {
  Activity, ArrowRight, Bell, CalendarDays, CheckCircle2, ChevronDown, FolderKanban, GitBranch, KanbanSquare,
  LayoutDashboard, ListTodo, LogOut, Plus, RefreshCw, Search, Settings,
  ShieldCheck, Users, X, Bug, Zap, MessageSquare, Clock, Pencil, Trash2, Paperclip, Download
} from 'lucide-react';
import {
  api, clearSession, getStoredUser, getStoredWorkspace, getToken,
  clearPlatformAdminLogin, saveLogin, savePlatformAdminLogin, saveWorkspace,
  type AuthUser, type Issue, type Project,
  type IssueComment, type IssueActivity,
  type WorkspaceContext, type WorkspaceDetails, type WorkspaceMember, type IssueStatus, type WorkspaceInvitation, type WorkspaceRole, type WorkspaceAdminPermissions, type Sprint, type SprintReport, type KanbanSettings, type WorkflowConfiguration, type WorkflowApprovalRun, type IssueAttachment, type IssueWatcher, type Notification, type IssueWorklog, type WorkloadOverview, type NotificationPreferences
} from './services/api';
import SprintTrendCharts from './components/SprintTrendCharts';
import KanbanBoard from './components/KanbanBoard';
import WorkflowSettings from './components/WorkflowSettings';
import PlanningPage from './components/PlanningPage';
import MarketingLanding from './components/MarketingLanding';

function App() {
  const [user, setUser] = useState<AuthUser | null>(() => getToken() ? getStoredUser() : null);
  const [workspace, setWorkspace] = useState<WorkspaceContext | null>(null);
  const [workspaceChoices, setWorkspaceChoices] = useState<WorkspaceDetails[]>([]);
  const [workspaceInput, setWorkspaceInput] = useState('');
  const [workspaceLoading, setWorkspaceLoading] = useState(false);

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [busy, setBusy] = useState(false);

  const [projects, setProjects] = useState<Project[]>([]);
  const [selectedProjectId, setSelectedProjectId] = useState<number | null>(null);
  const [issues, setIssues] = useState<Issue[]>([]);
  const [issueSearch, setIssueSearch] = useState('');
  const [searchQuery, setSearchQuery] = useState('');
  const [searchStatus, setSearchStatus] = useState('');
  const [searchPriority, setSearchPriority] = useState('');
  const [searchType, setSearchType] = useState('');
  const [searchResults, setSearchResults] = useState<Issue[]>([]);
  const [searchLoading, setSearchLoading] = useState(false);
  const [loadingData, setLoadingData] = useState(false);
  const [showProjectForm, setShowProjectForm] = useState(false);
  const [showIssueForm, setShowIssueForm] = useState(false);

  const [projectName, setProjectName] = useState('');
  const [projectKey, setProjectKey] = useState('');
  const [projectDescription, setProjectDescription] = useState('');

  const [summary, setSummary] = useState('');
  const [description, setDescription] = useState('');
  const [issueType, setIssueType] = useState<Issue['issueType']>('TASK');
  const [priority, setPriority] = useState<Issue['priority']>('MEDIUM');
  const [epicId, setEpicId] = useState<number | null>(null);
  const [parentIssueId, setParentIssueId] = useState<number | null>(null);
  const [storyPoints, setStoryPoints] = useState('');
  const [acceptanceCriteria, setAcceptanceCriteria] = useState('');
  const [backlogRank, setBacklogRank] = useState('');

  // Issue detail, comments and activity state
  const [selectedIssue, setSelectedIssue] = useState<Issue | null>(null);
  const [members, setMembers] = useState<WorkspaceMember[]>([]);
  const [comments, setComments] = useState<IssueComment[]>([]);
  const [activity, setActivity] = useState<IssueActivity[]>([]);
  const [commentDraft, setCommentDraft] = useState('');
  const [editingCommentId, setEditingCommentId] = useState<number | null>(null);
  const [editingCommentContent, setEditingCommentContent] = useState('');
  const [detailLoading, setDetailLoading] = useState(false);
  const [detailBusy, setDetailBusy] = useState(false);
  const [detailError, setDetailError] = useState('');
  const [issueAttachments, setIssueAttachments] = useState<IssueAttachment[]>([]);
  const [commentAttachmentFile, setCommentAttachmentFile] = useState<File | null>(null);
  const [mentionUserIds, setMentionUserIds] = useState<number[]>([]);
  const [issueWatchers, setIssueWatchers] = useState<IssueWatcher[]>([]);
  const [issueWatching, setIssueWatching] = useState(false);
  const [issueWorklogs, setIssueWorklogs] = useState<IssueWorklog[]>([]);
  const [worklogMinutes, setWorklogMinutes] = useState('60');
  const [worklogComment, setWorklogComment] = useState('');
  const [issueWorkflowConfiguration, setIssueWorkflowConfiguration] = useState<WorkflowConfiguration | null>(null);
  const [workflowApprovalRuns, setWorkflowApprovalRuns] = useState<WorkflowApprovalRun[]>([]);
  const [workflowApprovalComment, setWorkflowApprovalComment] = useState('');
  const [notifications, setNotifications] = useState<Notification[]>([]);
  const [notificationLoading, setNotificationLoading] = useState(false);
  const [notificationBusy, setNotificationBusy] = useState(false);
  const [notificationPreferences, setNotificationPreferences] = useState<NotificationPreferences | null>(null);
  const [notificationPreferenceBusy, setNotificationPreferenceBusy] = useState(false);
  const [pendingNotificationIssue, setPendingNotificationIssue] = useState<{ projectId: number; issueId: number } | null>(null);
  const [workloadOverview, setWorkloadOverview] = useState<WorkloadOverview | null>(null);
  const [workloadLoading, setWorkloadLoading] = useState(false);
  const [workloadProjectId, setWorkloadProjectId] = useState<number | null>(null);
  const [workloadSprintId, setWorkloadSprintId] = useState<number | null>(null);
  const [workloadMemberId, setWorkloadMemberId] = useState<number | null>(null);
  const [workloadFromDate, setWorkloadFromDate] = useState('');
  const [workloadToDate, setWorkloadToDate] = useState('');

  // Teams page state - kept separate from issue-detail members
  // Teams page state - kept separate from issue-detail members
  const [activeView, setActiveView] = useState<
    'overview' | 'projects' | 'issues' | 'kanban' | 'scrum' | 'planning' | 'teams' | 'workload' | 'workflow' | 'search' | 'notifications' | 'settings'
  >('overview');
  const [teamMembers, setTeamMembers] = useState<WorkspaceMember[]>([]);
  const [kanbanMembers, setKanbanMembers] = useState<WorkspaceMember[]>([]);
  const [kanbanSettings, setKanbanSettings] = useState<KanbanSettings | null>(null);
  const [kanbanCanManageSettings, setKanbanCanManageSettings] = useState(false);
  const [kanbanSettingsLoading, setKanbanSettingsLoading] = useState(false);
  const [kanbanSettingsError, setKanbanSettingsError] = useState('');
  const [workflowConfiguration, setWorkflowConfiguration] = useState<WorkflowConfiguration | null>(null);
  const [workflowLoading, setWorkflowLoading] = useState(false);
  const [workflowError, setWorkflowError] = useState('');
  const [workflowCanManage, setWorkflowCanManage] = useState(false);
  const [teamInvitations, setTeamInvitations] = useState<WorkspaceInvitation[]>([]);
  const [teamPermissions, setTeamPermissions] = useState<WorkspaceAdminPermissions | null>(null);
  const [teamLoading, setTeamLoading] = useState(false);
  const [teamBusy, setTeamBusy] = useState(false);
  const [teamError, setTeamError] = useState('');
  const [inviteEmail, setInviteEmail] = useState('');
  const [inviteRole, setInviteRole] = useState<WorkspaceRole>('MEMBER');
  const [newMemberFullName, setNewMemberFullName] = useState('');
  const [newMemberEmail, setNewMemberEmail] = useState('');
  const [newMemberPassword, setNewMemberPassword] = useState('');
  // Scrum backlog and sprint state
  const [scrumSprints, setScrumSprints] = useState<Sprint[]>([]);
  const [backlogIssues, setBacklogIssues] = useState<Issue[]>([]);
  const [sprintIssues, setSprintIssues] = useState<Issue[]>([]);
  const [selectedSprintId, setSelectedSprintId] = useState<number | null>(null);
  const [sprintReport, setSprintReport] = useState<SprintReport | null>(null);
  const [reportLoading, setReportLoading] = useState(false);
  const [reportError, setReportError] = useState('');
  const [scrumLoading, setScrumLoading] = useState(false);
  const [scrumBusy, setScrumBusy] = useState(false);
  const [scrumError, setScrumError] = useState('');
  const [showSprintForm, setShowSprintForm] = useState(false);
  const [editingSprintId, setEditingSprintId] = useState<number | null>(null);
  const [sprintName, setSprintName] = useState('');
  const [sprintGoal, setSprintGoal] = useState('');
  const [sprintStartDate, setSprintStartDate] = useState('');
  const [sprintEndDate, setSprintEndDate] = useState('');
  const workspaceId = workspace?.workspaceId;
  const canAddWorkspaceMembers =
    workspace?.role.toUpperCase() === 'OWNER' ||
    (workspace?.role.toUpperCase() === 'ADMIN' &&
      teamPermissions?.canAddMembers === true);

  useEffect(() => {
    if (!user || !getToken()) {
      setWorkspaceChoices([]);
      setWorkspaceLoading(false);
      return;
    }

    let cancelled = false;
    setWorkspaceChoices([]);
    setWorkspaceLoading(true);
    api.listWorkspaces()
      .then((items) => {
        if (cancelled) return;

        setWorkspaceChoices(items);
        const savedWorkspaceId = getStoredWorkspace()?.workspaceId;
        const selected = items.find((item) => item.id === savedWorkspaceId)
          ?? (items.length === 1 ? items[0] : null);

        if (selected) {
          const nextWorkspace = {
            workspaceId: selected.id,
            workspaceName: selected.name,
            role: selected.role
          };
          saveWorkspace(nextWorkspace);
          setWorkspace(nextWorkspace);
          setWorkspaceInput(String(selected.id));
        } else {
          setWorkspace(null);
          setWorkspaceInput(items.length ? String(items[0].id) : '');
        }
      })
      .catch((err: Error) => {
        if (!cancelled) setError(err.message);
      })
      .finally(() => {
        if (!cancelled) setWorkspaceLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, [user]);

  useEffect(() => {
    if (!user || !workspaceId) return;

    let cancelled = false;
    setLoadingData(true);
    setError('');

    api.listProjects(workspaceId)
      .then((items) => {
        if (cancelled) return;
        setProjects(items);
        setSelectedProjectId((current) =>
          current && items.some((item) => item.id === current)
            ? current
            : items[0]?.id ?? null
        );
      })
      .catch((err: Error) => {
        if (!cancelled) setError(err.message);
      })
      .finally(() => {
        if (!cancelled) setLoadingData(false);
      });

    return () => { cancelled = true; };
  }, [user, workspaceId]);

  useEffect(() => {
    if (!workspaceId || !selectedProjectId || !getToken()) {
      setIssues([]);
      return;
    }

    let cancelled = false;

    api.listIssues(workspaceId, selectedProjectId)
      .then((items) => {
        if (!cancelled) setIssues(items);
      })
      .catch((err: Error) => {
        if (!cancelled) setError(err.message);
      });

    return () => { cancelled = true; };
  }, [workspaceId, selectedProjectId]);

  useEffect(() => {
    if (workloadProjectId === null && selectedProjectId !== null) {
      setWorkloadProjectId(selectedProjectId);
    }
  }, [selectedProjectId, workloadProjectId]);

  useEffect(() => {
    if (!workspaceId || !selectedProjectId || activeView !== 'search') {
      return;
    }

    let cancelled = false;
    setSearchLoading(true);

    api.searchIssues(workspaceId, selectedProjectId, {
      query: searchQuery,
      status: searchStatus,
      priority: searchPriority,
      issueType: searchType,
    })
      .then((items) => {
        if (!cancelled) setSearchResults(items);
      })
      .catch((err: Error) => {
        if (!cancelled) setError(err.message);
      })
      .finally(() => {
        if (!cancelled) setSearchLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, [workspaceId, selectedProjectId, activeView, searchQuery, searchStatus, searchPriority, searchType]);

  useEffect(() => {
    if (!user || !workspaceId || !selectedProjectId || activeView !== 'scrum') {
      return;
    }

    let cancelled = false;

    async function loadScrumData() {
      setScrumLoading(true);
      setScrumError('');

      try {
        const [sprintItems, backlogItems] = await Promise.all([
          api.listSprints(workspaceId!, selectedProjectId!),
          api.getBacklog(workspaceId!, selectedProjectId!)
        ]);

        if (cancelled) return;

        setScrumSprints(sprintItems);
        setBacklogIssues(backlogItems);

        const currentSprintId = selectedSprintId &&
          sprintItems.some((sprint) => sprint.id === selectedSprintId)
          ? selectedSprintId
          : sprintItems.find((sprint) => sprint.status === 'ACTIVE')?.id
            ?? sprintItems.find((sprint) => sprint.status === 'FUTURE')?.id
            ?? null;

        setSelectedSprintId(currentSprintId);

        if (currentSprintId !== null) {
          const sprintItemsForBoard = await api.getSprintIssues(
            workspaceId!,
            selectedProjectId!,
            currentSprintId
          );

          if (!cancelled) setSprintIssues(sprintItemsForBoard);
        } else {
          setSprintIssues([]);
        }
      } catch (err) {
        if (!cancelled) {
          setScrumError(
            err instanceof Error ? err.message : 'Could not load Scrum data.'
          );
        }
      } finally {
        if (!cancelled) setScrumLoading(false);
      }
    }

    loadScrumData();

    return () => {
      cancelled = true;
    };
  }, [user, workspaceId, selectedProjectId, activeView, selectedSprintId]);

  useEffect(() => {
    if (
      !user ||
      !workspaceId ||
      !selectedProjectId ||
      activeView !== 'scrum' ||
      selectedSprintId === null
    ) {
      setSprintReport(null);
      setReportError('');
      return;
    }

    const currentWorkspaceId = workspaceId;
    const currentProjectId = selectedProjectId;
    const currentSprintId = selectedSprintId;
    let cancelled = false;

    async function loadSprintReport() {
      setReportLoading(true);
      setReportError('');
      setSprintReport(null);

      try {
        const report = await api.getSprintReport(
          currentWorkspaceId,
          currentProjectId,
          currentSprintId
        );

        if (!cancelled) {
          setSprintReport(report);
        }
      } catch (err) {
        if (!cancelled) {
          setSprintReport(null);
          setReportError(
            err instanceof Error
              ? err.message
              : 'Could not load the sprint report.'
          );
        }
      } finally {
        if (!cancelled) {
          setReportLoading(false);
        }
      }
    }

    loadSprintReport();

    return () => {
      cancelled = true;
    };
  }, [user, workspaceId, selectedProjectId, activeView, selectedSprintId]);

  useEffect(() => {
    if (!user || !workspaceId || activeView !== 'notifications') return;

    let cancelled = false;
    setNotificationLoading(true);

    Promise.all([
      api.listNotifications(workspaceId),
      api.getNotificationPreferences(workspaceId)
    ])
      .then(([items, preferences]) => {
        if (cancelled) return;
        setNotifications(items);
        setNotificationPreferences(preferences);
      })
      .catch((err: Error) => {
        if (!cancelled) setError(err.message);
      })
      .finally(() => {
        if (!cancelled) setNotificationLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, [user, workspaceId, activeView]);

  useEffect(() => {
    if (!pendingNotificationIssue || pendingNotificationIssue.projectId !== selectedProjectId) return;
    const issue = issues.find((item) => item.id === pendingNotificationIssue.issueId);
    if (!issue) return;

    setPendingNotificationIssue(null);
    void loadIssueDetails(issue);
  }, [pendingNotificationIssue, selectedProjectId, issues]);

  useEffect(() => {
    if (!user || !workspaceId || activeView !== 'workload') return;

    let cancelled = false;
    setWorkloadLoading(true);

    Promise.all([
      api.listWorkspaceMembers(workspaceId),
      api.getWorkloadOverview(workspaceId, {
        projectId: workloadProjectId,
        sprintId: workloadSprintId,
        memberId: workloadMemberId,
        fromDate: workloadFromDate || undefined,
        toDate: workloadToDate || undefined,
      }),
    ])
      .then(([memberItems, overview]) => {
        if (!cancelled) {
          setTeamMembers(memberItems);
          setWorkloadOverview(overview);
        }
      })
      .catch((err: Error) => {
        if (!cancelled) {
          setError(err.message);
          setWorkloadOverview(null);
        }
      })
      .finally(() => {
        if (!cancelled) {
          setWorkloadLoading(false);
        }
      });

    return () => {
      cancelled = true;
    };
  }, [user, workspaceId, activeView, workloadProjectId, workloadSprintId, workloadMemberId, workloadFromDate, workloadToDate]);

  useEffect(() => {
    if (!user || !workspaceId || activeView !== 'teams') return;

    const currentWorkspaceId = workspaceId;
    const currentProjectId = selectedProjectId;
    const currentSprintId = selectedSprintId;
    let cancelled = false;

    async function loadTeamsData() {
      setTeamLoading(true);
      setTeamError('');

      try {
        const [memberItems, invitationItems] = await Promise.all([
          api.listWorkspaceMembers(currentWorkspaceId),
          api.listMyInvitations()
        ]);

        if (cancelled) return;

        setTeamMembers(memberItems);
        setTeamInvitations(
          invitationItems.filter(
            (invitation) =>
              invitation.workspaceId === workspaceId &&
              invitation.status === 'PENDING'
          )
        );

        const currentRole = workspace?.role?.toUpperCase();

        if (currentRole === 'OWNER' || currentRole === 'ADMIN') {
          try {
            const permissions = await api.getWorkspaceAdminPermissions(currentWorkspaceId);
            if (!cancelled) setTeamPermissions(permissions);
          } catch {
            if (!cancelled) setTeamPermissions(null);
          }
        } else {
          setTeamPermissions(null);
        }
      } catch (err) {
        if (!cancelled) {
          setTeamError(
            err instanceof Error ? err.message : 'Could not load team information.'
          );
        }
      } finally {
        if (!cancelled) setTeamLoading(false);
      }
    }

    loadTeamsData();

    return () => {
      cancelled = true;
    };
  }, [user, workspaceId, activeView, workspace?.role]);
  useEffect(() => {
    if (!user || !workspaceId || activeView !== 'kanban') return;

    const currentWorkspaceId = workspaceId;
    let cancelled = false;

    async function loadKanbanMembers() {
      try {
        const memberItems = await api.listWorkspaceMembers(currentWorkspaceId);

        if (!cancelled) {
          setKanbanMembers(memberItems);
        }
      } catch (err) {
        if (!cancelled) {
          setError(
            err instanceof Error
              ? err.message
              : 'Could not load Kanban board members.'
          );
        }
      }
    }

    loadKanbanMembers();

    return () => {
      cancelled = true;
    };
  }, [user, workspaceId, activeView]);

  useEffect(() => {
    if (!user || !workspaceId || !selectedProjectId || activeView !== 'kanban') {
      setKanbanSettings(null);
      setKanbanCanManageSettings(false);
      return;
    }

    const currentWorkspaceId = workspaceId;
    const currentProjectId = selectedProjectId;
    const currentRole = workspace?.role?.toUpperCase();
    let cancelled = false;

    async function loadKanbanSettings() {
      setKanbanSettingsLoading(true);
      setKanbanSettingsError('');
      setKanbanSettings(null);
      setKanbanCanManageSettings(currentRole === 'OWNER');

      try {
        const settings = await api.getKanbanSettings(
          currentWorkspaceId,
          currentProjectId
        );

        if (cancelled) return;
        setKanbanSettings(settings);

        if (currentRole === 'ADMIN') {
          try {
            const permissions = await api.getWorkspaceAdminPermissions(
              currentWorkspaceId
            );

            if (!cancelled) {
              setKanbanCanManageSettings(
                permissions.canManageProjectSettings
              );
            }
          } catch {
            if (!cancelled) setKanbanCanManageSettings(false);
          }
        }
      } catch (err) {
        if (!cancelled) {
          setKanbanSettingsError(
            err instanceof Error
              ? err.message
              : 'Could not load Kanban settings.'
          );
        }
      } finally {
        if (!cancelled) setKanbanSettingsLoading(false);
      }
    }

    loadKanbanSettings();

    return () => {
      cancelled = true;
    };
  }, [user, workspaceId, selectedProjectId, activeView, workspace?.role]);
  useEffect(() => {
    if (!user || !workspaceId || !selectedProjectId || (activeView !== 'kanban' && activeView !== 'workflow')) {
      setWorkflowConfiguration(null);
      setWorkflowError('');
      setWorkflowCanManage(false);
      return;
    }

    let cancelled = false;

    async function loadWorkflowConfiguration() {
      setWorkflowConfiguration(null);
      setWorkflowLoading(true);
      setWorkflowError('');

      const currentRole = workspace?.role?.toUpperCase();
      setWorkflowCanManage(currentRole === 'OWNER');

      if (currentRole === 'ADMIN') {
        try {
          const permissions = await api.getWorkspaceAdminPermissions(workspaceId!);
          if (!cancelled) {
            setWorkflowCanManage(permissions.canManageProjectSettings);
          }
        } catch {
          if (!cancelled) setWorkflowCanManage(false);
        }
      }

      try {
        const configuration = await api.getWorkflowConfiguration(
          workspaceId!,
          selectedProjectId!
        );

        if (!cancelled) setWorkflowConfiguration(configuration);
      } catch (err) {
        if (!cancelled) {
          setWorkflowConfiguration(null);
          setWorkflowError(
            err instanceof Error ? err.message : 'Could not load project workflow.'
          );
        }
      } finally {
        if (!cancelled) setWorkflowLoading(false);
      }
    }

    loadWorkflowConfiguration();

    return () => {
      cancelled = true;
    };
  }, [user, workspaceId, selectedProjectId, activeView, workspace?.role]);

  async function refreshWorkflowConfiguration() {
    if (!workspaceId || !selectedProjectId) return;

    const configuration = await api.getWorkflowConfiguration(
      workspaceId,
      selectedProjectId
    );

    setWorkflowConfiguration(configuration);
  }

  async function refreshScrumData(preferredSprintId: number | null = selectedSprintId) {
    if (!workspaceId || !selectedProjectId) return;

    const [sprintItems, backlogItems] = await Promise.all([
      api.listSprints(workspaceId, selectedProjectId),
      api.getBacklog(workspaceId, selectedProjectId)
    ]);

    setScrumSprints(sprintItems);
    setBacklogIssues(backlogItems);

    const nextSprintId = preferredSprintId &&
      sprintItems.some((sprint) => sprint.id === preferredSprintId)
      ? preferredSprintId
      : sprintItems.find((sprint) => sprint.status === 'ACTIVE')?.id
        ?? sprintItems.find((sprint) => sprint.status === 'FUTURE')?.id
        ?? null;

    setSelectedSprintId(nextSprintId);

    if (nextSprintId !== null) {
      const items = await api.getSprintIssues(
        workspaceId,
        selectedProjectId,
        nextSprintId
      );
      setSprintIssues(items);
    } else {
      setSprintIssues([]);
    }
  }

  function resetSprintForm() {
    setShowSprintForm(false);
    setEditingSprintId(null);
    setSprintName('');
    setSprintGoal('');
    setSprintStartDate('');
    setSprintEndDate('');
  }

  function editSprint(sprint: Sprint) {
    setEditingSprintId(sprint.id);
    setSprintName(sprint.name);
    setSprintGoal(sprint.goal ?? '');
    setSprintStartDate(sprint.startDate ?? '');
    setSprintEndDate(sprint.endDate ?? '');
    setShowSprintForm(true);
    setScrumError('');
  }

  async function handleSaveSprint(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!workspaceId || !selectedProjectId) return;

    setScrumBusy(true);
    setScrumError('');

    try {
      const data = {
        name: sprintName.trim(),
        goal: sprintGoal.trim() || null,
        startDate: sprintStartDate || null,
        endDate: sprintEndDate || null
      };

      let savedSprint: Sprint;

      if (editingSprintId !== null) {
        savedSprint = await api.updateSprint(
          workspaceId,
          selectedProjectId,
          editingSprintId,
          data
        );
      } else {
        savedSprint = await api.createSprint(
          workspaceId,
          selectedProjectId,
          data
        );
      }

      resetSprintForm();
      await refreshScrumData(savedSprint.id);
    } catch (err) {
      setScrumError(err instanceof Error ? err.message : 'Could not save sprint.');
    } finally {
      setScrumBusy(false);
    }
  }

  async function handleStartSprint(sprintId: number) {
    if (!workspaceId || !selectedProjectId) return;

    setScrumBusy(true);
    setScrumError('');

    try {
      await api.startSprint(workspaceId, selectedProjectId, sprintId);
      await refreshScrumData(sprintId);
    } catch (err) {
      setScrumError(err instanceof Error ? err.message : 'Could not start sprint.');
    } finally {
      setScrumBusy(false);
    }
  }

  async function handleCompleteSprint(sprintId: number) {
    if (!workspaceId || !selectedProjectId) return;

    if (!window.confirm('Complete this sprint? Unfinished issues will remain available for backlog planning.')) {
      return;
    }

    setScrumBusy(true);
    setScrumError('');

    try {
      await api.completeSprint(workspaceId, selectedProjectId, sprintId);
      await refreshScrumData(sprintId);
    } catch (err) {
      setScrumError(err instanceof Error ? err.message : 'Could not complete sprint.');
    } finally {
      setScrumBusy(false);
    }
  }

  async function handleDeleteSprint(sprintId: number) {
    if (!workspaceId || !selectedProjectId) return;

    if (!window.confirm('Delete this future sprint? Its issues will return to the backlog.')) {
      return;
    }

    setScrumBusy(true);
    setScrumError('');

    try {
      await api.deleteSprint(workspaceId, selectedProjectId, sprintId);
      await refreshScrumData(
        selectedSprintId === sprintId ? null : selectedSprintId
      );
    } catch (err) {
      setScrumError(err instanceof Error ? err.message : 'Could not delete sprint.');
    } finally {
      setScrumBusy(false);
    }
  }

  async function handleAddIssueToSprint(issueId: number) {
    if (!workspaceId || !selectedProjectId || !selectedSprintId) return;

    setScrumBusy(true);
    setScrumError('');

    try {
      await api.addIssueToSprint(
        workspaceId,
        selectedProjectId,
        selectedSprintId,
        issueId
      );
      await refreshScrumData(selectedSprintId);
    } catch (err) {
      setScrumError(err instanceof Error ? err.message : 'Could not add issue to sprint.');
    } finally {
      setScrumBusy(false);
    }
  }

  async function handleRemoveIssueFromSprint(issueId: number) {
    if (!workspaceId || !selectedProjectId || !selectedSprintId) return;

    setScrumBusy(true);
    setScrumError('');

    try {
      await api.removeIssueFromSprint(
        workspaceId,
        selectedProjectId,
        selectedSprintId,
        issueId
      );
      await refreshScrumData(selectedSprintId);
    } catch (err) {
      setScrumError(err instanceof Error ? err.message : 'Could not move issue to backlog.');
    } finally {
      setScrumBusy(false);
    }
  }
  async function handleSendInvitation(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!workspaceId) return;

    setTeamBusy(true);
    setTeamError('');

    try {
      const invitation = await api.createWorkspaceInvitation(
        workspaceId,
        inviteEmail.trim(),
        inviteRole
      );

      setInviteEmail('');
      setInviteRole('MEMBER');
      setNotice(`Invitation sent to ${invitation.inviteeEmail}.`);
    } catch (err) {
      setTeamError(err instanceof Error ? err.message : 'Could not send invitation.');
    } finally {
      setTeamBusy(false);
    }
  }

  async function handleAddTeamMember(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!workspaceId) return;

    setTeamBusy(true);
    setTeamError('');

    try {
      const addedMember = await api.addWorkspaceMember(workspaceId, inviteEmail.trim());

      setTeamMembers((items) => [
        ...items.filter((item) => item.userId !== addedMember.userId),
        addedMember
      ]);
      setInviteEmail('');
      setNotice(`${addedMember.fullName} added to the workspace.`);
    } catch (err) {
      setTeamError(err instanceof Error ? err.message : 'Could not add workspace member.');
    } finally {
      setTeamBusy(false);
    }
  }

  async function handleCreateTeamMemberAccount(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!workspaceId) return;

    setTeamBusy(true);
    setTeamError('');

    try {
      const member = await api.createWorkspaceMemberAccount(workspaceId, {
        fullName: newMemberFullName.trim(),
        email: newMemberEmail.trim(),
        password: newMemberPassword
      });

      setTeamMembers((items) => [
        ...items.filter((item) => item.userId !== member.userId),
        member
      ]);
      setNewMemberFullName('');
      setNewMemberEmail('');
      setNewMemberPassword('');
      setNotice(`Account created for ${member.fullName}. Share the password securely.`);
    } catch (err) {
      setTeamError(err instanceof Error ? err.message : 'Could not create the member account.');
    } finally {
      setTeamBusy(false);
    }
  }

  async function handleTeamRoleChange(userId: number, role: WorkspaceRole) {
    if (!workspaceId) return;

    setTeamBusy(true);
    setTeamError('');

    try {
      const updatedMember = await api.updateWorkspaceMemberRole(
        workspaceId,
        userId,
        role
      );

      setTeamMembers((items) =>
        items.map((item) => item.userId === userId ? updatedMember : item)
      );
      setNotice('Member role updated successfully.');
    } catch (err) {
      setTeamError(err instanceof Error ? err.message : 'Could not update member role.');
    } finally {
      setTeamBusy(false);
    }
  }

  async function handleRemoveTeamMember(member: WorkspaceMember) {
    if (!workspaceId) return;

    const confirmed = window.confirm(
      `Remove ${member.fullName} from this workspace?`
    );
    if (!confirmed) return;

    setTeamBusy(true);
    setTeamError('');

    try {
      await api.removeWorkspaceMember(workspaceId, member.userId);

      setTeamMembers((items) =>
        items.filter((item) => item.userId !== member.userId)
      );
      setNotice(`${member.fullName} removed from the workspace.`);
    } catch (err) {
      setTeamError(err instanceof Error ? err.message : 'Could not remove workspace member.');
    } finally {
      setTeamBusy(false);
    }
  }

  async function handleAcceptInvitation(invitation: WorkspaceInvitation) {
    setTeamBusy(true);
    setTeamError('');

    try {
      await api.acceptWorkspaceInvitation(invitation.id);

      setTeamInvitations((items) =>
        items.filter((item) => item.id !== invitation.id)
      );

      setNotice(`You joined ${invitation.workspaceName}. Connect to that workspace to continue.`);
    } catch (err) {
      setTeamError(err instanceof Error ? err.message : 'Could not accept invitation.');
    } finally {
      setTeamBusy(false);
    }
  }

  async function handleDeclineInvitation(invitationId: number) {
    setTeamBusy(true);
    setTeamError('');

    try {
      await api.declineWorkspaceInvitation(invitationId);

      setTeamInvitations((items) =>
        items.filter((item) => item.id !== invitationId)
      );
      setNotice('Invitation declined.');
    } catch (err) {
      setTeamError(err instanceof Error ? err.message : 'Could not decline invitation.');
    } finally {
      setTeamBusy(false);
    }
  }
  async function loadIssueDetails(issue: Issue) {
    if (!workspaceId || !selectedProjectId) return;

    setSelectedIssue(issue);
    setComments([]);
    setActivity([]);
    setIssueAttachments([]);
    setIssueWorklogs([]);
    setCommentDraft('');
    setCommentAttachmentFile(null);
    setMentionUserIds([]);
    setEditingCommentId(null);
    setDetailError('');
    setDetailLoading(true);

    try {
      const [commentItems, activityItems, memberItems, watcherItems, attachmentItems, worklogItems] = await Promise.all([
        api.listComments(workspaceId, selectedProjectId, issue.id),
        api.listIssueActivity(workspaceId, selectedProjectId, issue.id),
        api.listWorkspaceMembers(workspaceId),
        api.listIssueWatchers(workspaceId, selectedProjectId, issue.id),
        api.listIssueAttachments(workspaceId, selectedProjectId, issue.id),
        api.listIssueWorklogs(workspaceId, selectedProjectId, issue.id)
      ]);

      const commentsWithAttachments = await Promise.all(commentItems.map(async (comment) => ({
        ...comment,
        attachments: await api.listCommentAttachments(
          workspaceId, selectedProjectId, issue.id, comment.id
        )
      })));

      setComments(commentsWithAttachments);
      setActivity(activityItems);
      setMembers(memberItems);
      setIssueWatchers(watcherItems);
      setIssueAttachments(attachmentItems);
      setIssueWorklogs(worklogItems);
      setIssueWatching(watcherItems.some((watcher) => watcher.userId === user?.userId));

      const [issueWorkflow, approvalRuns] = await Promise.all([
        api.getWorkflowConfiguration(workspaceId, selectedProjectId),
        api.listWorkflowApprovals(workspaceId, selectedProjectId, issue.id)
      ]);
      setIssueWorkflowConfiguration(issueWorkflow);
      setWorkflowApprovalRuns(approvalRuns);
    } catch (err) {
      setDetailError(err instanceof Error ? err.message : 'Could not load issue details.');
    } finally {
      setDetailLoading(false);
    }
  }

  async function handleToggleIssueWatch() {
    if (!workspaceId || !selectedProjectId || !selectedIssue) return;

    try {
      const result = await api.toggleIssueWatch(workspaceId, selectedProjectId, selectedIssue.id);
      setIssueWatching(result.watching);
      setIssueWatchers((items) => {
        if (result.watching) {
          const exists = items.some((item) => item.userId === result.userId);
          return exists ? items : [...items, result];
        }
        return items.filter((item) => item.userId !== result.userId);
      });
    } catch (err) {
      setDetailError(err instanceof Error ? err.message : 'Could not update issue watch status.');
    }
  }

  async function handleIssueAttachmentUpload(event: ChangeEvent<HTMLInputElement>) {
    if (!workspaceId || !selectedProjectId || !selectedIssue || !event.target.files || event.target.files.length === 0) {
      return;
    }

    const file = event.target.files[0];
    setDetailBusy(true);
    setDetailError('');

    try {
      const uploaded = await api.uploadIssueAttachment(workspaceId, selectedProjectId, selectedIssue.id, file);
      setIssueAttachments((items) => [uploaded, ...items]);
    } catch (err) {
      setDetailError(err instanceof Error ? err.message : 'Could not upload the attachment.');
    } finally {
      setDetailBusy(false);
      event.target.value = '';
    }
  }

  async function handleDownloadAttachment(attachment: IssueAttachment, commentId: number | null) {
    if (!workspaceId || !selectedProjectId || !selectedIssue) return;

    setDetailError('');
    try {
      const file = commentId === null
        ? await api.downloadIssueAttachment(workspaceId, selectedProjectId, selectedIssue.id, attachment.id)
        : await api.downloadCommentAttachment(
            workspaceId, selectedProjectId, selectedIssue.id, commentId, attachment.id
          );
      const url = URL.createObjectURL(file);
      const link = document.createElement('a');
      link.href = url;
      link.download = attachment.fileName;
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch (err) {
      setDetailError(err instanceof Error ? err.message : 'Could not download the attachment.');
    }
  }

  async function handleDeleteAttachment(attachment: IssueAttachment, commentId: number | null) {
    if (!workspaceId || !selectedProjectId || !selectedIssue) return;

    setDetailBusy(true);
    setDetailError('');
    try {
      if (commentId === null) {
        await api.deleteIssueAttachment(workspaceId, selectedProjectId, selectedIssue.id, attachment.id);
        setIssueAttachments((items) => items.filter((item) => item.id !== attachment.id));
      } else {
        await api.deleteCommentAttachment(
          workspaceId, selectedProjectId, selectedIssue.id, commentId, attachment.id
        );
        setComments((items) => items.map((comment) => comment.id === commentId
          ? { ...comment, attachments: (comment.attachments ?? []).filter((item) => item.id !== attachment.id) }
          : comment
        ));
      }
    } catch (err) {
      setDetailError(err instanceof Error ? err.message : 'Could not delete the attachment.');
    } finally {
      setDetailBusy(false);
    }
  }

  async function handleCreateWorklog() {
    if (!workspaceId || !selectedProjectId || !selectedIssue) return;

    const minutes = Number(worklogMinutes);
    if (!Number.isFinite(minutes) || minutes < 1) {
      setDetailError('Worklog minutes must be greater than zero.');
      return;
    }

    setDetailBusy(true);
    setDetailError('');

    try {
      const created = await api.createIssueWorklog(workspaceId, selectedProjectId, selectedIssue.id, {
        minutesSpent: minutes,
        comment: worklogComment.trim() || null,
      });

      setIssueWorklogs((items) => [created, ...items]);
      setWorklogMinutes('60');
      setWorklogComment('');
      setNotice('Worklog added.');
    } catch (err) {
      setDetailError(err instanceof Error ? err.message : 'Could not add the worklog.');
    } finally {
      setDetailBusy(false);
    }
  }

  function closeIssueDetails() {
    setSelectedIssue(null);
    setComments([]);
    setActivity([]);
    setIssueAttachments([]);
    setCommentDraft('');
    setCommentAttachmentFile(null);
    setMentionUserIds([]);
    setEditingCommentId(null);
    setEditingCommentContent('');
    setDetailError('');
    setMembers([]);
    setIssueWorkflowConfiguration(null);
    setWorkflowApprovalRuns([]);
    setWorkflowApprovalComment('');
  }

  async function refreshIssueDetails() {
    if (!workspaceId || !selectedProjectId || !selectedIssue) return;

    const issueId = selectedIssue.id;

    const [commentItems, activityItems, issueItems, worklogItems] = await Promise.all([
      api.listComments(workspaceId, selectedProjectId, issueId),
      api.listIssueActivity(workspaceId, selectedProjectId, issueId),
      api.listIssues(workspaceId, selectedProjectId),
      api.listIssueWorklogs(workspaceId, selectedProjectId, issueId)
    ]);

    const commentsWithAttachments = await Promise.all(commentItems.map(async (comment) => ({
      ...comment,
      attachments: await api.listCommentAttachments(
        workspaceId, selectedProjectId, issueId, comment.id
      )
    })));

    setComments(commentsWithAttachments);
    setActivity(activityItems);
    setIssueWorklogs(worklogItems);
    setIssues(issueItems);

    const refreshedIssue = issueItems.find(
      (issue) => issue.id === issueId
    );

    if (refreshedIssue) {
      setSelectedIssue(refreshedIssue);
    }

    const approvalRuns = await api.listWorkflowApprovals(
      workspaceId, selectedProjectId, issueId);
    setWorkflowApprovalRuns(approvalRuns);
  }

  async function handleNotificationReadChange(notification: Notification, read: boolean) {
    if (!workspaceId) return;

    setNotificationBusy(true);
    try {
      if (read) {
        await api.markNotificationRead(workspaceId, notification.id);
      } else {
        await api.markNotificationUnread(workspaceId, notification.id);
      }
      setNotifications((items) => items.map((item) =>
        item.id === notification.id ? { ...item, read } : item
      ));
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not update notification status.');
    } finally {
      setNotificationBusy(false);
    }
  }

  async function handleMarkAllNotificationsRead() {
    if (!workspaceId) return;

    setNotificationBusy(true);
    try {
      await api.markAllNotificationsRead(workspaceId);
      setNotifications((items) => items.map((item) => ({ ...item, read: true })));
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not mark notifications as read.');
    } finally {
      setNotificationBusy(false);
    }
  }

  async function handleNotificationPreferenceChange(
    key: keyof Pick<
      NotificationPreferences,
      'mentionsEnabled' | 'commentsEnabled' | 'assignmentsEnabled' |
      'issueUpdatesEnabled' | 'workflowApprovalsEnabled' | 'emailEnabled'
    >,
    enabled: boolean
  ) {
    if (!workspaceId || !notificationPreferences) return;

    const updated = { ...notificationPreferences, [key]: enabled };
    setNotificationPreferenceBusy(true);
    try {
      const saved = await api.updateNotificationPreferences(workspaceId, {
        mentionsEnabled: updated.mentionsEnabled,
        commentsEnabled: updated.commentsEnabled,
        assignmentsEnabled: updated.assignmentsEnabled,
        issueUpdatesEnabled: updated.issueUpdatesEnabled,
        workflowApprovalsEnabled: updated.workflowApprovalsEnabled,
        emailEnabled: updated.emailEnabled
      });
      setNotificationPreferences(saved);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not update notification preferences.');
    } finally {
      setNotificationPreferenceBusy(false);
    }
  }

  async function openNotification(notification: Notification) {
    if (!notification.projectId || !notification.issueId) {
      setError('This notification does not link to an issue.');
      return;
    }

    if (!notification.read && workspaceId) {
      try {
        await api.markNotificationRead(workspaceId, notification.id);
        setNotifications((items) => items.map((item) =>
          item.id === notification.id ? { ...item, read: true } : item
        ));
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Could not mark the notification as read.');
      }
    }

    setPendingNotificationIssue({
      projectId: notification.projectId,
      issueId: notification.issueId
    });
    setSelectedProjectId(notification.projectId);
    setActiveView('issues');
  }

  async function handleAssigneeChange(assigneeId: number | null) {
    if (!workspaceId || !selectedProjectId || !selectedIssue) return;

    setDetailBusy(true);
    setDetailError('');

    try {
      const updated = await api.updateIssue(
        workspaceId,
        selectedProjectId,
        selectedIssue.id,
        {
          summary: selectedIssue.summary,
          description: selectedIssue.description,
          issueType: selectedIssue.issueType,
          priority: selectedIssue.priority,
          assigneeId,
          epicId: selectedIssue.epicId,
          parentIssueId: selectedIssue.parentIssueId,
          storyPoints: selectedIssue.storyPoints,
          acceptanceCriteria: selectedIssue.acceptanceCriteria,
          backlogRank: selectedIssue.backlogRank,
          sprintId: selectedIssue.sprintId
        }
      );

      setSelectedIssue(updated);
      setIssues((items) =>
        items.map((item) => item.id === updated.id ? updated : item)
      );

      await refreshIssueDetails();
    } catch (err) {
      setDetailError(err instanceof Error ? err.message : 'Could not update assignee.');
    } finally {
      setDetailBusy(false);
    }
  }

  async function handleIssueStatusChange(status: IssueStatus) {
    if (!workspaceId || !selectedProjectId || !selectedIssue) return;

    setDetailBusy(true);
    setDetailError('');

    try {
      const updated = await api.changeIssueStatus(
        workspaceId,
        selectedProjectId,
        selectedIssue.id,
        status
      );

      setSelectedIssue(updated);
      setIssues((items) =>
        items.map((item) => item.id === updated.id ? updated : item)
      );

      await refreshIssueDetails();
    } catch (err) {
      setDetailError(err instanceof Error ? err.message : 'Could not update issue status.');
    } finally {
      setDetailBusy(false);
    }
  }

  async function handleWorkflowTransition(transitionId: number) {
    if (!workspaceId || !selectedProjectId || !selectedIssue || !issueWorkflowConfiguration) return;

    const transition = issueWorkflowConfiguration.transitions.find(
      (item) => item.id === transitionId
    );
    const targetStatus = transition && issueWorkflowConfiguration.statuses.find(
      (status) => status.id === transition.toStatusId
    );
    if (!transition || !targetStatus) {
      setDetailError('The selected workflow transition is no longer available.');
      return;
    }

    if (!transition.rules?.approvalStages?.length) {
      await handleIssueStatusChange(targetStatus.statusKey);
      return;
    }

    setDetailBusy(true);
    setDetailError('');
    try {
      const run = await api.requestWorkflowApproval(
        workspaceId,
        selectedProjectId,
        selectedIssue.id,
        transition.id
      );
      setWorkflowApprovalRuns((items) => [run, ...items]);
      setWorkflowApprovalComment('');
      setNotice(`Approval requested for ${transition.name}.`);
    } catch (err) {
      setDetailError(err instanceof Error ? err.message : 'Could not request workflow approval.');
    } finally {
      setDetailBusy(false);
    }
  }

  async function handleWorkflowApprovalAction(
    runId: number,
    action: 'approve' | 'reject'
  ) {
    if (!workspaceId || !selectedProjectId || !selectedIssue) return;
    if (action === 'reject' && !workflowApprovalComment.trim()) {
      setDetailError('Add a comment before rejecting this approval.');
      return;
    }

    setDetailBusy(true);
    setDetailError('');
    try {
      const update = action === 'approve'
        ? await api.approveWorkflowStage(
            workspaceId,
            selectedProjectId,
            selectedIssue.id,
            runId,
            workflowApprovalComment.trim()
          )
        : await api.rejectWorkflowStage(
            workspaceId,
            selectedProjectId,
            selectedIssue.id,
            runId,
            workflowApprovalComment.trim()
          );
      setWorkflowApprovalRuns((items) =>
        items.map((item) => item.id === update.id ? update : item)
      );
      setWorkflowApprovalComment('');
      await refreshIssueDetails();
      setNotice(action === 'approve' ? 'Approval recorded.' : 'Approval rejected.');
    } catch (err) {
      setDetailError(err instanceof Error ? err.message : `Could not ${action} this workflow stage.`);
    } finally {
      setDetailBusy(false);
    }
  }

  async function handleKanbanStatusChange(
    issueId: number,
    boardId: number,
    statusId: number
  ): Promise<Issue> {
    if (!workspaceId || !selectedProjectId) {
      throw new Error('Please select a workspace and project.');
    }

    const updated = await api.moveKanbanIssue(
      workspaceId,
      selectedProjectId,
      boardId,
      issueId,
      statusId
    );

    setIssues((items) =>
      items.map((item) => item.id === updated.id ? updated : item)
    );

    setSelectedIssue((current) =>
      current?.id === updated.id ? updated : current
    );

    return updated;
  }

  async function handleSaveKanbanSettings(
    settings: Pick<KanbanSettings, 'wipOpen' | 'wipInProgress' | 'wipInReview' | 'wipDone'>
  ): Promise<KanbanSettings> {
    if (!workspaceId || !selectedProjectId) {
      throw new Error('Please select a workspace and project.');
    }

    setKanbanSettingsError('');

    try {
      const updated = await api.updateKanbanSettings(
        workspaceId,
        selectedProjectId,
        settings
      );
      setKanbanSettings(updated);
      return updated;
    } catch (err) {
      const message = err instanceof Error
        ? err.message
        : 'Could not save Kanban settings.';
      setKanbanSettingsError(message);
      throw err;
    }
  }

  async function handleSaveKanbanPreference(
    swimlaneMode: KanbanSettings['swimlaneMode']
  ): Promise<KanbanSettings> {
    if (!workspaceId || !selectedProjectId) {
      throw new Error('Please select a workspace and project.');
    }

    setKanbanSettingsError('');

    try {
      const updated = await api.updateKanbanPreference(
        workspaceId,
        selectedProjectId,
        swimlaneMode
      );
      setKanbanSettings(updated);
      return updated;
    } catch (err) {
      const message = err instanceof Error
        ? err.message
        : 'Could not save your Kanban preference.';
      setKanbanSettingsError(message);
      throw err;
    }
  }

  async function handleSaveAgileDetails() {
    if (!workspaceId || !selectedProjectId || !selectedIssue) return;

    if (
      selectedIssue.issueType === 'SUB_TASK' &&
      !selectedIssue.parentIssueId
    ) {
      setDetailError('Please select a parent issue for this sub-task.');
      return;
    }

    setDetailBusy(true);
    setDetailError('');

    try {
      const updated = await api.updateIssue(
        workspaceId,
        selectedProjectId,
        selectedIssue.id,
        {
          summary: selectedIssue.summary,
          description: selectedIssue.description,
          issueType: selectedIssue.issueType,
          priority: selectedIssue.priority,
          assigneeId: selectedIssue.assigneeId,
          epicId: selectedIssue.epicId,
          parentIssueId: selectedIssue.parentIssueId,
          storyPoints: selectedIssue.storyPoints,
          acceptanceCriteria: selectedIssue.acceptanceCriteria,
          backlogRank: selectedIssue.backlogRank,
          sprintId: selectedIssue.sprintId
        }
      );

      setSelectedIssue(updated);
      setIssues((items) =>
        items.map((item) => item.id === updated.id ? updated : item)
      );

      await refreshIssueDetails();
    } catch (err) {
      setDetailError(
        err instanceof Error ? err.message : 'Could not update Agile details.'
      );
    } finally {
      setDetailBusy(false);
    }
  }

  async function handleCreateComment(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    if (!workspaceId || !selectedProjectId || !selectedIssue) return;

    const content = commentDraft.trim();
    if (!content) return;

    setDetailBusy(true);
    setDetailError('');

    try {
      const created = await api.createComment(
        workspaceId,
        selectedProjectId,
        selectedIssue.id,
        content,
        mentionUserIds
      );

      setCommentDraft('');
      setMentionUserIds([]);
      if (commentAttachmentFile) {
        try {
          await api.uploadCommentAttachment(
            workspaceId, selectedProjectId, selectedIssue.id, created.id, commentAttachmentFile
          );
          setCommentAttachmentFile(null);
        } catch (err) {
          setDetailError(
            `Comment posted, but the attachment could not be uploaded: ${
              err instanceof Error ? err.message : 'upload failed'
            }`
          );
        }
      }
      await refreshIssueDetails();
    } catch (err) {
      setDetailError(err instanceof Error ? err.message : 'Could not add comment.');
    } finally {
      setDetailBusy(false);
    }
  }

  function startEditingComment(comment: IssueComment) {
    setEditingCommentId(comment.id);
    setEditingCommentContent(comment.content);
    setDetailError('');
  }

  async function handleUpdateComment(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    if (!workspaceId || !selectedProjectId || !selectedIssue || !editingCommentId) return;

    const content = editingCommentContent.trim();
    if (!content) return;

    setDetailBusy(true);
    setDetailError('');

    try {
      await api.updateComment(
        workspaceId,
        selectedProjectId,
        selectedIssue.id,
        editingCommentId,
        content
      );

      setEditingCommentId(null);
      setEditingCommentContent('');
      await refreshIssueDetails();
    } catch (err) {
      setDetailError(err instanceof Error ? err.message : 'Could not update comment.');
    } finally {
      setDetailBusy(false);
    }
  }

  async function handleDeleteComment(commentId: number) {
    if (!workspaceId || !selectedProjectId || !selectedIssue) return;

    const confirmed = window.confirm('Are you sure you want to delete this comment?');
    if (!confirmed) return;

    setDetailBusy(true);
    setDetailError('');

    try {
      await api.deleteComment(
        workspaceId,
        selectedProjectId,
        selectedIssue.id,
        commentId
      );

      await refreshIssueDetails();
    } catch (err) {
      setDetailError(err instanceof Error ? err.message : 'Could not delete comment.');
    } finally {
      setDetailBusy(false);
    }
  }

  async function handleAuth(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError('');
    setNotice('');
    setBusy(true);

    try {
      const signInResult = await api.signIn(email.trim(), password);
      if (signInResult.kind === 'platform-admin') {
        clearSession();
        savePlatformAdminLogin(signInResult.response);
        setPassword('');
        window.location.assign('/platform-admin/dashboard.html');
        return;
      }

      const result = signInResult.response;
      clearPlatformAdminLogin();
      saveLogin(result);

      setUser({
        userId: result.userId,
        fullName: result.fullName,
        email: result.email
      });

      setWorkspace(null);
      setWorkspaceChoices([]);
      setWorkspaceInput('');
      setPassword('');
      setNotice('');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Something went wrong. Please try again.');
    } finally {
      setBusy(false);
    }
  }

  function handleLogout() {
    closeIssueDetails();
    clearSession();
    clearPlatformAdminLogin();
    setUser(null);
    setProjects([]);
    setIssues([]);
    setSelectedProjectId(null);
    setError('');
    setNotice('');
  }

  async function connectWorkspace(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError('');
    setBusy(true);

    const id = Number(workspaceInput.trim());

    if (!Number.isSafeInteger(id) || id <= 0) {
      setError('Choose a valid organization.');
      setBusy(false);
      return;
    }

    try {
      const details = await api.getWorkspace(id);

      const nextWorkspace = {
        workspaceId: details.id,
        workspaceName: details.name,
        role: details.role
      };

      saveWorkspace(nextWorkspace);
      setWorkspace(nextWorkspace);

      setProjects([]);
      setIssues([]);
      setSelectedProjectId(null);
      setWorkflowConfiguration(null);
      setWorkflowError('');
      setWorkflowLoading(false);
      setWorkflowCanManage(false);
      setKanbanSettings(null);
      setKanbanSettingsError('');
      setSelectedSprintId(null);
      setScrumSprints([]);
      setBacklogIssues([]);
      setSprintIssues([]);
      closeIssueDetails();

      setNotice('');
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Could not connect to this workspace.'
      );
    } finally {
      setBusy(false);
    }
  }

  async function handleCreateProject(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!workspaceId) return;

    setError('');
    setBusy(true);

    try {
      const created = await api.createProject(workspaceId, {
        name: projectName.trim(),
        projectKey: projectKey.trim().toUpperCase(),
        description: projectDescription.trim()
      });

      setProjects((items) => [...items, created]);
      setSelectedProjectId(created.id);
      setShowProjectForm(false);
      setProjectName('');
      setProjectKey('');
      setProjectDescription('');
      setNotice(`Project ${created.projectKey} created successfully.`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not create project.');
    } finally {
      setBusy(false);
    }
  }

  async function handleCreateIssue(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!workspaceId || !selectedProjectId) return;

    setError('');
    setBusy(true);

    try {
      const created = await api.createIssue(workspaceId, selectedProjectId, {
        summary: summary.trim(),
        description: description.trim() || undefined,
        issueType,
        priority,
        epicId,
        parentIssueId,
        storyPoints: storyPoints.trim() ? Number(storyPoints) : null,
        acceptanceCriteria: acceptanceCriteria.trim() || null,
        backlogRank: backlogRank.trim() || null
      });

      setIssues((items) => [...items, created]);
      setShowIssueForm(false);
      setSummary('');
      setDescription('');
      setIssueType('TASK');
      setPriority('MEDIUM');
      setEpicId(null);
      setParentIssueId(null);
      setStoryPoints('');
      setAcceptanceCriteria('');
      setBacklogRank('');
      setNotice(`${created.issueKey} created successfully.`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not create issue.');
    } finally {
      setBusy(false);
    }
  }

  function updateProjectName(value: string) {
    setProjectName(value);

    if (!projectKey || projectKey === projectName.toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 5)) {
      setProjectKey(value.toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 5));
    }
  }

  function formatDate(value: string | null) {
    if (!value) return 'Not available';

    const date = new Date(value);
    return Number.isNaN(date.getTime()) ? value : date.toLocaleString();
  }

  function activityLabel(item: IssueActivity) {
    switch (item.action) {
      case 'ISSUE_CREATED':
        return 'created this issue';

      case 'ISSUE_FIELD_CHANGED':
        switch (item.fieldName) {
          case 'assigneeId':
            return 'changed the assignee';
          case 'summary':
            return 'updated the summary';
          case 'description':
            return 'updated the description';
          case 'issueType':
            return 'changed the issue type';
          case 'priority':
            return 'changed the priority';
          default:
            return `updated ${item.fieldName || 'an issue field'}`;
        }

      case 'ISSUE_STATUS_CHANGED':
        return 'changed the issue status';

      case 'WORKFLOW_APPROVAL_REQUESTED':
        return 'requested workflow approval';

      case 'WORKFLOW_APPROVAL_APPROVED':
        return 'approved a workflow stage';

      case 'WORKFLOW_APPROVAL_REJECTED':
        return 'rejected a workflow stage';

      case 'WORKFLOW_TRANSITION_APPROVED':
        return 'completed a workflow transition after approval';

      case 'COMMENT_ADDED':
        return 'added a comment';

      case 'COMMENT_UPDATED':
        return 'updated a comment';

      case 'COMMENT_DELETED':
        return 'deleted a comment';

      default:
        return item.action.toLowerCase().replace(/_/g, ' ');
    }
  }

  function activityDisplayValue(item: IssueActivity, value: string | null) {
    if (!value) return '';

    if (item.fieldName === 'assigneeId') {
      const member = members.find(
        (item) => String(item.userId) === value
      );

      return member?.fullName || 'Workspace member';
    }

    if (item.fieldName === 'issueType') {
      return value.charAt(0) + value.slice(1).toLowerCase();
    }

    if (item.fieldName === 'priority') {
      return value.charAt(0) + value.slice(1).toLowerCase();
    }

    if (item.fieldName === 'status' || item.action === 'ISSUE_STATUS_CHANGED') {
      return value
        .toLowerCase()
        .replace(/_/g, ' ')
        .replace(/\b\w/g, (character) => character.toUpperCase());
    }

    return value;
  }

  if (!user) {
    return (
      <MarketingLanding
        email={email}
        password={password}
        error={error}
        notice={notice}
        busy={busy}
        onEmailChange={setEmail}
        onPasswordChange={setPassword}
        onSubmit={handleAuth}
      />
    );
  }

  const selectedProject = projects.find((project) => project.id === selectedProjectId);

  const normalizedIssueSearch = issueSearch.trim().toLowerCase();

  const filteredIssues = issues.filter((issue) => {
    if (!normalizedIssueSearch) return true;

    return [
      issue.issueKey,
      issue.summary,
      issue.description ?? '',
      issue.issueType,
      issue.priority,
      issue.status.replace(/_/g, ' ')
    ].some((value) => value.toLowerCase().includes(normalizedIssueSearch));
  });

  const openCount = issues.filter((issue) => issue.status !== 'DONE').length;
  const totalWorkMinutes = issueWorklogs.reduce((sum, item) => sum + item.minutesSpent, 0);
  const currentWorkflowStatusId = issueWorkflowConfiguration?.statuses.find(
    (status) => status.statusKey === selectedIssue?.status
  )?.id;
  const availableIssueTransitions = issueWorkflowConfiguration?.transitions.filter(
    (transition) => {
      const roles = transition.rules?.allowedRoles ?? [];
      return transition.enabled
        && transition.fromStatusId === currentWorkflowStatusId
        && (!roles.length || roles.includes(workspace?.role ?? ''));
    }
  ) ?? [];

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand"><div className="brand-mark">V</div><span>vyuh</span><span className="brand-tag">WORK</span></div>

        <div className="workspace-label">WORKSPACE</div>
        <div className="workspace-switch">
          <span className="workspace-avatar">H</span>
          <span><strong>{workspace?.workspaceName ?? 'Choose workspace'}</strong><small>{workspace?.role ?? 'Workspace access'}</small></span>
          <ChevronDown size={14} className="chevron" />
        </div>

        <div className="nav-label">WORKSPACE</div>
        <nav>
          <button className={`nav-item ${activeView === 'overview' ? 'active' : ''}`} onClick={() => setActiveView('overview')}><LayoutDashboard size={18}/><span>Overview</span></button>
          <button className={`nav-item ${activeView === 'issues' ? 'active' : ''}`} onClick={() => setActiveView('issues')}><ListTodo size={18}/><span>Issues</span></button>
          <button className={`nav-item ${activeView === 'kanban' ? 'active' : ''}`} onClick={() => setActiveView('kanban')}><KanbanSquare size={18}/><span>Kanban board</span></button>
          <button className={`nav-item ${activeView === 'scrum' ? 'active' : ''}`} onClick={() => setActiveView('scrum')}><KanbanSquare size={18}/><span>Scrum board</span></button>
          <button className={`nav-item ${activeView === 'planning' ? 'active' : ''}`} onClick={() => setActiveView('planning')}><CalendarDays size={18}/><span>Planning</span></button>
          <button className={`nav-item ${activeView === 'projects' ? 'active' : ''}`} onClick={() => setActiveView('projects')}><FolderKanban size={18}/><span>Projects</span></button>
          <button className={`nav-item ${activeView === 'teams' ? 'active' : ''}`} onClick={() => setActiveView('teams')}><Users size={18}/><span>Teams</span></button>
          <button className={`nav-item ${activeView === 'workload' ? 'active' : ''}`} onClick={() => setActiveView('workload')}><Activity size={18}/><span>Workload</span></button>
          <button className={`nav-item ${activeView === 'search' ? 'active' : ''}`} onClick={() => setActiveView('search')}><Search size={18}/><span>Search</span></button>
          <button className={`nav-item ${activeView === 'notifications' ? 'active' : ''}`} onClick={() => setActiveView('notifications')}><Bell size={18}/><span>Notifications</span></button>
        </nav>

        <div className="nav-label space-top">MANAGE</div>
        <button className={`nav-item ${activeView === 'workflow' ? 'active' : ''}`} onClick={() => setActiveView('workflow')}><GitBranch size={18}/><span>Workflow</span></button>
        <button className={`nav-item ${activeView === 'settings' ? 'active' : ''}`} onClick={() => setActiveView('settings')}><Settings size={18}/><span>Settings</span></button>

        <div className="sidebar-bottom">
          <div className="avatar">{user.fullName.charAt(0).toUpperCase()}</div>
          <div className="sidebar-user"><strong>{user.fullName}</strong><small>{user.email}</small></div>
          <button className="icon-button logout-button" onClick={handleLogout} title="Sign out" aria-label="Sign out"><LogOut size={16}/></button>
        </div>
      </aside>

      <main className="main-area">
        <header className="topbar">
          <div className="breadcrumbs">Workspace <span>/</span> <strong>Overview</strong></div>
          <div className="top-actions">
            <button className="icon-button" aria-label="Search" onClick={() => document.getElementById('issue-search')?.focus()}><Search size={18}/></button>
            <button className="icon-button" aria-label="Notifications" onClick={() => setActiveView('notifications')}><Bell size={18}/></button>
            <div className="avatar">{user.fullName.charAt(0).toUpperCase()}</div>
          </div>
        </header>

        <section className="page-content">
          <div className="welcome-row">
            <div><div className="eyebrow">YOUR WORKSPACE</div><h1>Good to have you back, {user.fullName.split(' ')[0]}.</h1><p className="muted">A clear view of your projects, priorities and progress.</p></div>
            <button className="primary-button" onClick={() => { setShowProjectForm(true); setError(''); }}><Plus size={16}/> Create project</button>
          </div>

          {error && <div className="form-alert error dashboard-alert" role="alert">{error}<button onClick={() => setError('')} aria-label="Dismiss"><X size={15}/></button></div>}
          {notice && <div className="form-alert success dashboard-alert" role="status">{notice}<button onClick={() => setNotice('')} aria-label="Dismiss"><X size={15}/></button></div>}

          {!workspace && (
            <section className="panel workspace-connect">
              <div className="auth-icon"><FolderKanban size={21}/></div>
              <div>
                <h2>{workspaceLoading
                  ? 'Loading your organizations'
                  : workspaceChoices.length
                    ? 'Choose your organization'
                    : 'No organization assigned'}</h2>
                <p className="muted">{workspaceLoading
                  ? 'Looking up the organizations associated with your account.'
                  : workspaceChoices.length
                    ? 'Select an organization associated with your account.'
                    : 'Ask your organization administrator to create your account and add it to the organization.'}</p>
              </div>
              {!workspaceLoading && workspaceChoices.length > 0 && (
                <form onSubmit={connectWorkspace}>
                  <select aria-label="Organization" value={workspaceInput} onChange={(e) => setWorkspaceInput(e.target.value)} required>
                    {workspaceChoices.map((choice) => (
                      <option key={choice.id} value={choice.id}>{choice.name}</option>
                    ))}
                  </select>
                  <button className="primary-button" type="submit">Continue</button>
                </form>
              )}
            </section>
          )}

          {workspace && (
            <>
              <div className="api-banner online"><CheckCircle2 size={18}/><div><strong>Signed in successfully</strong><small>Connected as {user.email}. Workspace ID: {workspace.workspaceId}</small></div><span className="api-status">AUTHENTICATED</span></div>

              {activeView === 'search' ? (
                <section className="panel data-panel">
                  <div className="panel-heading">
                    <div>
                      <h2><Search size={19}/> Advanced search</h2>
                      <p className="muted">Filter issues across the project and export the current result set.</p>
                    </div>
                    <button
                      className="secondary-button"
                      type="button"
                      onClick={async () => {
                        if (!workspaceId || !selectedProjectId) return;
                        const csv = await api.exportIssuesCsv(workspaceId, selectedProjectId, {
                          query: searchQuery,
                          status: searchStatus,
                          priority: searchPriority,
                          issueType: searchType,
                        });
                        const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
                        const url = URL.createObjectURL(blob);
                        const link = document.createElement('a');
                        link.href = url;
                        link.download = 'vyuh-issues.csv';
                        link.click();
                        URL.revokeObjectURL(url);
                      }}
                    >
                      Export CSV
                    </button>
                  </div>

                  <div className="team-members-list">
                    <div className="team-member-row">
                      <div className="team-member-info" style={{ flex: 1 }}>
                        <input value={searchQuery} onChange={(e) => setSearchQuery(e.target.value)} placeholder="Search by summary, key, status or text" className="detail-control" />
                      </div>
                      <div className="team-member-actions" style={{ gap: 8 }}>
                        <select value={searchStatus} onChange={(e) => setSearchStatus(e.target.value)} className="detail-control">
                          <option value="">Any status</option>
                          <option value="OPEN">Open</option>
                          <option value="IN_PROGRESS">In progress</option>
                          <option value="DONE">Done</option>
                        </select>
                        <select value={searchPriority} onChange={(e) => setSearchPriority(e.target.value)} className="detail-control">
                          <option value="">Any priority</option>
                          <option value="LOW">Low</option>
                          <option value="MEDIUM">Medium</option>
                          <option value="HIGH">High</option>
                          <option value="CRITICAL">Critical</option>
                        </select>
                        <select value={searchType} onChange={(e) => setSearchType(e.target.value)} className="detail-control">
                          <option value="">Any type</option>
                          <option value="TASK">Task</option>
                          <option value="BUG">Bug</option>
                          <option value="STORY">Story</option>
                          <option value="EPIC">Epic</option>
                          <option value="SUB_TASK">Sub-task</option>
                        </select>
                      </div>
                    </div>
                  </div>

                  {searchLoading ? (
                    <div className="empty-state"><RefreshCw size={20} className="spin"/><p>Searching issues...</p></div>
                  ) : searchResults.length === 0 ? (
                    <div className="empty-state"><Search size={24}/><strong>No matching issues.</strong></div>
                  ) : (
                    <div className="issue-list">
                      {searchResults.map((issue) => (
                        <button key={issue.id} type="button" className="issue-row" onClick={() => loadIssueDetails(issue)}>
                          <div className="issue-main">
                            <span className="issue-key">{issue.issueKey}</span>
                            <strong>{issue.summary}</strong>
                          </div>
                          <div className="issue-meta">
                            <span className="issue-type-pill">{issue.issueType}</span>
                            <span className="issue-status-pill">{issue.status}</span>
                          </div>
                        </button>
                      ))}
                    </div>
                  )}
                </section>
              ) : activeView === 'teams' ? (
                <section className="panel data-panel">
                  <div className="panel-heading">
                    <div>
                      <h2><Users size={19}/> Workspace team</h2>
                      <p className="muted">View workspace members and manage team access.</p>
                    </div>
                    <span className="project-key">{teamMembers.length} members</span>
                  </div>

                  {teamError && <div className="form-alert error" role="alert">{teamError}</div>}

                  {teamLoading ? (
                    <div className="empty-state"><RefreshCw size={20} className="spin"/><p>Loading team...</p></div>
                  ) : (
                    <>
                      {teamInvitations.length > 0 && (
                        <div className="team-invitations">
                          <h3>Pending invitations for you</h3>
                          {teamInvitations.map((invitation) => (
                            <div className="team-member-row" key={invitation.id}>
                              <div className="team-member-info">
                                <strong>{invitation.workspaceName}</strong>
                                <small>Invited as {invitation.role}</small>
                              </div>
                              <div className="team-member-actions">
                                <button className="primary-button" disabled={teamBusy} onClick={() => handleAcceptInvitation(invitation)}>Accept</button>
                                <button className="secondary-button" disabled={teamBusy} onClick={() => handleDeclineInvitation(invitation.id)}>Decline</button>
                              </div>
                            </div>
                          ))}
                        </div>
                      )}

                      {workspace.role.toUpperCase() === 'OWNER' && (
                        <div className="team-management-forms">
                          <form className="team-invite-form" onSubmit={handleSendInvitation}>
                            <h3>Invite a team member</h3>
                            <p className="muted">Send an invitation to an existing Vyuh user.</p>
                            <div className="team-form-controls">
                              <input type="email" value={inviteEmail} onChange={(event) => setInviteEmail(event.target.value)} placeholder="Enter email address" required/>
                              <select value={inviteRole} onChange={(event) => setInviteRole(event.target.value as WorkspaceRole)}>
                                <option value="MEMBER">Member</option>
                                <option value="ADMIN">Admin</option>
                              </select>
                              <button className="primary-button" type="submit" disabled={teamBusy}>{teamBusy ? 'Please wait...' : 'Send invitation'}</button>
                            </div>
                          </form>
                        </div>
                      )}

                      {canAddWorkspaceMembers && (
                        <form className="team-invite-form" onSubmit={handleCreateTeamMemberAccount}>
                          <h3>Create a team member account</h3>
                          <p className="muted">Create a Vyuh login and add the person to this organization. Share their password securely.</p>
                          <div className="team-form-controls">
                            <input value={newMemberFullName} onChange={(event) => setNewMemberFullName(event.target.value)} placeholder="Full name" autoComplete="name" required maxLength={120}/>
                            <input type="email" value={newMemberEmail} onChange={(event) => setNewMemberEmail(event.target.value)} placeholder="Email address" autoComplete="email" required maxLength={254}/>
                            <input type="password" value={newMemberPassword} onChange={(event) => setNewMemberPassword(event.target.value)} placeholder="Temporary password (8+ characters)" autoComplete="new-password" required minLength={8} maxLength={72}/>
                            <button className="primary-button" type="submit" disabled={teamBusy}>{teamBusy ? 'Please wait...' : 'Create account'}</button>
                          </div>
                        </form>
                      )}

                      {canAddWorkspaceMembers && (
                        <form className="team-invite-form" onSubmit={handleAddTeamMember}>
                          <h3>Add an existing member directly</h3>
                          <p className="muted">Add a Vyuh account that already exists to this organization.</p>
                          <div className="team-form-controls">
                            <input type="email" value={inviteEmail} onChange={(event) => setInviteEmail(event.target.value)} placeholder="Enter existing user's email" required/>
                            <button className="secondary-button" type="submit" disabled={teamBusy}>{teamBusy ? 'Please wait...' : 'Add member'}</button>
                          </div>
                        </form>
                      )}
                      <div className="team-members-list">
                        <h3>Workspace members</h3>
                        {teamMembers.length === 0 ? (
                          <div className="empty-state"><Users size={25}/><strong>No members found</strong></div>
                        ) : (
                          teamMembers.map((member) => {
                            const isCurrentUser = member.email.toLowerCase() === user.email.toLowerCase();
                            const isOwner = member.role === 'OWNER';

                            return (
                              <div className="team-member-row" key={member.userId}>
                                <div className="avatar">{member.fullName.charAt(0).toUpperCase()}</div>
                                <div className="team-member-info">
                                  <strong>{member.fullName}{isCurrentUser ? ' (You)' : ''}</strong>
                                  <small>{member.email}</small>
                                </div>
                                <span className={`team-role role-${member.role.toLowerCase()}`}>{member.role}</span>

                                {workspace.role.toUpperCase() === 'OWNER' && !isOwner && !isCurrentUser && (
                                  <div className="team-member-actions">
                                    <select
                                      aria-label={`Change role for ${member.fullName}`}
                                      value={member.role}
                                      disabled={teamBusy}
                                      onChange={(event) => handleTeamRoleChange(member.userId, event.target.value as WorkspaceRole)}
                                    >
                                      <option value="MEMBER">Member</option>
                                      <option value="ADMIN">Admin</option>
                                    </select>
                                    <button className="secondary-button" disabled={teamBusy} onClick={() => handleRemoveTeamMember(member)}>Remove</button>
                                  </div>
                                )}
                              </div>
                            );
                          })
                        )}
                      </div>
                    </>
                  )}
                </section>
              ) : activeView === 'notifications' ? (
                <section className="panel data-panel">
                  <div className="panel-heading">
                    <div>
                      <h2><Bell size={19}/> Notifications</h2>
                      <p className="muted">Recent mentions, updates and workspace activity.</p>
                    </div>
                    <div className="notification-heading-actions">
                      <span className="project-key">{notifications.filter((notification) => !notification.read).length} unread</span>
                      <button
                        className="secondary-button"
                        type="button"
                        disabled={notificationBusy || notifications.every((item) => item.read)}
                        onClick={handleMarkAllNotificationsRead}
                      >
                        Mark all read
                      </button>
                    </div>
                  </div>

                  {notificationPreferences && (
                    <div className="notification-preferences">
                      <h3>Notification preferences</h3>
                      <div className="notification-preference-options">
                        {([
                          ['mentionsEnabled', 'Mentions'],
                          ['commentsEnabled', 'Comments'],
                          ['assignmentsEnabled', 'Assignments'],
                          ['issueUpdatesEnabled', 'Issue updates'],
                          ['workflowApprovalsEnabled', 'Workflow approvals']
                        ] as const).map(([key, label]) => (
                          <label key={key}>
                            <input
                              type="checkbox"
                              checked={notificationPreferences[key]}
                              disabled={notificationPreferenceBusy}
                              onChange={(event) => handleNotificationPreferenceChange(key, event.target.checked)}
                            />
                            {label}
                          </label>
                        ))}
                        <label>
                          <input
                            type="checkbox"
                            checked={notificationPreferences.emailEnabled}
                            disabled={notificationPreferenceBusy || !notificationPreferences.emailDeliveryAvailable}
                            onChange={(event) => handleNotificationPreferenceChange('emailEnabled', event.target.checked)}
                          />
                          Email delivery
                        </label>
                      </div>
                      <small>
                        {notificationPreferences.emailDeliveryAvailable
                          ? 'Email delivery follows the configured SMTP service.'
                          : 'Email delivery is disabled by workspace configuration.'}
                      </small>
                    </div>
                  )}

                  {notificationLoading ? (
                    <div className="empty-state"><RefreshCw size={20} className="spin"/><p>Loading notifications...</p></div>
                  ) : notifications.length === 0 ? (
                    <div className="empty-state"><Bell size={25}/><strong>No notifications yet.</strong></div>
                  ) : (
                    <div className="team-members-list">
                      {notifications.map((notification) => (
                        <div className="team-member-row" key={notification.id}>
                          <div className="avatar">{(notification.actorName || 'N').charAt(0).toUpperCase()}</div>
                          <div className="team-member-info">
                            <strong>
                              {notification.issueId !== null && notification.projectId !== null ? (
                                <button className="notification-open-link" type="button" onClick={() => openNotification(notification)}>
                                  {notification.title}
                                </button>
                              ) : notification.title}
                            </strong>
                            <small>{notification.message}</small>
                            <small>{formatDate(notification.createdAt)}</small>
                          </div>
                          <div className="team-member-actions">
                            <button
                              className="secondary-button"
                              type="button"
                              disabled={notificationBusy}
                              onClick={() => handleNotificationReadChange(notification, !notification.read)}
                            >
                              Mark {notification.read ? 'unread' : 'read'}
                            </button>
                            <span className={`team-role role-${notification.read ? 'member' : 'admin'}`}>{notification.read ? 'Read' : 'Unread'}</span>
                          </div>
                        </div>
                      ))}
                    </div>
                  )}
                </section>
              ) : activeView === 'workload' ? (
                <section className="panel data-panel">
                  <div className="panel-heading">
                    <div>
                      <h2><Activity size={19}/> Workload &amp; resource management</h2>
                      <p className="muted">Track team capacity, sprint load, overdue work and membership utilization.</p>
                    </div>
                    <button
                      className="secondary-button"
                      type="button"
                      onClick={() => {
                        setWorkloadProjectId(null);
                        setWorkloadSprintId(null);
                        setWorkloadMemberId(null);
                        setWorkloadFromDate('');
                        setWorkloadToDate('');
                      }}
                    >
                      Reset filters
                    </button>
                  </div>

                  <div className="team-members-list" style={{ gap: 12 }}>
                    <div className="team-member-row">
                      <div className="team-member-info" style={{ flex: 1 }}>
                        <label>
                          <strong>Project</strong>
                          <select
                            className="detail-control"
                            value={workloadProjectId ?? ''}
                            onChange={(event) => setWorkloadProjectId(event.target.value ? Number(event.target.value) : null)}
                          >
                            <option value="">All projects</option>
                            {projects.map((project) => (
                              <option key={project.id} value={project.id}>{project.name}</option>
                            ))}
                          </select>
                        </label>
                      </div>
                      <div className="team-member-info" style={{ flex: 1 }}>
                        <label>
                          <strong>Sprint</strong>
                          <select
                            className="detail-control"
                            value={workloadSprintId ?? ''}
                            onChange={(event) => setWorkloadSprintId(event.target.value ? Number(event.target.value) : null)}
                          >
                            <option value="">All sprints</option>
                            {scrumSprints
                              .filter((sprint) => workloadProjectId ? sprint.projectId === workloadProjectId : true)
                              .map((sprint) => (
                                <option key={sprint.id} value={sprint.id}>{sprint.name}</option>
                              ))}
                          </select>
                        </label>
                      </div>
                      <div className="team-member-info" style={{ flex: 1 }}>
                        <label>
                          <strong>Member</strong>
                          <select
                            className="detail-control"
                            value={workloadMemberId ?? ''}
                            onChange={(event) => setWorkloadMemberId(event.target.value ? Number(event.target.value) : null)}
                          >
                            <option value="">All members</option>
                            {teamMembers.map((member) => (
                              <option key={member.userId} value={member.userId}>{member.fullName}</option>
                            ))}
                          </select>
                        </label>
                      </div>
                    </div>
                    <div className="team-member-row">
                      <div className="team-member-info" style={{ flex: 1 }}>
                        <label>
                          <strong>From date</strong>
                          <input
                            className="detail-control"
                            type="date"
                            value={workloadFromDate}
                            onChange={(event) => setWorkloadFromDate(event.target.value)}
                          />
                        </label>
                      </div>
                      <div className="team-member-info" style={{ flex: 1 }}>
                        <label>
                          <strong>To date</strong>
                          <input
                            className="detail-control"
                            type="date"
                            value={workloadToDate}
                            onChange={(event) => setWorkloadToDate(event.target.value)}
                          />
                        </label>
                      </div>
                    </div>
                  </div>

                  {workloadLoading ? (
                    <div className="empty-state"><RefreshCw size={20} className="spin"/><p>Loading workload overview...</p></div>
                  ) : !workloadOverview ? (
                    <div className="empty-state"><Activity size={24}/><strong>No workload data available.</strong></div>
                  ) : (
                    <>
                      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 12, marginBottom: 20 }}>
                        <div className="team-member-row">
                          <div className="team-member-info">
                            <strong>{workloadOverview.totalMembers}</strong>
                            <small>Total members</small>
                          </div>
                        </div>
                        <div className="team-member-row">
                          <div className="team-member-info">
                            <strong>{workloadOverview.totalIssues}</strong>
                            <small>Assigned issues</small>
                          </div>
                        </div>
                        <div className="team-member-row">
                          <div className="team-member-info">
                            <strong>{workloadOverview.totalStoryPoints}</strong>
                            <small>Story points</small>
                          </div>
                        </div>
                        <div className="team-member-row">
                          <div className="team-member-info">
                            <strong>{Math.round(workloadOverview.teamUtilizationPercent)}%</strong>
                            <small>Team utilization</small>
                          </div>
                        </div>
                        <div className="team-member-row">
                          <div className="team-member-info">
                            <strong>{workloadOverview.blockedIssues}</strong>
                            <small>Blocked</small>
                          </div>
                        </div>
                        <div className="team-member-row">
                          <div className="team-member-info">
                            <strong>{workloadOverview.overdueIssues}</strong>
                            <small>Overdue</small>
                          </div>
                        </div>
                      </div>

                      <div className="team-members-list">
                        <h3>Capacity overview</h3>
                        {workloadOverview.members.length === 0 ? (
                          <div className="empty-state"><Users size={20}/><strong>No members in scope.</strong></div>
                        ) : (
                          workloadOverview.members.map((member) => (
                            <div className="team-member-row" key={member.userId}>
                              <div className="avatar">{member.fullName.charAt(0).toUpperCase()}</div>
                              <div className="team-member-info">
                                <strong>{member.fullName}</strong>
                                <small>{member.email}</small>
                              </div>
                              <div className="team-member-actions">
                                <span className={`team-role role-${member.workloadStatus === 'OVERLOADED' ? 'admin' : member.workloadStatus === 'UNDERUTILIZED' ? 'member' : 'owner'}`}>
                                  {member.workloadStatus}
                                </span>
                                <small>{member.assignedIssueCount} issues · {member.storyPoints} pts · {Math.round(member.loadPercent)}% load</small>
                              </div>
                            </div>
                          ))
                        )}
                      </div>

                      <div className="team-members-list" style={{ marginTop: 18 }}>
                        <h3>Overloaded members</h3>
                        {workloadOverview.overloadedMembers.length === 0 ? (
                          <p className="muted">No overloaded members in the current scope.</p>
                        ) : (
                          workloadOverview.overloadedMembers.map((member) => (
                            <div className="team-member-row" key={member.userId}>
                              <div className="team-member-info">
                                <strong>{member.fullName}</strong>
                                <small>{member.assignedIssueCount} assigned issues · {Math.round(member.loadPercent)}% load</small>
                              </div>
                            </div>
                          ))
                        )}
                      </div>

                      <div className="team-members-list" style={{ marginTop: 18 }}>
                        <h3>Underutilized members</h3>
                        {workloadOverview.underutilizedMembers.length === 0 ? (
                          <p className="muted">No underutilized members in the current scope.</p>
                        ) : (
                          workloadOverview.underutilizedMembers.map((member) => (
                            <div className="team-member-row" key={member.userId}>
                              <div className="team-member-info">
                                <strong>{member.fullName}</strong>
                                <small>{member.assignedIssueCount} assigned issues · {Math.round(member.loadPercent)}% load</small>
                              </div>
                            </div>
                          ))
                        )}
                      </div>
                    </>
                  )}
                </section>
              ) : activeView === 'planning' ? (
                <PlanningPage
                  workspaceId={workspace.workspaceId}
                  projects={projects}
                  projectId={selectedProjectId}
                  onProjectChange={setSelectedProjectId}
                  onOpenIssue={loadIssueDetails}
                />
              ) : activeView === 'scrum' ? (
                <section className="panel data-panel">
                  <div className="panel-heading">
                    <div>
                      <h2><KanbanSquare size={20}/> Scrum board</h2>
                      <p className="muted">Manage your project backlog and sprints.</p>
                    </div>
                    <button
                      className="primary-button"
                      type="button"
                      disabled={!selectedProjectId || scrumBusy}
                      onClick={() => {
                        setEditingSprintId(null);
                        setSprintName('');
                        setSprintGoal('');
                        setSprintStartDate('');
                        setSprintEndDate('');
                        setScrumError('');
                        setShowSprintForm(true);
                      }}
                    >
                      <Plus size={15}/> Create sprint
                    </button>
                  </div>

                  {scrumError && <p className="error-text">{scrumError}</p>}

                  {!selectedProjectId ? (
                    <div className="empty-state">
                      <FolderKanban size={25}/>
                      <strong>Select a project first</strong>
                    </div>
                  ) : scrumLoading ? (
                    <div className="empty-state">
                      <RefreshCw className="spin" size={20}/>
                      <p>Loading Scrum data...</p>
                    </div>
                  ) : (
                    <>
                      <div className="scrum-toolbar">
                        <label>
                          <strong>Selected sprint</strong>
                          <select
                            value={selectedSprintId ?? ''}
                            onChange={(event) => setSelectedSprintId(
                              event.target.value ? Number(event.target.value) : null
                            )}
                          >
                            <option value="">Select a sprint</option>
                            {scrumSprints.map((sprint) => (
                              <option key={sprint.id} value={sprint.id}>
                                {sprint.name} ({sprint.status})
                              </option>
                            ))}
                          </select>
                        </label>
                      </div>

                      {showSprintForm && (
                        <form className="team-invite-form" onSubmit={handleSaveSprint}>
                          <h3>{editingSprintId !== null ? 'Edit sprint' : 'Create sprint'}</h3>
                          <input
                            value={sprintName}
                            onChange={(event) => setSprintName(event.target.value)}
                            placeholder="Sprint name"
                            maxLength={120}
                            required
                          />
                          <textarea
                            value={sprintGoal}
                            onChange={(event) => setSprintGoal(event.target.value)}
                            placeholder="Sprint goal"
                            rows={3}
                          />
                          <label>Start date
                            <input
                              type="date"
                              value={sprintStartDate}
                              onChange={(event) => setSprintStartDate(event.target.value)}
                            />
                          </label>
                          <label>End date
                            <input
                              type="date"
                              value={sprintEndDate}
                              onChange={(event) => setSprintEndDate(event.target.value)}
                            />
                          </label>
                          <button className="primary-button" type="submit" disabled={scrumBusy}>
                            Save sprint
                          </button>
                          <button className="secondary-button" type="button" onClick={resetSprintForm}>
                            Cancel
                          </button>
                        </form>
                      )}

                      <h3>Sprints</h3>
                      {scrumSprints.length === 0 ? (
                        <div className="empty-state">
                          <Clock size={24}/>
                          <strong>No sprints created yet</strong>
                          <p>Create a sprint to begin planning.</p>
                        </div>
                      ) : (
                        <div className="scrum-sprint-list">
                          {scrumSprints.map((sprint) => (
                            <div className="scrum-sprint-card" key={sprint.id}>
                              <div>
                                <button
                                  className="text-button"
                                  type="button"
                                  onClick={() => setSelectedSprintId(sprint.id)}
                                >
                                  <strong>{sprint.name}</strong>
                                </button>
                                <span className="muted"> {sprint.status}</span>
                                <p className="muted">{sprint.goal || 'No sprint goal'}</p>
                                <p className="muted">
                                  {sprint.startDate || 'No start date'} – {sprint.endDate || 'No end date'}
                                </p>
                                <p className="muted">
                                  {sprint.totalIssueCount} issues · {sprint.completedIssueCount} completed
                                </p>
                              </div>
                              <div className="scrum-sprint-actions">
                                {sprint.status === 'FUTURE' && (
                                  <>
                                    <button className="secondary-button" type="button"
                                      disabled={scrumBusy} onClick={() => editSprint(sprint)}>
                                      <Pencil size={13}/> Edit
                                    </button>
                                    <button className="primary-button" type="button"
                                      disabled={scrumBusy} onClick={() => handleStartSprint(sprint.id)}>
                                      Start
                                    </button>
                                    <button className="text-button" type="button"
                                      disabled={scrumBusy} onClick={() => handleDeleteSprint(sprint.id)}>
                                      <Trash2 size={13}/> Delete
                                    </button>
                                  </>
                                )}
                                {sprint.status === 'ACTIVE' && (
                                  <button className="primary-button" type="button"
                                    disabled={scrumBusy} onClick={() => handleCompleteSprint(sprint.id)}>
                                    <CheckCircle2 size={14}/> Complete sprint
                                  </button>
                                )}
                              </div>
                            </div>
                          ))}
                        </div>
                      )}

                      <div className="scrum-columns">
                        <section className="scrum-column">
                          <h3>Sprint work ({sprintIssues.length})</h3>
                          {selectedSprintId === null ? (
                            <p className="muted">Select a sprint to view its issues.</p>
                          ) : sprintIssues.length === 0 ? (
                            <p className="muted">No issues assigned to this sprint.</p>
                          ) : (
                            sprintIssues.map((issue) => (
                              <div className="scrum-issue-card" key={issue.id}>
                                <div>
                                  <strong>{issue.issueKey}</strong>
                                  <p>{issue.summary}</p>
                                  <span className="muted">
                                    {issue.issueType} · {issue.status} · {issue.priority}
                                    {issue.storyPoints !== null ? ` · ${issue.storyPoints} points` : ''}
                                  </span>
                                </div>
                                <button className="text-button" type="button"
                                  disabled={scrumBusy || scrumSprints.find((s) => s.id === selectedSprintId)?.status === 'COMPLETED'}
                                  onClick={() => handleRemoveIssueFromSprint(issue.id)}>
                                  <ArrowRight size={14}/> Backlog
                                </button>
                              </div>
                            ))
                          )}
                        </section>

                        <section className="scrum-column">
                          <h3>Backlog ({backlogIssues.length})</h3>
                          {backlogIssues.length === 0 ? (
                            <p className="muted">No unassigned backlog issues.</p>
                          ) : (
                            backlogIssues.map((issue) => (
                              <div className="scrum-issue-card" key={issue.id}>
                                <div>
                                  <strong>{issue.issueKey}</strong>
                                  <p>{issue.summary}</p>
                                  <span className="muted">
                                    {issue.issueType} · {issue.status} · {issue.priority}
                                    {issue.storyPoints !== null ? ` · ${issue.storyPoints} points` : ''}
                                  </span>
                                </div>
                                <button className="text-button" type="button"
                                  disabled={
                                    scrumBusy ||
                                    selectedSprintId === null ||
                                    scrumSprints.find((s) => s.id === selectedSprintId)?.status === 'COMPLETED'
                                  }
                                  onClick={() => handleAddIssueToSprint(issue.id)}>
                                  <Plus size={14}/> Add
                                </button>
                              </div>
                            ))
                          )}
                        </section>
                      </div>

                      <section className="sprint-report-section">
                        <div className="panel-heading">
                          <div>
                            <h2>Sprint report</h2>
                            <p className="muted">
                              Delivery performance, commitment tracking and sprint scope history.
                            </p>
                          </div>
                        </div>

                        {selectedSprintId === null ? (
                          <p className="muted">Select a sprint to view its report.</p>
                        ) : reportLoading ? (
                          <div className="empty-state">
                            <RefreshCw size={20} className="spin"/>
                            <p>Loading sprint report...</p>
                          </div>
                        ) : reportError ? (
                          <div className="error-message">{reportError}</div>
                        ) : sprintReport ? (
                          <>
                            {!sprintReport.committedBaselineAvailable && (
                              <div className="sprint-report-warning">
                                <strong>Historical baseline unavailable</strong>
                                <p>
                                  This sprint does not have a recorded commitment snapshot.
                                  Its original committed scope and completion percentage cannot
                                  be reconstructed accurately.
                                </p>
                              </div>
                            )}

                            <div className="sprint-report-metrics">
                              <div className="stat-card">
                                <div className="stat-top"><span>Committed issues</span></div>
                                <div className="stat-number">{sprintReport.committedIssueCount}</div>
                                <div className="stat-foot">
                                  {sprintReport.committedStoryPoints} story points
                                </div>
                              </div>

                              <div className="stat-card">
                                <div className="stat-top"><span>Completed issues</span></div>
                                <div className="stat-number">{sprintReport.completedIssueCount}</div>
                                <div className="stat-foot">
                                  {sprintReport.completedStoryPoints} story points
                                </div>
                              </div>

                              <div className="stat-card">
                                <div className="stat-top"><span>Completion</span></div>
                                <div className="stat-number">
                                  {sprintReport.completionPercentage === null
                                    ? 'N/A'
                                    : `${sprintReport.completionPercentage.toFixed(1)}%`}
                                </div>
                                <div className="stat-foot">Against recorded commitment</div>
                              </div>

                              <div className="stat-card">
                                <div className="stat-top"><span>Carried over</span></div>
                                <div className="stat-number">{sprintReport.carriedOverIssueCount}</div>
                                <div className="stat-foot">
                                  {sprintReport.carriedOverStoryPoints} story points
                                </div>
                              </div>
                            </div>

                            <div className="sprint-report-progress">
                              <div className="sprint-report-progress-heading">
                                <div>
                                  <h3>Sprint progress</h3>
                                  <p className="muted">
                                    Completed work against the original sprint commitment.
                                  </p>
                                </div>
                                <strong>
                                  {sprintReport.completionPercentage === null
                                    ? 'N/A'
                                    : `${sprintReport.completionPercentage.toFixed(1)}%`}
                                </strong>
                              </div>

                              {sprintReport.committedBaselineAvailable ? (
                                <>
                                  <div className="sprint-report-progress-track">
                                    <div
                                      className="sprint-report-progress-fill"
                                      style={{
                                        width: `${Math.max(
                                          0,
                                          Math.min(
                                            100,
                                            sprintReport.completionPercentage ?? 0
                                          )
                                        )}%`
                                      }}
                                    />
                                  </div>

                                  <div className="sprint-report-progress-details">
                                    <span>
                                      {sprintReport.completedStoryPoints} of{' '}
                                      {sprintReport.committedStoryPoints} story points completed
                                    </span>
                                    <span>
                                      {Math.max(
                                        0,
                                        sprintReport.committedIssueCount -
                                          sprintReport.completedIssueCount
                                      )} remaining committed issues
                                    </span>
                                  </div>
                                </>
                              ) : (
                                <p className="muted">
                                  Progress cannot be calculated because the original
                                  commitment baseline was not recorded.
                                </p>
                              )}
                            </div>

                            <SprintTrendCharts
                              progress={sprintReport.dailyProgress ?? []}
                            />

                            <div className="sprint-report-scope">
                              <h3>Scope changes</h3>
                              <div className="sprint-report-scope-grid">
                                <div>
                                  <strong>{sprintReport.addedIssueCount}</strong>
                                  <span>Added</span>
                                </div>
                                <div>
                                  <strong>{sprintReport.removedIssueCount}</strong>
                                  <span>Removed</span>
                                </div>
                                <div>
                                  <strong>{sprintReport.movedOutIssueCount}</strong>
                                  <span>Moved out</span>
                                </div>
                              </div>
                            </div>

                            <div className="sprint-report-lists">
                              <section className="sprint-report-list">
                                <h3>Committed scope ({sprintReport.committedIssues.length})</h3>
                                {sprintReport.committedIssues.length === 0 ? (
                                  <p className="muted">No committed baseline issues recorded.</p>
                                ) : (
                                  sprintReport.committedIssues.map((issue, index) => (
                                    <div className="scrum-issue-card" key={`${issue.issueKey}-${index}`}>
                                      <div>
                                        <strong>{issue.issueKey}</strong>
                                        <p>{issue.summary}</p>
                                        <span className="muted">
                                          {issue.issueType} · {issue.status} · {issue.priority}
                                          {issue.storyPoints !== null
                                            ? ` · ${issue.storyPoints} points`
                                            : ''}
                                        </span>
                                      </div>
                                    </div>
                                  ))
                                )}
                              </section>

                              <section className="sprint-report-list">
                                <h3>Completed scope ({sprintReport.completedIssues.length})</h3>
                                {sprintReport.completedIssues.length === 0 ? (
                                  <p className="muted">No completed snapshot issues recorded.</p>
                                ) : (
                                  sprintReport.completedIssues.map((issue, index) => (
                                    <div className="scrum-issue-card" key={`${issue.issueKey}-${index}`}>
                                      <div>
                                        <strong>{issue.issueKey}</strong>
                                        <p>{issue.summary}</p>
                                        <span className="muted">
                                          {issue.issueType} · {issue.status}
                                          {issue.storyPoints !== null
                                            ? ` · ${issue.storyPoints} points`
                                            : ''}
                                        </span>
                                      </div>
                                    </div>
                                  ))
                                )}
                              </section>
                            </div>

                            <div className="sprint-report-history">
                              <h3>Scope change history ({sprintReport.scopeChanges.length})</h3>
                              {sprintReport.scopeChanges.length === 0 ? (
                                <p className="muted">No recorded scope changes.</p>
                              ) : (
                                sprintReport.scopeChanges.map((event) => (
                                  <div className="sprint-report-event" key={event.id}>
                                    <div>
                                      <strong>{event.eventType.replaceAll('_', ' ')}</strong>
                                      <p>{event.issueKey} — {event.summary}</p>
                                      <span className="muted">
                                        {event.issueStatus}
                                        {event.storyPoints !== null
                                          ? ` · ${event.storyPoints} points`
                                          : ''}
                                      </span>
                                    </div>
                                    <span className="muted">
                                      {new Date(event.eventAt).toLocaleString()}
                                    </span>
                                  </div>
                                ))
                              )}
                            </div>

                            <div className="sprint-report-history">
                              <h3>Carried-over issues ({sprintReport.carriedOverIssues.length})</h3>
                              {sprintReport.carriedOverIssues.length === 0 ? (
                                <p className="muted">No carried-over issues recorded.</p>
                              ) : (
                                sprintReport.carriedOverIssues.map((event) => (
                                  <div className="sprint-report-event" key={event.id}>
                                    <div>
                                      <strong>{event.issueKey} — {event.summary}</strong>
                                      <p className="muted">
                                        {event.issueStatus}
                                        {event.storyPoints !== null
                                          ? ` · ${event.storyPoints} points`
                                          : ''}
                                      </p>
                                    </div>
                                    <span className="muted">
                                      {new Date(event.eventAt).toLocaleString()}
                                    </span>
                                  </div>
                                ))
                              )}
                            </div>
                          </>
                        ) : (
                          <p className="muted">No sprint report available.</p>
                        )}
                      </section>
                    </>
                  )}
                </section>
              ) : activeView === 'workflow' ? (
                <section className="panel data-panel">
                  <div className="panel-heading">
                    <div>
                      <h2><GitBranch size={20}/> Workflow settings</h2>
                      <p className="muted">
                        Configure project statuses and the transitions available to your team.
                      </p>
                    </div>
                  </div>

                  {!selectedProjectId ? (
                    <div className="empty-state">
                      <FolderKanban size={25}/>
                      <strong>Select a project first</strong>
                      <p>Choose a project to manage its workflow.</p>
                    </div>
                  ) : workflowLoading ? (
                    <div className="empty-state">
                      <strong>Loading project workflow...</strong>
                    </div>
                  ) : workflowError ? (
                    <div className="form-alert error" role="alert">{workflowError}</div>
                  ) : workflowConfiguration ? (
                    <WorkflowSettings
                      workspaceId={workspaceId!}
                      projectId={selectedProjectId}
                      configuration={workflowConfiguration}
                      canManage={workflowCanManage}
                      onSaved={refreshWorkflowConfiguration}
                    />
                  ) : (
                    <div className="empty-state">
                      <strong>Workflow configuration is not available.</strong>
                    </div>
                  )}
                </section>
              ) : activeView === 'kanban' ? (
                <section className="panel data-panel">
                  <div className="panel-heading">
                    <div>
                      <h2><KanbanSquare size={20}/> Kanban board</h2>
                      <p className="muted">
                        Visualize project work and move issues through your workflow.
                      </p>
                    </div>
                    <span className="project-key">{issues.length} issues</span>
                  </div>

                  {!selectedProjectId ? (
                    <div className="empty-state">
                      <FolderKanban size={25}/>
                      <strong>Select a project first</strong>
                      <p>Choose a project to view its Kanban board.</p>
                    </div>
                  ) : workflowLoading ? (
                    <div className="empty-state">
                      <strong>Loading project workflow...</strong>
                    </div>
                  ) : workflowError ? (
                    <div className="form-alert error" role="alert">{workflowError}</div>
                  ) : (
                    <KanbanBoard
                      workspaceId={workspaceId!}
                      projectId={selectedProjectId}
                      currentUserId={user.userId}
                      issues={issues}
                      statuses={workflowConfiguration?.statuses ?? []}
                      members={kanbanMembers}
                      settings={kanbanSettings}
                      canManageSettings={kanbanCanManageSettings}
                      settingsLoading={kanbanSettingsLoading}
                      settingsError={kanbanSettingsError}
                      onSaveSettings={handleSaveKanbanSettings}
                      onSavePreference={handleSaveKanbanPreference}
                      onIssueClick={loadIssueDetails}
                      onStatusChange={handleKanbanStatusChange}
                    />
                  )}
                </section>
              ) : (
                <>
              <div className="section-heading">
                <div><h2>Workspace overview</h2><p className="muted">Your current project snapshot.</p></div>
                <button className="text-button" onClick={() => { setLoadingData(true); api.listProjects(workspace.workspaceId).then(setProjects).catch((e: Error) => setError(e.message)).finally(() => setLoadingData(false)); }}><RefreshCw size={13}/> Refresh</button>
              </div>

              <div className="stat-grid">
                <div className="stat-card"><div className="stat-top"><span>Projects</span><FolderKanban size={18}/></div><div className="stat-number">{projects.length}</div><div className="stat-foot">Projects in this workspace</div></div>
                <div className="stat-card"><div className="stat-top"><span>Open issues</span><ListTodo size={18}/></div><div className="stat-number">{openCount}</div><div className="stat-foot">Work items to move forward</div></div>
                <div className="stat-card"><div className="stat-top"><span>Completed</span><CheckCircle2 size={18}/></div><div className="stat-number">{issues.filter((issue) => ['DONE', 'CLOSED'].includes(issue.status)).length}</div><div className="stat-foot">Completed work items</div></div>
                <div className="stat-card"><div className="stat-top"><span>Workspace role</span><ShieldCheck size={18}/></div><div className="stat-number stat-role">{workspace.role}</div><div className="stat-foot">Your current access level</div></div>
              </div>

              <section className="panel data-panel" id="projects-section">
                <div className="panel-heading"><div><h2>Projects</h2><p className="muted">Choose a project to view its issues.</p></div><button className="text-button" onClick={() => setShowProjectForm(true)}><Plus size={14}/> New project</button></div>

                {loadingData ? (
                  <div className="empty-state"><RefreshCw size={20} className="spin"/><p>Loading projects...</p></div>
                ) : projects.length === 0 ? (
                  <div className="empty-state"><FolderKanban size={27}/><strong>Your first project starts here</strong><p>Create a project to organize tasks, bugs and team work.</p><button className="primary-button" onClick={() => setShowProjectForm(true)}><Plus size={15}/> Create your first project</button></div>
                ) : (
                  <div className="project-list">
                    {projects.map((project) => (
                      <button key={project.id} className={`project-item ${selectedProjectId === project.id ? 'selected' : ''}`} onClick={() => setSelectedProjectId(project.id)}>
                        <div className="project-icon"><FolderKanban size={18}/></div>
                        <div className="project-copy"><strong>{project.name}</strong><small>{project.description || 'No description added'}</small></div>
                        <span className="project-key">{project.projectKey}</span>
                        <ArrowRight size={15}/>
                      </button>
                    ))}
                  </div>
                )}
              </section>

              <section className="panel data-panel" id="issues-section">
                <div className="panel-heading">
                  <div>
                    <h2>
                      Issues {selectedProject ? (
                        <span className="inline-key">{selectedProject.projectKey}</span>
                      ) : null}
                    </h2>
                    <p className="muted">
                      {selectedProject
                        ? `Work items in ${selectedProject.name}.`
                        : 'Select a project to see its issues.'}
                    </p>
                  </div>

                  <button
                    className="primary-button"
                    disabled={!selectedProjectId}
                    onClick={() => {
                      setShowIssueForm(true);
                      setError('');
                    }}
                  >
                    <Plus size={15}/> Create issue
                  </button>
                </div>

                {selectedProjectId && issues.length > 0 && (
                  <div className="issue-search-bar">
                    <Search size={17}/>
                    <input
                      id="issue-search"
                      type="search"
                      value={issueSearch}
                      onChange={(event) => setIssueSearch(event.target.value)}
                      placeholder="Search by issue key, summary, description, type, priority or status..."
                      aria-label="Search issues"
                    />

                    {issueSearch && (
                      <button
                        type="button"
                        className="text-button"
                        onClick={() => setIssueSearch('')}
                      >
                        Clear
                      </button>
                    )}

                    <span className="issue-search-count">
                      {filteredIssues.length} of {issues.length}
                    </span>
                  </div>
                )}

                {selectedProjectId && issues.length > 0 ? (
                  filteredIssues.length > 0 ? (
                    <div className="issue-table-wrap">
                      <table className="issue-table">
                        <thead>
                          <tr>
                            <th>Issue</th>
                            <th>Summary</th>
                            <th>Type</th>
                            <th>Priority</th>
                            <th>Status</th>
                          </tr>
                        </thead>

                        <tbody>
                          {filteredIssues.map((issue) => (
                            <tr
                              key={issue.id}
                              className="issue-row"
                              onClick={() => loadIssueDetails(issue)}
                              tabIndex={0}
                              role="button"
                              aria-label={`Open ${issue.issueKey}: ${issue.summary}`}
                              onKeyDown={(event) => {
                                if (event.key === 'Enter' || event.key === ' ') {
                                  event.preventDefault();
                                  loadIssueDetails(issue);
                                }
                              }}
                            >
                              <td>
                                <span className="issue-key">{issue.issueKey}</span>
                              </td>

                              <td>
                                <strong>{issue.summary}</strong>
                              </td>

                              <td>
                                <span className="type-cell">
                                  {issue.issueType === 'BUG'
                                    ? <Bug size={14}/>
                                    : <ListTodo size={14}/>}
                                  {issue.issueType}
                                </span>
                              </td>

                              <td>
                                <span className={`priority priority-${issue.priority.toLowerCase()}`}>
                                  {issue.priority}
                                </span>
                              </td>

                              <td>
                                <span className={`status status-${issue.status.toLowerCase().replace(/[^a-z0-9]+/g, '-')}`}>
                                  {issue.status.replace(/_/g, ' ')}
                                </span>
                              </td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                  ) : (
                    <div className="empty-state">
                      <Search size={27}/>
                      <strong>No matching issues found</strong>
                      <p>Try another issue key, summary, type, priority or status.</p>
                      <button
                        className="secondary-button"
                        onClick={() => setIssueSearch('')}
                      >
                        Clear search
                      </button>
                    </div>
                  )
                ) : (
                  <div className="empty-state">
                    <ListTodo size={27}/>
                    <strong>{selectedProjectId ? 'No issues yet' : 'Select a project first'}</strong>
                    <p>
                      {selectedProjectId
                        ? 'Add a task, bug or story to get the work moving.'
                        : 'Choose a project above to view and create issues.'}
                    </p>

                    {selectedProjectId && (
                      <button
                        className="primary-button"
                        onClick={() => setShowIssueForm(true)}
                      >
                        <Plus size={15}/> Create first issue
                      </button>
                    )}
                  </div>
                )}
              </section>
                </>
              )}

            </>
          )}

          <footer className="page-footer">Vyuh · Work management, built step by step <span>Issue management milestone</span></footer>
        </section>
      </main>

      {showProjectForm && (
        <div className="modal-backdrop" role="presentation" onMouseDown={(e) => { if (e.target === e.currentTarget) setShowProjectForm(false); }}>
          <section className="modal-card" role="dialog" aria-modal="true" aria-labelledby="project-modal-title">
            <div className="modal-heading"><div><div className="eyebrow">PROJECT SETUP</div><h2 id="project-modal-title">Create a project</h2><p className="muted">Give your team a place to organize work.</p></div><button className="icon-button" onClick={() => setShowProjectForm(false)} aria-label="Close"><X size={18}/></button></div>

            <form className="modal-form" onSubmit={handleCreateProject}>
              <label>Project name<input value={projectName} onChange={(e) => updateProjectName(e.target.value)} placeholder="e.g. Website redesign" required maxLength={120}/></label>
              <label>Project key<input value={projectKey} onChange={(e) => setProjectKey(e.target.value.toUpperCase().replace(/[^A-Z0-9]/g, ''))} placeholder="e.g. WEB" required maxLength={10}/><small>Issue keys will look like {projectKey || 'WEB'}-1, {projectKey || 'WEB'}-2, and so on.</small></label>
              <label>Description <span className="optional-label">Optional</span><textarea value={projectDescription} onChange={(e) => setProjectDescription(e.target.value)} placeholder="What is this project about?" rows={3}/></label>
              <div className="modal-actions"><button type="button" className="secondary-button" onClick={() => setShowProjectForm(false)}>Cancel</button><button className="primary-button" type="submit" disabled={busy || !workspaceId}>{busy ? 'Creating...' : 'Create project'} <ArrowRight size={15}/></button></div>
            </form>
          </section>
        </div>
      )}

      {showIssueForm && (
        <div className="modal-backdrop" role="presentation" onMouseDown={(e) => { if (e.target === e.currentTarget) setShowIssueForm(false); }}>
          <section className="modal-card" role="dialog" aria-modal="true" aria-labelledby="issue-modal-title">
            <div className="modal-heading"><div><div className="eyebrow">NEW WORK ITEM</div><h2 id="issue-modal-title">Create an issue</h2><p className="muted">Add a clear task for your project.</p></div><button className="icon-button" onClick={() => setShowIssueForm(false)} aria-label="Close"><X size={18}/></button></div>

            <form className="modal-form" onSubmit={handleCreateIssue}>
              <label>Summary<input value={summary} onChange={(e) => setSummary(e.target.value)} placeholder="What needs to be done?" required maxLength={255}/></label>
              <label>Description <span className="optional-label">Optional</span><textarea value={description} onChange={(e) => setDescription(e.target.value)} placeholder="Add details, context or acceptance criteria..." rows={4} maxLength={10000}/></label>
              <div className="form-two-col">
                <label>
                  Issue type
                  <select
                    value={issueType}
                    onChange={(e) => {
                      const nextType = e.target.value as Issue['issueType'];
                      setIssueType(nextType);
                      setEpicId(null);
                      setParentIssueId(null);
                    }}
                  >
                    <option value="EPIC">Epic</option>
                    <option value="STORY">Story</option>
                    <option value="TASK">Task</option>
                    <option value="BUG">Bug</option>
                    <option value="SUB_TASK">Sub-task</option>
                  </select>
                </label>

                <label>
                  Priority
                  <select
                    value={priority}
                    onChange={(e) => setPriority(e.target.value as Issue['priority'])}
                  >
                    <option value="LOW">Low</option>
                    <option value="MEDIUM">Medium</option>
                    <option value="HIGH">High</option>
                    <option value="CRITICAL">Critical</option>
                  </select>
                </label>
              </div>

              {issueType === 'SUB_TASK' ? (
                <label>
                  Parent issue
                  <select
                    value={parentIssueId ?? ''}
                    onChange={(e) =>
                      setParentIssueId(e.target.value ? Number(e.target.value) : null)
                    }
                    required
                  >
                    <option value="">Select parent issue</option>
                    {issues
                      .filter(
                        (item) =>
                          item.projectId === selectedProjectId &&
                          ['STORY', 'TASK', 'BUG'].includes(item.issueType)
                      )
                      .map((item) => (
                        <option key={item.id} value={item.id}>
                          {item.issueKey} — {item.summary}
                        </option>
                      ))}
                  </select>
                </label>
              ) : issueType !== 'EPIC' ? (
                <label>
                  Epic <span className="optional-label">Optional</span>
                  <select
                    value={epicId ?? ''}
                    onChange={(e) =>
                      setEpicId(e.target.value ? Number(e.target.value) : null)
                    }
                  >
                    <option value="">No epic</option>
                    {issues
                      .filter(
                        (item) =>
                          item.projectId === selectedProjectId && item.issueType === 'EPIC'
                      )
                      .map((item) => (
                        <option key={item.id} value={item.id}>
                          {item.issueKey} — {item.summary}
                        </option>
                      ))}
                  </select>
                </label>
              ) : null}

              {issueType !== 'EPIC' && (
                <div className="form-two-col">
                  <label>
                    Story points <span className="optional-label">Optional</span>
                    <input
                      type="number"
                      min="0"
                      max="9999.99"
                      step="0.01"
                      value={storyPoints}
                      onChange={(e) => setStoryPoints(e.target.value)}
                      placeholder="e.g. 3"
                    />
                  </label>

                  <label>
                    Backlog rank <span className="optional-label">Optional</span>
                    <input
                      value={backlogRank}
                      onChange={(e) => setBacklogRank(e.target.value)}
                      maxLength={100}
                      placeholder="e.g. 100"
                    />
                  </label>
                </div>
              )}

              <label>
                Acceptance criteria <span className="optional-label">Optional</span>
                <textarea
                  value={acceptanceCriteria}
                  onChange={(e) => setAcceptanceCriteria(e.target.value)}
                  placeholder="Define the conditions for completing this work..."
                  rows={3}
                  maxLength={10000}
                />
              </label>

              <div className="modal-actions"><button type="button" className="secondary-button" onClick={() => setShowIssueForm(false)}>Cancel</button><button className="primary-button" type="submit" disabled={busy || !selectedProjectId}>{busy ? 'Creating...' : 'Create issue'} <ArrowRight size={15}/></button></div>
            </form>
          </section>
        </div>
      )}

      {selectedIssue && (
        <div className="modal-backdrop issue-detail-backdrop" role="presentation" onMouseDown={(e) => { if (e.target === e.currentTarget) closeIssueDetails(); }}>
          <section className="modal-card issue-detail-card" role="dialog" aria-modal="true" aria-labelledby="issue-detail-title">
            <div className="modal-heading">
              <div>
                <div className="eyebrow">ISSUE DETAILS · {selectedIssue.issueKey}</div>
                <h2 id="issue-detail-title">{selectedIssue.summary}</h2>
                <p className="muted">Created {formatDate(selectedIssue.createdAt)}</p>
              </div>
              <button className="icon-button" onClick={closeIssueDetails} aria-label="Close issue details"><X size={18}/></button>
            </div>

            <div className="issue-detail-meta">
              <div>
                <span>Type</span>
                <strong>{selectedIssue.issueType}</strong>
              </div>

              <div>
                <span>Priority</span>
                <strong className={`priority priority-${selectedIssue.priority.toLowerCase()}`}>
                  {selectedIssue.priority}
                </strong>
              </div>

              <div>
                <span>Status</span>
                <strong>{issueWorkflowConfiguration?.statuses.find(
                  (status) => status.statusKey === selectedIssue.status
                )?.name ?? selectedIssue.status.replace(/_/g, ' ')}</strong>
              </div>

              <div>
                <span>Assignee</span>
                <select
                  className="detail-control"
                  value={selectedIssue.assigneeId ?? ''}
                  onChange={(e) =>
                    handleAssigneeChange(e.target.value === '' ? null : Number(e.target.value))
                  }
                  disabled={detailBusy || detailLoading}
                  aria-label="Assign issue to workspace member"
                >
                  <option value="">Unassigned</option>
                  {members.map((member) => (
                    <option key={member.userId} value={member.userId}>
                      {member.fullName}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            <section className="workflow-issue-approvals">
              <div className="detail-section-heading">
                <h3><GitBranch size={16} /> Workflow actions and approvals</h3>
              </div>
              <div className="workflow-issue-actions">
                {availableIssueTransitions.map((transition) => (
                  <button
                    className="secondary-button"
                    type="button"
                    key={transition.id}
                    onClick={() => handleWorkflowTransition(transition.id)}
                    disabled={detailBusy || detailLoading}
                  >
                    {transition.name}
                    {transition.rules?.approvalStages?.length
                      ? ` · Request approval (${transition.rules.approvalStages.length} stage${transition.rules.approvalStages.length === 1 ? '' : 's'})`
                      : ''}
                  </button>
                ))}
                {issueWorkflowConfiguration && availableIssueTransitions.length === 0 && (
                  <span className="muted">No transitions are currently available for your role and this issue status.</span>
                )}
              </div>
              {detailError && (
                <div className="form-alert error" role="alert">{detailError}</div>
              )}

              {workflowApprovalRuns.length > 0 && (
                <div className="workflow-approval-history">
                  {workflowApprovalRuns.map((run) => (
                    <article className="workflow-approval-run" key={run.id}>
                      <div className="workflow-approval-run-heading">
                        <strong>{run.transitionName}</strong>
                        <span className={`workflow-approval-state state-${run.status.toLowerCase()}`}>
                          {run.status}
                        </span>
                      </div>
                      <small className="muted">
                        Requested by {run.requesterName} · {formatDate(run.createdAt)}
                      </small>
                      <div className="workflow-approval-steps">
                        {run.steps.map((step) => (
                          <div className="workflow-approval-history-step" key={step.id}>
                            <div>
                              <strong>{step.stageOrder}. {step.stageName}</strong>
                              <span className="muted">
                                {step.approverName
                                  ? `Assigned to ${step.approverName}`
                                  : `Assigned to ${step.approverRole ?? 'workspace member'}`}
                                {' · '}{step.status.replace(/_/g, ' ')}
                              </span>
                              {step.actedByName && (
                                <span className="muted">
                                  {step.status === 'APPROVED' ? 'Approved' : 'Rejected'} by {step.actedByName}
                                  {step.actedAt ? ` · ${formatDate(step.actedAt)}` : ''}
                                </span>
                              )}
                              {step.comment && <p>{step.comment}</p>}
                            </div>
                            {step.canCurrentUserAct && (
                              <div className="workflow-approval-actions">
                                <button
                                  className="primary-button"
                                  type="button"
                                  disabled={detailBusy}
                                  onClick={() => handleWorkflowApprovalAction(run.id, 'approve')}
                                >
                                  Approve
                                </button>
                                <button
                                  className="secondary-button"
                                  type="button"
                                  disabled={detailBusy}
                                  onClick={() => handleWorkflowApprovalAction(run.id, 'reject')}
                                >
                                  Reject
                                </button>
                              </div>
                            )}
                          </div>
                        ))}
                      </div>
                    </article>
                  ))}
                  {workflowApprovalRuns.some((run) => run.status === 'PENDING') && (
                    <label className="workflow-approval-comment">
                      Approval comment
                      <textarea
                        rows={2}
                        maxLength={2000}
                        value={workflowApprovalComment}
                        onChange={(event) => setWorkflowApprovalComment(event.target.value)}
                        placeholder="Optional for approval; required for rejection."
                        disabled={detailBusy}
                      />
                    </label>
                  )}
                </div>
              )}
            </section>

            <div className="issue-detail-description">
              <h3>Description</h3>
              <p>{selectedIssue.description?.trim() || 'No description has been added to this issue.'}</p>
            </div>

            <div className="issue-detail-description">
              <h3>Agile Details</h3>

              {selectedIssue.issueType !== 'EPIC' && (
                <>
                  {selectedIssue.issueType === 'SUB_TASK' ? (
                    <label>
                      Parent issue
                      <select
                        className="detail-control"
                        value={selectedIssue.parentIssueId ?? ''}
                        onChange={(e) =>
                          setSelectedIssue((current) =>
                            current
                              ? {
                                  ...current,
                                  parentIssueId: e.target.value
                                    ? Number(e.target.value)
                                    : null
                                }
                              : current
                          )
                        }
                        disabled={detailBusy || detailLoading}
                      >
                        <option value="">Select parent issue</option>
                        {issues
                          .filter(
                            (item) =>
                              item.projectId === selectedProjectId &&
                              ['STORY', 'TASK', 'BUG'].includes(item.issueType)
                          )
                          .map((item) => (
                            <option key={item.id} value={item.id}>
                              {item.issueKey} — {item.summary}
                            </option>
                          ))}
                      </select>
                    </label>
                  ) : (
                    <label>
                      Epic
                      <select
                        className="detail-control"
                        value={selectedIssue.epicId ?? ''}
                        onChange={(e) =>
                          setSelectedIssue((current) =>
                            current
                              ? {
                                  ...current,
                                  epicId: e.target.value ? Number(e.target.value) : null
                                }
                              : current
                          )
                        }
                        disabled={detailBusy || detailLoading}
                      >
                        <option value="">No epic</option>
                        {issues
                          .filter(
                            (item) =>
                              item.projectId === selectedProjectId &&
                              item.issueType === 'EPIC' &&
                              item.id !== selectedIssue.id
                          )
                          .map((item) => (
                            <option key={item.id} value={item.id}>
                              {item.issueKey} — {item.summary}
                            </option>
                          ))}
                      </select>
                    </label>
                  )}

                  <label>
                    Story points
                    <input
                      className="detail-control"
                      type="number"
                      min="0"
                      max="9999.99"
                      step="0.01"
                      value={selectedIssue.storyPoints ?? ''}
                      onChange={(e) =>
                        setSelectedIssue((current) =>
                          current
                            ? {
                                ...current,
                                storyPoints: e.target.value
                                  ? Number(e.target.value)
                                  : null
                              }
                            : current
                        )
                      }
                      disabled={detailBusy || detailLoading}
                    />
                  </label>

                  <label>
                    Backlog rank
                    <input
                      className="detail-control"
                      maxLength={100}
                      value={selectedIssue.backlogRank ?? ''}
                      onChange={(e) =>
                        setSelectedIssue((current) =>
                          current
                            ? { ...current, backlogRank: e.target.value || null }
                            : current
                        )
                      }
                      disabled={detailBusy || detailLoading}
                    />
                  </label>

                  <label>
                    Acceptance criteria
                    <textarea
                      className="detail-control"
                      rows={4}
                      maxLength={10000}
                      value={selectedIssue.acceptanceCriteria ?? ''}
                      onChange={(e) =>
                        setSelectedIssue((current) =>
                          current
                            ? {
                                ...current,
                                acceptanceCriteria: e.target.value || null
                              }
                            : current
                        )
                      }
                      disabled={detailBusy || detailLoading}
                      placeholder="Define the conditions that must be satisfied..."
                    />
                  </label>
                </>
              )}

              <button
                type="button"
                className="primary-button"
                onClick={handleSaveAgileDetails}
                disabled={detailBusy || detailLoading}
              >
                {detailBusy ? 'Saving...' : 'Save Agile Details'}
              </button>
            </div>

            {detailLoading ? (
              <div className="empty-state"><RefreshCw size={20} className="spin"/><p>Loading issue details...</p></div>
            ) : (
              <div className="issue-detail-columns">
                <section className="detail-section">
                  <div className="detail-section-heading">
                    <h3><Users size={16}/> Watchers ({issueWatchers.length})</h3>
                    <button className="secondary-button" type="button" onClick={handleToggleIssueWatch}>
                      {issueWatching ? 'Unwatch issue' : 'Watch issue'}
                    </button>
                  </div>

                  <div className="detail-empty">
                    {issueWatchers.length === 0 ? 'No watchers yet.' : issueWatchers.map((watcher) => watcher.fullName).join(', ')}
                  </div>

                  <div className="detail-section-heading"><h3><Paperclip size={16}/> Issue attachments</h3></div>
                  <label className="attachment-upload">
                    Add an issue attachment
                    <input
                      type="file"
                      accept=".png,.jpg,.jpeg,.gif,.webp,.pdf,.xls,.xlsx,.txt,.csv,.json,.xml"
                      onChange={handleIssueAttachmentUpload}
                      disabled={detailBusy}
                    />
                  </label>
                  {issueAttachments.length === 0 ? (
                    <div className="detail-empty">No issue attachments.</div>
                  ) : (
                    <div className="activity-list">
                      {issueAttachments.map((attachment) => (
                        <div className="activity-item" key={attachment.id}>
                          <div className="activity-marker"><Paperclip size={12}/></div>
                          <div>
                            <strong>{attachment.fileName}</strong>
                            <div className="muted">{attachment.uploaderName} · {formatDate(attachment.createdAt)} · {Math.ceil(attachment.fileSize / 1024)} KB</div>
                            <div className="comment-actions">
                              <button type="button" className="text-button" onClick={() => handleDownloadAttachment(attachment, null)}>
                                <Download size={12}/> Download
                              </button>
                              {attachment.uploaderId === user.userId && (
                                <button
                                  type="button"
                                  className="text-button danger-text"
                                  disabled={detailBusy}
                                  onClick={() => handleDeleteAttachment(attachment, null)}
                                >
                                  <Trash2 size={12}/> Delete
                                </button>
                              )}
                            </div>
                          </div>
                        </div>
                      ))}
                    </div>
                  )}

                  <div className="detail-section-heading">
                    <h3><Clock size={16}/> Time tracking ({totalWorkMinutes} min)</h3>
                  </div>

                  <div className="comment-form">
                    <label htmlFor="worklog-minutes">Minutes</label>
                    <input
                      id="worklog-minutes"
                      type="number"
                      min={1}
                      max={1440}
                      value={worklogMinutes}
                      onChange={(e) => setWorklogMinutes(e.target.value)}
                      className="detail-control"
                    />
                    <label htmlFor="worklog-comment">Comment</label>
                    <textarea
                      id="worklog-comment"
                      rows={2}
                      value={worklogComment}
                      onChange={(e) => setWorklogComment(e.target.value)}
                      placeholder="What did you work on?"
                      className="detail-control"
                    />
                    <div className="comment-form-footer">
                      <small>{issueWorklogs.length} entries</small>
                      <button type="button" className="primary-button" onClick={handleCreateWorklog} disabled={detailBusy || !worklogMinutes.trim()}>
                        Add time
                      </button>
                    </div>
                  </div>

                  {issueWorklogs.length === 0 ? (
                    <div className="detail-empty">No work logs yet for this issue.</div>
                  ) : (
                    <div className="activity-list">
                      {issueWorklogs.map((entry) => (
                        <div key={entry.id} className="activity-item">
                          <div className="activity-marker"><Clock size={12} /></div>
                          <div>
                            <strong>{entry.minutesSpent} minutes</strong>
                            <div className="muted">Logged by user #{entry.userId} · {formatDate(entry.createdAt)}</div>
                            {entry.comment && <p>{entry.comment}</p>}
                          </div>
                        </div>
                      ))}
                    </div>
                  )}

                  <div className="detail-section-heading"><h3><MessageSquare size={16}/> Comments ({comments.length})</h3></div>

                  <form className="comment-form" onSubmit={handleCreateComment}>
                    <label htmlFor="new-issue-comment">Add a comment</label>
                    <textarea id="new-issue-comment" value={commentDraft} onChange={(e) => setCommentDraft(e.target.value)} placeholder="Write a comment..." rows={3} maxLength={5000} required/>
                    <div className="comment-form-tools">
                      <label htmlFor="comment-mention-member">Mention a workspace member</label>
                      <select
                        id="comment-mention-member"
                        value=""
                        onChange={(event) => {
                          const userId = Number(event.target.value);
                          const member = members.find((item) => item.userId === userId);
                          if (!member || mentionUserIds.includes(userId)) return;
                          setMentionUserIds((ids) => [...ids, userId]);
                          setCommentDraft((content) =>
                            `${content}${content && !content.endsWith(' ') ? ' ' : ''}@[${member.fullName}] `
                          );
                        }}
                      >
                        <option value="" disabled>Select a member...</option>
                        {members.map((member) => (
                          <option key={member.userId} value={member.userId}>{member.fullName}</option>
                        ))}
                      </select>
                      {mentionUserIds.length > 0 && (
                        <small>Will notify: {members.filter((member) => mentionUserIds.includes(member.userId)).map((member) => member.fullName).join(', ')}</small>
                      )}
                      <label htmlFor="comment-attachment-file">Attach a file to this comment</label>
                      <input
                        id="comment-attachment-file"
                        type="file"
                        accept=".png,.jpg,.jpeg,.gif,.webp,.pdf,.xls,.xlsx,.txt,.csv,.json,.xml"
                        onChange={(event) => setCommentAttachmentFile(event.target.files?.[0] ?? null)}
                        disabled={detailBusy}
                      />
                      {commentAttachmentFile && (
                        <small>{commentAttachmentFile.name} <button type="button" className="text-button" onClick={() => setCommentAttachmentFile(null)}>Remove</button></small>
                      )}
                    </div>
                    <div className="comment-form-footer"><small>{commentDraft.length}/5000</small><button className="primary-button" type="submit" disabled={detailBusy || !commentDraft.trim()}>{detailBusy ? 'Posting...' : 'Add comment'} <ArrowRight size={14}/></button></div>
                  </form>

                  {comments.length === 0 ? (
                    <div className="detail-empty">No comments yet. Start the conversation.</div>
                  ) : (
                    <div className="comment-list">
                      {comments.map((comment) => (
                        <article className="comment-item" key={comment.id}>
                          <div className="comment-avatar">{comment.authorName.charAt(0).toUpperCase()}</div>
                          <div className="comment-body">
                            <div className="comment-heading"><strong>{comment.authorName}</strong><time>{formatDate(comment.createdAt)}</time></div>

                            {editingCommentId === comment.id ? (
                              <form className="comment-edit-form" onSubmit={handleUpdateComment}>
                                <textarea value={editingCommentContent} onChange={(e) => setEditingCommentContent(e.target.value)} rows={3} maxLength={5000} required/>
                                <div className="comment-actions"><button type="button" className="secondary-button" onClick={() => { setEditingCommentId(null); setEditingCommentContent(''); }}>Cancel</button><button type="submit" className="primary-button" disabled={detailBusy || !editingCommentContent.trim()}>Save changes</button></div>
                              </form>
                            ) : (
                              <>
                                <p className="comment-content">{comment.content}</p>
                                {(comment.attachments ?? []).length > 0 && (
                                  <div className="comment-attachments">
                                    {(comment.attachments ?? []).map((attachment) => (
                                      <div className="comment-attachment" key={attachment.id}>
                                        <Paperclip size={13}/>
                                        <span>{attachment.fileName}</span>
                                        <button type="button" className="text-button" onClick={() => handleDownloadAttachment(attachment, comment.id)}>
                                          <Download size={12}/> Download
                                        </button>
                                        {attachment.uploaderId === user.userId && (
                                          <button
                                            type="button"
                                            className="text-button danger-text"
                                            disabled={detailBusy}
                                            onClick={() => handleDeleteAttachment(attachment, comment.id)}
                                          >
                                            <Trash2 size={12}/> Delete
                                          </button>
                                        )}
                                      </div>
                                    ))}
                                  </div>
                                )}
                                {comment.updatedAt !== comment.createdAt && <small className="comment-edited">Edited {formatDate(comment.updatedAt)}</small>}
                                {comment.userId === user.userId && (
                                  <div className="comment-actions">
                                    <button type="button" className="text-button" disabled={detailBusy} onClick={() => startEditingComment(comment)}><Pencil size={12}/> Edit</button>
                                    <button type="button" className="text-button danger-text" disabled={detailBusy} onClick={() => handleDeleteComment(comment.id)}><Trash2 size={12}/> Delete</button>
                                  </div>
                                )}
                              </>
                            )}
                          </div>
                        </article>
                      ))}
                    </div>
                  )}
                </section>

                <section className="detail-section activity-section">
                  <div className="detail-section-heading"><h3><Activity size={16}/> Activity history ({activity.length})</h3></div>

                  {activity.length === 0 ? (
                    <div className="detail-empty">No activity has been recorded yet.</div>
                  ) : (
                    <div className="activity-list">
                      {activity.map((item) => (
                        <article className="activity-item" key={item.id}>
                          <div className="activity-marker">
                            <Clock size={13} />
                          </div>

                          <div className="activity-body">
                            <p>
                              <strong>{item.actorName}</strong> {activityLabel(item)}
                            </p>

                            <time>{formatDate(item.createdAt)}</time>

                            {(
                              item.action === 'ISSUE_FIELD_CHANGED' ||
                              item.action === 'ISSUE_STATUS_CHANGED'
                            ) && (
                              <div className="activity-change">
                                <span>
                                  {activityDisplayValue(item, item.oldValue) ||
                                    (item.fieldName === 'assigneeId' ? 'Unassigned' : '—')}
                                </span>

                                <ArrowRight size={12} />

                                <strong>
                                  {activityDisplayValue(item, item.newValue) ||
                                    (item.fieldName === 'assigneeId' ? 'Unassigned' : '—')}
                                </strong>
                              </div>
                            )}

                            {item.action === 'COMMENT_UPDATED' && item.newValue && (
                              <div className="activity-change">
                                <strong>{item.newValue}</strong>
                              </div>
                            )}

                            {(item.action === 'COMMENT_ADDED' ||
                              item.action === 'COMMENT_DELETED') && (
                              <small className="activity-reference">
                                {item.newValue || item.oldValue || 'Comment activity'}
                              </small>
                            )}
                          </div>
                        </article>
                      ))}
                    </div>
                  )}
                </section>
              </div>
            )}

            <div className="issue-detail-footer">
              <span className="muted">Last updated: {formatDate(selectedIssue.updatedAt)}</span>
              <button type="button" className="secondary-button" onClick={closeIssueDetails}>Close</button>
            </div>
          </section>
        </div>
      )}
    </div>
  );
}

export default App;

