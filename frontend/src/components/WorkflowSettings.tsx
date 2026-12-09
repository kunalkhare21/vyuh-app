import { useEffect, useState, type FormEvent } from 'react';
import { GitBranch, Plus, Save, Star, ToggleLeft, ToggleRight } from 'lucide-react';
import {
  api,
  type WorkflowCategory,
  type WorkflowConfiguration,
  type WorkflowApprovalStage,
  type WorkflowTransitionRulesRequest,
  type WorkspaceMember,
} from '../services/api';

type WorkflowSettingsProps = {
  workspaceId: number;
  projectId: number;
  configuration: WorkflowConfiguration;
  canManage: boolean;
  onSaved: () => Promise<void>;
};

export default function WorkflowSettings({
  workspaceId,
  projectId,
  configuration,
  canManage,
  onSaved,
}: WorkflowSettingsProps) {
  const [busy, setBusy] = useState('');
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [members, setMembers] = useState<WorkspaceMember[]>([]);
  const [approvalStages, setApprovalStages] = useState<
    Record<number, WorkflowApprovalStage[]>
  >({});

  useEffect(() => {
    setApprovalStages(Object.fromEntries(
      configuration.transitions.map((transition) => [
        transition.id,
        transition.rules?.approvalStages?.map((stage) => ({ ...stage })) ?? [],
      ])
    ));
  }, [configuration]);

  useEffect(() => {
    let cancelled = false;
    api.listWorkspaceMembers(workspaceId)
      .then((items) => {
        if (!cancelled) setMembers(items);
      })
      .catch((err) => {
        if (!cancelled) {
          setError(err instanceof Error ? err.message : 'Could not load workspace members.');
        }
      });
    return () => {
      cancelled = true;
    };
  }, [workspaceId]);

  async function runAction(action: string, operation: () => Promise<unknown>) {
    setBusy(action);
    setError('');
    setNotice('');

    try {
      await operation();
      await onSaved();
      setNotice('Workflow configuration saved successfully.');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not save workflow configuration.');
    } finally {
      setBusy('');
    }
  }

  async function handleCreateStatus(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const data = new FormData(event.currentTarget);

    await runAction('create-status', () =>
      api.createWorkflowStatus(workspaceId, projectId, {
        statusKey: String(data.get('statusKey') ?? '').trim().toUpperCase(),
        name: String(data.get('name') ?? '').trim(),
        category: String(data.get('category')) as WorkflowCategory,
        position: Number(data.get('position')),
        initial: data.get('initial') === 'on',
      })
    );

    if (!error) event.currentTarget.reset();
  }

  async function handleUpdateStatus(
    event: FormEvent<HTMLFormElement>,
    statusId: number
  ) {
    event.preventDefault();
    const data = new FormData(event.currentTarget);

    await runAction(`update-${statusId}`, () =>
      api.updateWorkflowStatus(workspaceId, projectId, statusId, {
        name: String(data.get('name') ?? '').trim(),
        category: String(data.get('category')) as WorkflowCategory,
        position: Number(data.get('position')),
      })
    );
  }

  async function handleCreateTransition(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const data = new FormData(event.currentTarget);

    await runAction('create-transition', () =>
      api.saveWorkflowTransition(workspaceId, projectId, {
        fromStatusId: Number(data.get('fromStatusId')),
        toStatusId: Number(data.get('toStatusId')),
        name: String(data.get('name') ?? '').trim(),
        enabled: data.get('enabled') === 'on',
      })
    );

    if (!error) event.currentTarget.reset();
  }

  async function handleUpdateTransition(
    event: FormEvent<HTMLFormElement>,
    fromStatusId: number,
    toStatusId: number
  ) {
    event.preventDefault();
    const data = new FormData(event.currentTarget);

    await runAction(`transition-${fromStatusId}-${toStatusId}`, () =>
      api.saveWorkflowTransition(workspaceId, projectId, {
        fromStatusId,
        toStatusId,
        name: String(data.get('name') ?? '').trim(),
        enabled: data.get('enabled') === 'on',
      })
    );
  }

  async function handleUpdateTransitionRules(
    event: FormEvent<HTMLFormElement>,
    transitionId: number
  ) {
    event.preventDefault();
    const data = new FormData(event.currentTarget);

    const request: WorkflowTransitionRulesRequest = {
      allowedRoles: data.getAll('allowedRoles').map(String),
      conditions: data.getAll('conditions').map(String),
      validators: data.getAll('validators').map(String),
      requireAssignee: data.get('requireAssignee') === 'on',
      requireAcceptanceCriteria: data.get('requireAcceptanceCriteria') === 'on',
      requireStoryPoints: data.get('requireStoryPoints') === 'on',
      approvalStages: approvalStages[transitionId] ?? [],
    };

    await runAction(`rules-${transitionId}`, () =>
      api.saveWorkflowTransitionRules(
        workspaceId,
        projectId,
        transitionId,
        request
      )
    );
  }

  function updateApprovalStage(
    transitionId: number,
    stageOrder: number,
    update: Partial<WorkflowApprovalStage>
  ) {
    setApprovalStages((current) => ({
      ...current,
      [transitionId]: (current[transitionId] ?? []).map((stage) =>
        stage.stageOrder === stageOrder ? { ...stage, ...update } : stage
      ),
    }));
  }

  function addApprovalStage(transitionId: number) {
    setApprovalStages((current) => {
      const stages = current[transitionId] ?? [];
      if (stages.length >= 10) return current;
      const stageOrder = stages.length + 1;
      return {
        ...current,
        [transitionId]: [
          ...stages,
          {
            stageOrder,
            name: `Approval stage ${stageOrder}`,
            approverRole: 'MEMBER',
            approverUserId: null,
          },
        ],
      };
    });
  }

  function removeApprovalStage(transitionId: number, stageOrder: number) {
    setApprovalStages((current) => ({
      ...current,
      [transitionId]: (current[transitionId] ?? [])
        .filter((stage) => stage.stageOrder !== stageOrder)
        .map((stage, index) => ({ ...stage, stageOrder: index + 1 })),
    }));
  }

  const activeStatuses = configuration.statuses
    .filter((status) => status.active)
    .sort((a, b) => a.position - b.position);

  return (
    <div className="workflow-settings">
      <section className="panel workflow-intro">
        <div className="panel-heading">
          <div>
            <h2><GitBranch size={19} /> Project workflow</h2>
            <p className="muted">
              Configure the statuses and transitions used by this project's Kanban board.
            </p>
          </div>
          <span className="project-key">
            {activeStatuses.length} active statuses
          </span>
        </div>
        <div className="workflow-summary">
          <div>
            <span className="muted">Workflow</span>
            <strong>{configuration.name}</strong>
          </div>
          <div>
            <span className="muted">Transitions</span>
            <strong>{configuration.transitions.filter((item) => item.enabled).length} enabled</strong>
          </div>
          <div>
            <span className="muted">Workflow type</span>
            <strong>{configuration.defaultWorkflow ? 'Default workflow' : 'Custom workflow'}</strong>
          </div>
        </div>
      </section>

      {error && <div className="form-alert error" role="alert">{error}</div>}
      {notice && <div className="form-alert success" role="status">{notice}</div>}

      <section className="panel workflow-section">
        <div className="panel-heading">
          <div>
            <h2>Workflow statuses</h2>
            <p className="muted">
              Each status appears as a column on the Kanban board.
            </p>
          </div>
        </div>

        <div className="workflow-status-list">
          {configuration.statuses
            .slice()
            .sort((a, b) => a.position - b.position)
            .map((status) => (
              <div className={`workflow-status-row ${status.active ? '' : 'inactive'}`} key={status.id}>
                <div className="workflow-status-meta">
                  <div className="workflow-status-title">
                    <strong>{status.name}</strong>
                    {status.initial && <span className="workflow-initial"><Star size={12} /> Initial</span>}
                    {!status.active && <span className="workflow-inactive-label">Inactive</span>}
                  </div>
                  <span className="muted">
                    {status.statusKey} · {status.category.replace('_', ' ')}
                  </span>
                </div>

                {canManage ? (
                  <div className="workflow-status-actions">
                    <form
                      className="workflow-edit-form"
                      onSubmit={(event) => handleUpdateStatus(event, status.id)}
                    >
                      <input
                        name="name"
                        aria-label={`Name for ${status.name}`}
                        defaultValue={status.name}
                        maxLength={80}
                        required
                      />
                      <select name="category" defaultValue={status.category} aria-label={`Category for ${status.name}`}>
                        <option value="TODO">To do</option>
                        <option value="IN_PROGRESS">In progress</option>
                        <option value="DONE">Done</option>
                      </select>
                      <input
                        name="position"
                        type="number"
                        min="0"
                        defaultValue={status.position}
                        aria-label={`Position for ${status.name}`}
                        required
                      />
                      <button
                        className="secondary-button"
                        type="submit"
                        disabled={busy !== ''}
                        title="Save status changes"
                      >
                        <Save size={14} /> Save
                      </button>
                    </form>

                    <div className="workflow-status-buttons">
                      {!status.initial && status.active && (
                        <button
                          className="text-button"
                          type="button"
                          disabled={busy !== ''}
                          onClick={() =>
                            runAction(`initial-${status.id}`, () =>
                              api.setInitialWorkflowStatus(workspaceId, projectId, status.id)
                            )
                          }
                        >
                          <Star size={13} /> Set initial
                        </button>
                      )}
                      <button
                        className="text-button"
                        type="button"
                        disabled={busy !== '' || status.initial}
                        title={status.initial ? 'The initial status cannot be deactivated' : ''}
                        onClick={() =>
                          runAction(`active-${status.id}`, () =>
                            api.setWorkflowStatusActive(
                              workspaceId,
                              projectId,
                              status.id,
                              !status.active
                            )
                          )
                        }
                      >
                        {status.active ? <ToggleRight size={15} /> : <ToggleLeft size={15} />}
                        {status.active ? 'Deactivate' : 'Activate'}
                      </button>
                    </div>
                  </div>
                ) : (
                  <span className="muted">Read only</span>
                )}
              </div>
            ))}
        </div>
      </section>

      {canManage && (
        <section className="panel workflow-section">
          <div className="panel-heading">
            <div>
              <h2><Plus size={18} /> Add workflow status</h2>
              <p className="muted">Create a custom status for this project's workflow.</p>
            </div>
          </div>

          <form className="workflow-create-form" onSubmit={handleCreateStatus}>
            <label>
              Status key
              <input
                name="statusKey"
                placeholder="e.g. QA_TESTING"
                pattern="[A-Za-z][A-Za-z0-9_]{0,39}"
                title="Start with a letter; use letters, numbers and underscores."
                maxLength={40}
                required
              />
            </label>
            <label>
              Display name
              <input name="name" placeholder="e.g. QA Testing" maxLength={80} required />
            </label>
            <label>
              Category
              <select name="category" defaultValue="IN_PROGRESS">
                <option value="TODO">To do</option>
                <option value="IN_PROGRESS">In progress</option>
                <option value="DONE">Done</option>
              </select>
            </label>
            <label>
              Position
              <input name="position" type="number" min="0" defaultValue={activeStatuses.length} required />
            </label>
            <label className="workflow-checkbox">
              <input name="initial" type="checkbox" />
              Make initial status
            </label>
            <button className="primary-button" type="submit" disabled={busy !== ''}>
              <Plus size={15} /> Create status
            </button>
          </form>
        </section>
      )}

      <section className="panel workflow-section">
        <div className="panel-heading">
          <div>
            <h2>Workflow transitions</h2>
            <p className="muted">
              Control which status changes are allowed when moving issues.
            </p>
          </div>
        </div>

        <div className="workflow-transition-list">
          {configuration.transitions.map((transition) => {
            const from = configuration.statuses.find((item) => item.id === transition.fromStatusId);
            const to = configuration.statuses.find((item) => item.id === transition.toStatusId);

            const rules = transition.rules;

            return (
              <div className="workflow-transition-item" key={transition.id}>
                <form
                  className="workflow-transition-row"
                  onSubmit={(event) =>
                    handleUpdateTransition(event, transition.fromStatusId, transition.toStatusId)
                  }
                >
                  <div className="workflow-transition-route">
                    <strong>{from?.name ?? 'Unknown status'}</strong>
                    <GitBranch size={14} />
                    <strong>{to?.name ?? 'Unknown status'}</strong>
                  </div>
                  {canManage ? (
                    <>
                      <input
                        name="name"
                        aria-label="Transition name"
                        defaultValue={transition.name}
                        maxLength={100}
                        required
                      />
                      <label className="workflow-checkbox">
                        <input name="enabled" type="checkbox" defaultChecked={transition.enabled} />
                        Enabled
                      </label>
                      <button className="secondary-button" type="submit" disabled={busy !== ''}>
                        <Save size={13} /> Save
                      </button>
                    </>
                  ) : (
                    <span className="muted">{transition.enabled ? 'Enabled' : 'Disabled'}</span>
                  )}
                </form>

                <form
                  className="workflow-policy-form"
                  onSubmit={(event) => handleUpdateTransitionRules(event, transition.id)}
                >
                  <h3>Transition policies</h3>
                  <p className="muted">
                    Restrict who can use this transition and define issue requirements.
                  </p>

                  <div className="workflow-policy-grid">
                    <fieldset>
                      <legend>Allowed roles</legend>
                      {[
                        ['OWNER', 'Workspace owner'],
                        ['ADMIN', 'Workspace admin'],
                        ['MEMBER', 'Workspace member'],
                      ].map(([value, label]) => (
                        <label className="workflow-checkbox" key={value}>
                          <input
                            type="checkbox"
                            name="allowedRoles"
                            value={value}
                            defaultChecked={rules?.allowedRoles.includes(value) ?? false}
                          />
                          {label}
                        </label>
                      ))}
                      <span className="muted">No roles selected means all workspace roles.</span>
                    </fieldset>

                    <fieldset>
                      <legend>Conditions</legend>
                      {[
                        ['ASSIGNEE_IS_SET', 'Issue has an assignee'],
                        ['ISSUE_IS_IN_SPRINT', 'Issue belongs to a sprint'],
                        ['HAS_ACCEPTANCE_CRITERIA', 'Has acceptance criteria'],
                        ['HAS_STORY_POINTS', 'Has story points'],
                        ['REPORTER_IS_ASSIGNEE', 'Reporter is the assignee'],
                      ].map(([value, label]) => (
                        <label className="workflow-checkbox" key={value}>
                          <input
                            type="checkbox"
                            name="conditions"
                            value={value}
                            defaultChecked={rules?.conditions.includes(value) ?? false}
                          />
                          {label}
                        </label>
                      ))}
                    </fieldset>

                    <fieldset>
                      <legend>Validators</legend>
                      {[
                        ['ASSIGNEE_REQUIRED', 'Assignee is required'],
                        ['ACCEPTANCE_CRITERIA_REQUIRED', 'Acceptance criteria required'],
                        ['STORY_POINTS_REQUIRED', 'Story points required'],
                      ].map(([value, label]) => (
                        <label className="workflow-checkbox" key={value}>
                          <input
                            type="checkbox"
                            name="validators"
                            value={value}
                            defaultChecked={rules?.validators.includes(value) ?? false}
                          />
                          {label}
                        </label>
                      ))}
                    </fieldset>

                    <fieldset>
                      <legend>Required fields</legend>
                      <label className="workflow-checkbox">
                        <input
                          type="checkbox"
                          name="requireAssignee"
                          defaultChecked={rules?.requireAssignee ?? false}
                        />
                        Require assignee
                      </label>
                      <label className="workflow-checkbox">
                        <input
                          type="checkbox"
                          name="requireAcceptanceCriteria"
                          defaultChecked={rules?.requireAcceptanceCriteria ?? false}
                        />
                        Require acceptance criteria
                      </label>
                      <label className="workflow-checkbox">
                        <input
                          type="checkbox"
                          name="requireStoryPoints"
                          defaultChecked={rules?.requireStoryPoints ?? false}
                        />
                        Require story points
                      </label>
                    </fieldset>
                  </div>

                  <fieldset className="workflow-approval-stages">
                    <legend>Sequential approvals</legend>
                    <p className="muted">
                      Each stage must be approved in order before the transition completes.
                    </p>
                    {(approvalStages[transition.id] ?? []).map((stage) => (
                      <div className="workflow-approval-stage" key={stage.stageOrder}>
                        <label>
                          Stage name
                          <input
                            value={stage.name}
                            maxLength={100}
                            disabled={!canManage || busy !== ''}
                            onChange={(event) => updateApprovalStage(
                              transition.id,
                              stage.stageOrder,
                              { name: event.target.value }
                            )}
                          />
                        </label>
                        <label>
                          Workspace role
                          <select
                            value={stage.approverRole ?? ''}
                            disabled={!canManage || busy !== ''}
                            onChange={(event) => updateApprovalStage(
                              transition.id,
                              stage.stageOrder,
                              {
                                approverRole: event.target.value || null,
                                approverUserId: null,
                              }
                            )}
                          >
                            <option value="">Choose member below</option>
                            <option value="OWNER">Workspace owner</option>
                            <option value="ADMIN">Workspace admin</option>
                            <option value="MEMBER">Workspace member</option>
                          </select>
                        </label>
                        <label>
                          Specific member
                          <select
                            value={stage.approverUserId ?? ''}
                            disabled={!canManage || busy !== ''}
                            onChange={(event) => updateApprovalStage(
                              transition.id,
                              stage.stageOrder,
                              {
                                approverRole: null,
                                approverUserId: event.target.value
                                  ? Number(event.target.value)
                                  : null,
                              }
                            )}
                          >
                            <option value="">Choose role above</option>
                            {members.map((member) => (
                              <option key={member.userId} value={member.userId}>
                                {member.fullName} · {member.role}
                              </option>
                            ))}
                          </select>
                        </label>
                        {canManage && (
                          <button
                            className="text-button"
                            type="button"
                            disabled={busy !== ''}
                            onClick={() => removeApprovalStage(transition.id, stage.stageOrder)}
                          >
                            Remove
                          </button>
                        )}
                      </div>
                    ))}
                    {canManage && (
                      <button
                        className="text-button"
                        type="button"
                        disabled={busy !== '' || (approvalStages[transition.id] ?? []).length >= 10}
                        onClick={() => addApprovalStage(transition.id)}
                      >
                        <Plus size={13} /> Add approval stage
                      </button>
                    )}
                  </fieldset>

                  {canManage && (
                    <button
                      className="secondary-button"
                      type="submit"
                      disabled={busy !== ''}
                    >
                      <Save size={13} /> Save policies
                    </button>
                  )}
                </form>
              </div>
            );
          })}
        </div>

        {configuration.transitions.length === 0 && (
          <p className="muted">No transitions have been configured.</p>
        )}

        {canManage && activeStatuses.length >= 2 && (
          <form className="workflow-create-form workflow-transition-create" onSubmit={handleCreateTransition}>
            <label>
              From status
              <select name="fromStatusId" required>
                {activeStatuses.map((status) => (
                  <option key={status.id} value={status.id}>{status.name}</option>
                ))}
              </select>
            </label>
            <label>
              To status
              <select name="toStatusId" required>
                {activeStatuses.map((status) => (
                  <option key={status.id} value={status.id}>{status.name}</option>
                ))}
              </select>
            </label>
            <label>
              Transition name
              <input name="name" placeholder="e.g. Send to review" maxLength={100} required />
            </label>
            <label className="workflow-checkbox">
              <input name="enabled" type="checkbox" defaultChecked />
              Enabled
            </label>
            <button className="primary-button" type="submit" disabled={busy !== ''}>
              <Plus size={15} /> Add transition
            </button>
          </form>
        )}
      </section>

      {!canManage && (
        <p className="muted">You have read-only access to this project's workflow configuration.</p>
      )}
    </div>
  );
}