import { useEffect, useMemo, useState } from 'react';
import {
  Bug, Circle, Clock3, GripVertical, ListTodo, Search,
} from 'lucide-react';
import { api, type Issue, type IssueStatus, type WorkspaceMember, type KanbanSettings, type KanbanBoard as Board, type KanbanBoardList, type KanbanBoardRequest, type WorkflowStatus } from '../services/api';

type KanbanBoardProps = {
  workspaceId: number;
  projectId: number;
  currentUserId: number;
  issues: Issue[];
  statuses: WorkflowStatus[];
  members: WorkspaceMember[];
  settings: KanbanSettings | null;
  canManageSettings: boolean;
  settingsLoading: boolean;
  settingsError: string;
  onSaveSettings: (settings: Pick<KanbanSettings, 'wipOpen' | 'wipInProgress' | 'wipInReview' | 'wipDone'>) => Promise<KanbanSettings>;
  onSavePreference: (mode: KanbanSettings['swimlaneMode']) => Promise<KanbanSettings>;
  onIssueClick: (issue: Issue) => void;
  onStatusChange: (issueId: number, boardId: number, statusId: number) => Promise<Issue>;
};

type SwimlaneMode = KanbanSettings['swimlaneMode'];

type LaneGroup = {
  key: string;
  label: string;
  issues: Issue[];
};


const priorityOrder = ['CRITICAL', 'HIGH', 'MEDIUM', 'LOW'];

export default function KanbanBoard({
  workspaceId,
  projectId,
  currentUserId,
  issues,
  statuses,
  members,
  settings,
  canManageSettings,
  settingsLoading,
  settingsError,
  onSaveSettings,
  onSavePreference,
  onIssueClick,
  onStatusChange,
}: KanbanBoardProps) {
  const [boardList, setBoardList] = useState<KanbanBoardList | null>(null);
  const [boardLoading, setBoardLoading] = useState(false);
  const [boardBusy, setBoardBusy] = useState(false);
  const [boardError, setBoardError] = useState('');
  const [newBoardName, setNewBoardName] = useState('');
  const [boardNameDraft, setBoardNameDraft] = useState('');
  const [boardDescriptionDraft, setBoardDescriptionDraft] = useState('');
  const [boardVisibilityDraft, setBoardVisibilityDraft] = useState<Board['visibility']>('PRIVATE');
  const [boardWipPolicyDraft, setBoardWipPolicyDraft] = useState<Board['wipPolicy']>('WARNING');
  const [columnDrafts, setColumnDrafts] = useState<Array<{ statusId: number; title: string }>>([]);
  const [boardWipLimits, setBoardWipLimits] = useState<Record<string, string>>({});
  const [search, setSearch] = useState('');
  const [quickFilter, setQuickFilter] = useState<'ALL' | 'MINE' | 'UNASSIGNED'>('ALL');
  const [priorityFilter, setPriorityFilter] = useState('ALL');
  const [typeFilter, setTypeFilter] = useState('ALL');
  const [assigneeFilter, setAssigneeFilter] = useState('');
  const [sprintFilter, setSprintFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState<string[]>([]);
  const [swimlane, setSwimlane] = useState<SwimlaneMode>('NONE');
  const [wipLimits, setWipLimits] = useState<Record<IssueStatus, string>>({
    OPEN: '',
    IN_PROGRESS: '',
    IN_REVIEW: '',
    DONE: '',
  });
  const [settingsSaving, setSettingsSaving] = useState(false);
  const [preferenceSaving, setPreferenceSaving] = useState(false);
  const [settingsNotice, setSettingsNotice] = useState('');
  const [draggedIssueId, setDraggedIssueId] = useState<number | null>(null);
  const [dragOverStatus, setDragOverStatus] = useState<IssueStatus | null>(null);
  const [busyIssueIds, setBusyIssueIds] = useState<number[]>([]);
  const [moveError, setMoveError] = useState('');
  const selectedBoard = boardList?.boards.find(
    (board) => board.id === boardList.selectedBoardId
  ) ?? null;

  const columns = useMemo(() => {
    if (!selectedBoard) return [];
    return selectedBoard.columns.map((column) => {
      const status = statuses.find((item) => item.id === column.statusId);
      return {
        status: column.statusKey,
        statusId: column.statusId,
        title: column.title,
        description:
          status?.category === 'DONE'
            ? 'Completed work'
            : status?.category === 'IN_PROGRESS'
              ? 'Currently being worked on'
              : 'Workflow status',
      };
    });
  }, [selectedBoard, statuses]);

  async function loadBoards() {
    setBoardLoading(true);
    setBoardError('');
    try {
      setBoardList(await api.listKanbanBoards(workspaceId, projectId));
    } catch (error) {
      setBoardError(error instanceof Error ? error.message : 'Could not load Kanban boards.');
    } finally {
      setBoardLoading(false);
    }
  }

  useEffect(() => {
    void loadBoards();
  }, [workspaceId, projectId]);

  useEffect(() => {
    if (!selectedBoard) return;
    setBoardNameDraft(selectedBoard.name);
    setBoardDescriptionDraft(selectedBoard.description ?? '');
    setBoardVisibilityDraft(selectedBoard.visibility);
    setBoardWipPolicyDraft(selectedBoard.wipPolicy);
    setColumnDrafts(selectedBoard.columns.map(({ statusId, title }) => ({ statusId, title })));
    setBoardWipLimits(Object.fromEntries(
      Object.entries(selectedBoard.wipLimits).map(([key, value]) => [key, String(value)])
    ));
    setSearch(selectedBoard.filters.query ?? '');
    setPriorityFilter(selectedBoard.filters.priorities[0] ?? 'ALL');
    setTypeFilter(selectedBoard.filters.issueTypes[0] ?? 'ALL');
    setAssigneeFilter(
      selectedBoard.filters.assigneeId == null
        ? ''
        : String(selectedBoard.filters.assigneeId)
    );
    setSprintFilter(
      selectedBoard.filters.sprintId == null
        ? ''
        : String(selectedBoard.filters.sprintId)
    );
    setStatusFilter(selectedBoard.filters.statusKeys);
  }, [selectedBoard?.id]);

  async function saveBoard(
    board: Board,
    patch: Partial<KanbanBoardRequest>
  ): Promise<Board> {
    const request: KanbanBoardRequest = {
      name: board.name,
      description: board.description,
      visibility: board.visibility,
      filters: board.filters,
      columns: board.columns.map(({ statusId, title, position }) => ({
        statusId, title, position,
      })),
      wipLimits: board.wipLimits,
      wipPolicy: board.wipPolicy,
      ...patch,
    };
    const saved = await api.updateKanbanBoard(
      workspaceId, projectId, board.id, request
    );
    setBoardList((current) => current && ({
      ...current,
      boards: current.boards.map((item) => item.id === saved.id ? saved : item),
    }));
    return saved;
  }

  async function createBoard() {
    const name = newBoardName.trim();
    if (!name) {
      setBoardError('Enter a name for the new board.');
      return;
    }
    setBoardBusy(true);
    setBoardError('');
    try {
      const board = await api.createKanbanBoard(workspaceId, projectId, {
        name,
        description: null,
        visibility: 'PRIVATE',
        filters: { query: '', statusKeys: [], priorities: [], issueTypes: [], assigneeId: null, sprintId: null },
        columns: statuses.filter((status) => status.active).map((status, position) => ({
          statusId: status.id, title: status.name, position,
        })),
        wipLimits: {},
        wipPolicy: 'WARNING',
      });
      setBoardList(await api.selectKanbanBoard(
        workspaceId, projectId, board.id
      ));
      setNewBoardName('');
    } catch (error) {
      setBoardError(error instanceof Error ? error.message : 'Could not create the board.');
    } finally {
      setBoardBusy(false);
    }
  }

  async function selectBoard(boardId: number) {
    setBoardBusy(true);
    setBoardError('');
    try {
      setBoardList(await api.selectKanbanBoard(workspaceId, projectId, boardId));
    } catch (error) {
      setBoardError(error instanceof Error ? error.message : 'Could not select the board.');
    } finally {
      setBoardBusy(false);
    }
  }

  async function saveBoardConfiguration() {
    if (!selectedBoard) return;
    setBoardBusy(true);
    setBoardError('');
    try {
      const columnsRequest = columnDrafts.map((column, position) => ({
        ...column,
        position,
      }));
      const limits = Object.fromEntries(
        Object.entries(boardWipLimits)
          .filter(([, value]) => value.trim() !== '')
          .map(([key, value]) => [key, Number(value)])
      );
      await saveBoard(selectedBoard, {
        name: boardNameDraft,
        description: boardDescriptionDraft || null,
        visibility: boardVisibilityDraft,
        columns: columnsRequest,
        wipLimits: limits,
        wipPolicy: boardWipPolicyDraft,
      });
    } catch (error) {
      setBoardError(error instanceof Error ? error.message : 'Could not save board configuration.');
    } finally {
      setBoardBusy(false);
    }
  }

  async function saveBoardFilters() {
    if (!selectedBoard) return;
    setBoardBusy(true);
    setBoardError('');
    try {
      await saveBoard(selectedBoard, {
        filters: {
          ...selectedBoard.filters,
          query: search.trim(),
          priorities: priorityFilter === 'ALL' ? [] : [priorityFilter],
          issueTypes: typeFilter === 'ALL' ? [] : [typeFilter],
          statusKeys: statusFilter,
          assigneeId: assigneeFilter ? Number(assigneeFilter) : null,
          sprintId: sprintFilter ? Number(sprintFilter) : null,
        },
      });
    } catch (error) {
      setBoardError(error instanceof Error ? error.message : 'Could not save board filters.');
    } finally {
      setBoardBusy(false);
    }
  }

  async function duplicateBoard() {
    if (!selectedBoard) return;
    const name = `${selectedBoard.name} copy`;
    setBoardBusy(true);
    setBoardError('');
    try {
      const board = await api.duplicateKanbanBoard(
        workspaceId, projectId, selectedBoard.id, name
      );
      setBoardList(await api.selectKanbanBoard(
        workspaceId, projectId, board.id
      ));
    } catch (error) {
      setBoardError(error instanceof Error ? error.message : 'Could not duplicate the board.');
    } finally {
      setBoardBusy(false);
    }
  }

  async function deleteBoard() {
    if (!selectedBoard || !window.confirm(`Delete "${selectedBoard.name}"?`)) return;
    setBoardBusy(true);
    setBoardError('');
    try {
      await api.deleteKanbanBoard(workspaceId, projectId, selectedBoard.id);
      await loadBoards();
    } catch (error) {
      setBoardError(error instanceof Error ? error.message : 'Could not delete the board.');
    } finally {
      setBoardBusy(false);
    }
  }

  useEffect(() => {
    if (!settings) return;

    setSwimlane(settings.swimlaneMode);
    setWipLimits({
      OPEN: settings.wipOpen == null ? '' : String(settings.wipOpen),
      IN_PROGRESS: settings.wipInProgress == null ? '' : String(settings.wipInProgress),
      IN_REVIEW: settings.wipInReview == null ? '' : String(settings.wipInReview),
      DONE: settings.wipDone == null ? '' : String(settings.wipDone),
    });
  }, [settings]);
  const filteredIssues = useMemo(() => {
    const term = search.trim().toLowerCase();

    return issues.filter((issue) => {
      const matchesSearch = !term || [
        issue.issueKey,
        issue.summary,
        issue.description ?? '',
        issue.issueType,
        issue.priority,
        issue.status,
      ].some((value) => value.toLowerCase().includes(term));

      const matchesQuickFilter =
        quickFilter === 'ALL' ||
        (quickFilter === 'MINE' && issue.assigneeId === currentUserId) ||
        (quickFilter === 'UNASSIGNED' && issue.assigneeId === null);

      const matchesPriority =
        priorityFilter === 'ALL' || issue.priority === priorityFilter;

      const matchesType =
        typeFilter === 'ALL' || issue.issueType === typeFilter;
      const matchesSavedStatus =
        statusFilter.length === 0 || statusFilter.includes(issue.status);
      const matchesSavedAssignee =
        !assigneeFilter || issue.assigneeId === Number(assigneeFilter);
      const matchesSavedSprint =
        !sprintFilter || issue.sprintId === Number(sprintFilter);

      return matchesSearch && matchesQuickFilter &&
        matchesPriority && matchesType && matchesSavedStatus &&
        matchesSavedAssignee && matchesSavedSprint;
    });
  }, [
    issues,
    selectedBoard,
    search,
    quickFilter,
    priorityFilter,
    typeFilter,
    currentUserId,
  ]);

  const laneGroups = useMemo<LaneGroup[]>(() => {
    if (swimlane === 'NONE') {
      return [{ key: 'all', label: 'All issues', issues: filteredIssues }];
    }

    if (swimlane === 'ASSIGNEE') {
      const groups: LaneGroup[] = members
        .map((member) => ({
          key: `assignee-${member.userId}`,
          label: member.fullName,
          issues: filteredIssues.filter(
            (issue) => issue.assigneeId === member.userId
          ),
        }))
        .filter((group) => group.issues.length > 0);

      const unknownIssues = filteredIssues.filter(
        (issue) =>
          issue.assigneeId !== null &&
          !members.some((member) => member.userId === issue.assigneeId)
      );

      if (unknownIssues.length > 0) {
        groups.push({
          key: 'unknown-assignee',
          label: 'Other assignees',
          issues: unknownIssues,
        });
      }

      const unassignedIssues = filteredIssues.filter(
        (issue) => issue.assigneeId === null
      );

      if (unassignedIssues.length > 0) {
        groups.push({
          key: 'unassigned',
          label: 'Unassigned',
          issues: unassignedIssues,
        });
      }

      return groups;
    }

    if (swimlane === 'PRIORITY') {
      return priorityOrder
        .map((priority) => ({
          key: `priority-${priority}`,
          label: priority.charAt(0) + priority.slice(1).toLowerCase(),
          issues: filteredIssues.filter(
            (issue) => issue.priority === priority
          ),
        }))
        .filter((group) => group.issues.length > 0);
    }

    const epicGroups = new Map<string, LaneGroup>();

    filteredIssues.forEach((issue) => {
      const epic = issue.epicId !== null
        ? issues.find(
            (candidate) =>
              candidate.id === issue.epicId &&
              candidate.issueType === 'EPIC'
          )
        : undefined;

      const key = epic ? `epic-${epic.id}` : 'no-epic';
      const label = epic
        ? `${epic.issueKey} · ${epic.summary}`
        : 'No Epic';

      if (!epicGroups.has(key)) {
        epicGroups.set(key, { key, label, issues: [] });
      }

      epicGroups.get(key)!.issues.push(issue);
    });

    return Array.from(epicGroups.values()).sort((a, b) => {
      if (a.key === 'no-epic') return 1;
      if (b.key === 'no-epic') return -1;
      return a.label.localeCompare(b.label);
    });
  }, [swimlane, filteredIssues, members, issues]);

  async function moveIssue(issue: Issue, targetStatus: IssueStatus) {
    if (issue.status === targetStatus || busyIssueIds.includes(issue.id)) {
      return;
    }
    const column = columns.find((item) => item.status === targetStatus);
    if (!column) return;

    setMoveError('');
    setBusyIssueIds((current) => [...current, issue.id]);

    try {
      if (!selectedBoard) return;
      await onStatusChange(issue.id, selectedBoard.id, column.statusId);
    } catch (error) {
      setMoveError(
        error instanceof Error ? error.message : 'Unable to move this issue.'
      );
    } finally {
      setBusyIssueIds((current) =>
        current.filter((id) => id !== issue.id)
      );
      setDraggedIssueId(null);
      setDragOverStatus(null);
    }
  }

  function handleDrop(
    event: React.DragEvent<HTMLDivElement>,
    status: IssueStatus
  ) {
    event.preventDefault();

    if (draggedIssueId === null) return;

    const issue = filteredIssues.find((item) => item.id === draggedIssueId);

    setDragOverStatus(null);
    setDraggedIssueId(null);

    if (issue) {
      void moveIssue(issue, status);
    }
  }

  function renderIssueCard(issue: Issue) {
    const assignee = members.find(
      (member) => member.userId === issue.assigneeId
    );

    const isBusy = busyIssueIds.includes(issue.id);

    return (
      <article
        key={issue.id}
        className={`kanban-card ${isBusy ? 'kanban-card-busy' : ''}`}
        draggable={!isBusy}
        onDragStart={(event) => {
          event.dataTransfer.effectAllowed = 'move';
          event.dataTransfer.setData('text/plain', String(issue.id));
          setDraggedIssueId(issue.id);
        }}
        onDragEnd={() => {
          setDraggedIssueId(null);
          setDragOverStatus(null);
        }}
        onClick={() => {
          if (!isBusy) onIssueClick(issue);
        }}
        onKeyDown={(event) => {
          if (event.key === 'Enter' || event.key === ' ') {
            event.preventDefault();
            if (!isBusy) onIssueClick(issue);
          }
        }}
        tabIndex={0}
        role="button"
        aria-label={`Open ${issue.issueKey}: ${issue.summary}`}
      >
        <div className="kanban-card-top">
          <span className="issue-key">{issue.issueKey}</span>
          <GripVertical size={16} className="kanban-drag-handle" />
        </div>

        <strong className="kanban-card-summary">
          {issue.summary}
        </strong>

        <div className="kanban-card-meta">
          <span className="type-cell">
            {issue.issueType === 'BUG'
              ? <Bug size={13} />
              : <ListTodo size={13} />}
            {issue.issueType.replace('_', ' ')}
          </span>

          <span className={`priority priority-${issue.priority.toLowerCase()}`}>
            {issue.priority}
          </span>
        </div>

        <div className="kanban-card-footer">
          <span className="kanban-assignee">
            {assignee
              ? assignee.fullName
              : issue.assigneeId !== null
                ? `User #${issue.assigneeId}`
                : 'Unassigned'}
          </span>

          <span className="kanban-points">
            {issue.storyPoints !== null && (
              <>
                <Clock3 size={12} />
                {issue.storyPoints} pts
              </>
            )}
          </span>
        </div>

        {isBusy && (
          <span className="kanban-moving">Updating status...</span>
        )}
      </article>
    );
  }

  async function saveWipLimits() {
    const values = Object.values(wipLimits);

    for (const value of values) {
      if (value.trim() === '') continue;

      const parsed = Number(value);
      if (!Number.isInteger(parsed) || parsed < 1) {
        setSettingsNotice('WIP limits must be positive whole numbers.');
        return;
      }
    }

    setSettingsSaving(true);
    setSettingsNotice('');

    try {
      await onSaveSettings({
        wipOpen: wipLimits.OPEN.trim() === '' ? null : Number(wipLimits.OPEN),
        wipInProgress: wipLimits.IN_PROGRESS.trim() === '' ? null : Number(wipLimits.IN_PROGRESS),
        wipInReview: wipLimits.IN_REVIEW.trim() === '' ? null : Number(wipLimits.IN_REVIEW),
        wipDone: wipLimits.DONE.trim() === '' ? null : Number(wipLimits.DONE),
      });
      setSettingsNotice('WIP limits saved for this project.');
    } catch {
      // The parent displays the API error.
    } finally {
      setSettingsSaving(false);
    }
  }

  return (
    <section className="kanban-board">
      <div className="kanban-board-manager">
        <div className="kanban-board-select">
          <label htmlFor="kanban-board-select">Board</label>
          <select
            id="kanban-board-select"
            value={selectedBoard?.id ?? ''}
            disabled={boardLoading || boardBusy}
            onChange={(event) => void selectBoard(Number(event.target.value))}
          >
            {boardList?.boards.map((board) => (
              <option key={board.id} value={board.id}>
                {board.name} · {board.visibility.toLowerCase()}
              </option>
            ))}
          </select>
        </div>
        <div className="kanban-board-create">
          <input
            aria-label="New board name"
            value={newBoardName}
            maxLength={100}
            placeholder="New private board"
            onChange={(event) => setNewBoardName(event.target.value)}
          />
          <button
            type="button"
            className="primary-button"
            disabled={boardBusy || boardLoading || statuses.every((status) => !status.active)}
            onClick={() => void createBoard()}
          >
            Create board
          </button>
        </div>
        {selectedBoard && (
          <div className="kanban-board-actions">
            <button type="button" disabled={boardBusy} onClick={() => void duplicateBoard()}>
              Duplicate
            </button>
            {selectedBoard.canManage && (
              <button type="button" disabled={boardBusy} onClick={() => void deleteBoard()}>
                Delete
              </button>
            )}
          </div>
        )}
      </div>
      {boardError && <div className="error-text kanban-error" role="alert">{boardError}</div>}
      {boardLoading ? (
        <div className="kanban-empty">Loading boards...</div>
      ) : !selectedBoard ? (
        <div className="kanban-empty">No accessible Kanban boards are available.</div>
      ) : (
      <>
      {selectedBoard.canManage && (
        <details className="kanban-board-configuration">
          <summary>Board configuration · {selectedBoard.name}</summary>
          <div className="kanban-board-config-grid">
            <label>
              Board name
              <input
                value={boardNameDraft}
                maxLength={100}
                onChange={(event) => setBoardNameDraft(event.target.value)}
              />
            </label>
            <label>
              Description
              <input
                value={boardDescriptionDraft}
                maxLength={500}
                onChange={(event) => setBoardDescriptionDraft(event.target.value)}
              />
            </label>
            <label>
              Access
              <select
                value={boardVisibilityDraft}
                onChange={(event) => setBoardVisibilityDraft(event.target.value as Board['visibility'])}
              >
                <option value="PRIVATE">Private</option>
                <option value="SHARED">Shared with project members</option>
              </select>
            </label>
            <label>
              WIP policy
              <select
                value={boardWipPolicyDraft}
                onChange={(event) => setBoardWipPolicyDraft(event.target.value as Board['wipPolicy'])}
              >
                <option value="WARNING">Warn when over limit</option>
                <option value="BLOCK">Block moves at limit</option>
              </select>
            </label>
          </div>
          <div className="kanban-board-column-config">
            <strong>Workflow columns and WIP limits</strong>
            {statuses.filter((status) => status.active).map((status) => {
              const column = columnDrafts.find((item) => item.statusId === status.id);
              return (
                <div className="kanban-board-column-config-row" key={status.id}>
                  <label>
                    <input
                      type="checkbox"
                      checked={Boolean(column)}
                      onChange={(event) => {
                        setColumnDrafts((current) => event.target.checked
                          ? [...current, { statusId: status.id, title: status.name }]
                          : current.filter((item) => item.statusId !== status.id));
                      }}
                    />
                    {status.name}
                  </label>
                  {column && (
                    <>
                      <input
                        aria-label={`${status.name} column title`}
                        value={column.title}
                        maxLength={80}
                        onChange={(event) => setColumnDrafts((current) =>
                          current.map((item) => item.statusId === status.id
                            ? { ...item, title: event.target.value }
                            : item))}
                      />
                      <input
                        aria-label={`${status.name} WIP limit`}
                        type="number"
                        min="1"
                        step="1"
                        placeholder="Unlimited"
                        value={boardWipLimits[status.statusKey] ?? ''}
                        onChange={(event) => setBoardWipLimits((current) => ({
                          ...current,
                          [status.statusKey]: event.target.value,
                        }))}
                      />
                    </>
                  )}
                </div>
              );
            })}
          </div>
          <button
            type="button"
            className="primary-button"
            disabled={boardBusy || columnDrafts.length === 0}
            onClick={() => void saveBoardConfiguration()}
          >
            {boardBusy ? 'Saving...' : 'Save board configuration'}
          </button>
        </details>
      )}
      <div className="kanban-toolbar">
        <div>
          <h3>{selectedBoard.name}</h3>
          <p className="muted">
            {filteredIssues.length} of {issues.length} issues · Drag cards to change status
          </p>
        </div>

        <label className="kanban-search">
          <Search size={16} />
          <input
            type="search"
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            placeholder="Search issues..."
            aria-label="Search Kanban issues"
          />
        </label>

        <div className="kanban-filters">
          <select
            aria-label="Filter by workflow status"
            value={statusFilter.join(',')}
            onChange={(event) => setStatusFilter(
              event.target.value ? event.target.value.split(',') : []
            )}
          >
            <option value="">All statuses</option>
            {columns.map((column) => (
              <option key={column.status} value={column.status}>{column.title}</option>
            ))}
          </select>
          <select
            aria-label="Filter by assignee"
            value={assigneeFilter}
            onChange={(event) => setAssigneeFilter(event.target.value)}
          >
            <option value="">All assignees</option>
            {members.map((member) => (
              <option key={member.userId} value={member.userId}>{member.fullName}</option>
            ))}
          </select>
          <input
            aria-label="Filter by sprint ID"
            type="number"
            min="1"
            placeholder="Any sprint"
            value={sprintFilter}
            onChange={(event) => setSprintFilter(event.target.value)}
          />
          <div className="kanban-filter-group">
            <button
              type="button"
              className={quickFilter === 'ALL' ? 'active' : ''}
              onClick={() => setQuickFilter('ALL')}
            >
              All issues
            </button>
            <button
              type="button"
              className={quickFilter === 'MINE' ? 'active' : ''}
              onClick={() => setQuickFilter('MINE')}
            >
              My issues
            </button>
            <button
              type="button"
              className={quickFilter === 'UNASSIGNED' ? 'active' : ''}
              onClick={() => setQuickFilter('UNASSIGNED')}
            >
              Unassigned
            </button>
          </div>

          <select
            aria-label="Filter by priority"
            value={priorityFilter}
            onChange={(event) => setPriorityFilter(event.target.value)}
          >
            <option value="ALL">All priorities</option>
            <option value="CRITICAL">Critical</option>
            <option value="HIGH">High</option>
            <option value="MEDIUM">Medium</option>
            <option value="LOW">Low</option>
          </select>

          <select
            aria-label="Filter by issue type"
            value={typeFilter}
            onChange={(event) => setTypeFilter(event.target.value)}
          >
            <option value="ALL">All issue types</option>
            <option value="EPIC">Epic</option>
            <option value="STORY">Story</option>
            <option value="TASK">Task</option>
            <option value="BUG">Bug</option>
            <option value="SUB_TASK">Sub-task</option>
          </select>

          <select
            aria-label="Group Kanban issues by"
            value={swimlane}
            disabled={settingsLoading || preferenceSaving}
            onChange={async (event) => {
              const mode = event.target.value as SwimlaneMode;
              setPreferenceSaving(true);
              setSettingsNotice('');

              try {
                await onSavePreference(mode);
                setSettingsNotice('Swimlane preference saved.');
              } catch {
                // The parent displays the API error.
              } finally {
                setPreferenceSaving(false);
              }
            }}
          >
            <option value="NONE">No swimlanes</option>
            <option value="ASSIGNEE">Group by assignee</option>
            <option value="PRIORITY">Group by priority</option>
            <option value="EPIC">Group by Epic</option>
          </select>
        </div>

        <div className="kanban-settings-actions">
          <button type="button" disabled={boardBusy} onClick={() => void saveBoardFilters()}>
            Save board filters
          </button>
          {settingsLoading && (
            <span className="muted">Loading project settings...</span>
          )}

          {settingsError && (
            <span className="error-text" role="alert">{settingsError}</span>
          )}

          {settingsNotice && (
            <span className="muted" role="status">{settingsNotice}</span>
          )}

        </div>
      </div>

      {moveError && (
        <div className="error-text kanban-error" role="alert">
          {moveError}
        </div>
      )}

      <div className="kanban-swimlane-board">
        <div className="kanban-swimlane-header">
          <div className="kanban-lane-label-heading">
            {swimlane === 'NONE' ? 'Issues' : 'Swimlane'}
          </div>

          {columns.map((column) => {

            const wipCount = issues.filter(
              (issue) => issue.status === column.status
            ).length;

            const limitText = boardWipLimits[column.status] ?? '';
            const limit = limitText.trim() === ''
              ? null
              : Number(limitText);
            const isOverLimit = limit !== null && wipCount >= limit;

            return (
              <div
                className={`kanban-swimlane-column-heading ${
                  isOverLimit ? 'kanban-wip-exceeded' : ''
                }`}
                key={column.status}
              >
                <div>
                  <h4>
                    <Circle
                      size={10}
                      className={`kanban-status-dot kanban-dot-${column.status.toLowerCase()}`}
                    />
                    {column.title}
                  </h4>
                  <p>{column.description}</p>
                  <p className="muted">
                    {selectedBoard.wipPolicy === 'BLOCK'
                      ? 'Board WIP policy: blocking'
                      : 'Board WIP policy: warning'}
                  </p>
                  {isOverLimit && (
                    <span className="kanban-wip-warning">
                      {selectedBoard.wipPolicy === 'BLOCK'
                        ? 'Limit reached; moves into this column are blocked'
                        : `At or over limit (${wipCount} / ${limit})`}
                    </span>
                  )}
                </div>
                <span className="kanban-count">
                  {wipCount}{limit !== null ? ` / ${limit}` : ''}
                </span>
              </div>
            );
          })}
        </div>

        {laneGroups.length === 0 ? (
          <div className="kanban-empty kanban-board-empty">
            No issues match the selected filters.
          </div>
        ) : (
          laneGroups.map((lane) => (
            <div className="kanban-swimlane-row" key={lane.key}>
              <div className="kanban-lane-label">
                <strong>{lane.label}</strong>
                <span>{lane.issues.length} issues</span>
              </div>

              {columns.map((column) => {
                const columnIssues = lane.issues.filter(
                  (issue) => issue.status === column.status
                );

                return (
                  <div
                    key={`${lane.key}-${column.status}`}
                    className={`kanban-swimlane-cell ${
                      dragOverStatus === column.status
                        ? 'kanban-column-drag-over'
                        : ''
                    }`}
                    onDragOver={(event) => {
                      event.preventDefault();
                      setDragOverStatus(column.status);
                    }}
                    onDragLeave={(event) => {
                      if (
                        !event.currentTarget.contains(
                          event.relatedTarget as Node | null
                        )
                      ) {
                        setDragOverStatus(null);
                      }
                    }}
                    onDrop={(event) => handleDrop(event, column.status)}
                  >
                    {columnIssues.length === 0 ? (
                      <div className="kanban-empty">
                        No issues
                      </div>
                    ) : (
                      columnIssues.map(renderIssueCard)
                    )}
                  </div>
                );
              })}
            </div>
          ))
        )}
      </div>
      {canManageSettings && (
        <details className="kanban-legacy-settings">
          <summary>Legacy project-wide WIP defaults</summary>
          <div className="kanban-legacy-wip-fields">
            {([
              ['OPEN', 'wipOpen', 'Open'],
              ['IN_PROGRESS', 'wipInProgress', 'In progress'],
              ['IN_REVIEW', 'wipInReview', 'In review'],
              ['DONE', 'wipDone', 'Done'],
            ] as const).map(([key, field, label]) => (
              <label key={field}>
                {label}
                <input
                  type="number"
                  min="1"
                  step="1"
                  placeholder="Unlimited"
                  value={wipLimits[key] ?? ''}
                  disabled={settingsLoading || settingsSaving}
                  onChange={(event) => setWipLimits((current) => ({
                    ...current,
                    [key]: event.target.value,
                  }))}
                />
              </label>
            ))}
            <button
              type="button"
              className="primary-button"
              disabled={settingsLoading || settingsSaving || !settings}
              onClick={saveWipLimits}
            >
              {settingsSaving ? 'Saving...' : 'Save legacy defaults'}
            </button>
          </div>
        </details>
      )}
      </>
      )}
    </section>
  );
}

