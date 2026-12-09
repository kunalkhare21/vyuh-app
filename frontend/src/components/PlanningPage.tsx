import { useEffect, useMemo, useState, type FormEvent } from 'react';
import { Activity, CalendarDays, GitBranch, Link2, PackageCheck, Plus, RefreshCw, Trash2 } from 'lucide-react';
import {
  api,
  type EpicRoadmapItem,
  type Issue,
  type IssueDependency,
  type Project,
  type ReleaseVersion,
  type Sprint,
  type SprintCapacity,
} from '../services/api';

type Props = {
  workspaceId: number;
  projects: Project[];
  projectId: number | null;
  onProjectChange: (projectId: number | null) => void;
  onOpenIssue: (issue: Issue) => void;
};

type IssuePlanDraft = {
  fixVersionId: string;
  affectedVersionId: string;
  startDate: string;
  dueDate: string;
};

function PlanningPage({ workspaceId, projects, projectId, onProjectChange, onOpenIssue }: Props) {
  const [versions, setVersions] = useState<ReleaseVersion[]>([]);
  const [roadmap, setRoadmap] = useState<EpicRoadmapItem[]>([]);
  const [sprints, setSprints] = useState<Sprint[]>([]);
  const [allIssues, setAllIssues] = useState<Issue[]>([]);
  const [filteredIssues, setFilteredIssues] = useState<Issue[]>([]);
  const [backlog, setBacklog] = useState<Issue[]>([]);
  const [capacity, setCapacity] = useState<SprintCapacity | null>(null);
  const [dependencies, setDependencies] = useState<IssueDependency[]>([]);
  const [selectedIssueId, setSelectedIssueId] = useState<number | null>(null);
  const [selectedSprintId, setSelectedSprintId] = useState<number | null>(null);
  const [epicFilter, setEpicFilter] = useState('');
  const [sprintFilter, setSprintFilter] = useState('');
  const [releaseFilter, setReleaseFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [releaseName, setReleaseName] = useState('');
  const [releaseNumber, setReleaseNumber] = useState('');
  const [releaseDescription, setReleaseDescription] = useState('');
  const [releaseDate, setReleaseDate] = useState('');
  const [editingReleaseId, setEditingReleaseId] = useState<number | null>(null);
  const [editingReleaseName, setEditingReleaseName] = useState('');
  const [editingReleaseNumber, setEditingReleaseNumber] = useState('');
  const [editingReleaseDescription, setEditingReleaseDescription] = useState('');
  const [editingReleaseDate, setEditingReleaseDate] = useState('');
  const [issueDraft, setIssueDraft] = useState<IssuePlanDraft>({
    fixVersionId: '',
    affectedVersionId: '',
    startDate: '',
    dueDate: '',
  });
  const [capacityDraft, setCapacityDraft] = useState<Record<number, string>>({});
  const [dependencyTarget, setDependencyTarget] = useState('');
  const [dependencyType, setDependencyType] = useState<IssueDependency['linkType']>('BLOCKS');
  const [draggedIssueId, setDraggedIssueId] = useState<number | null>(null);
  const [loading, setLoading] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  const selectedIssue = allIssues.find((issue) => issue.id === selectedIssueId) ?? null;

  useEffect(() => {
    if (projectId === null) {
      setVersions([]);
      setRoadmap([]);
      setSprints([]);
      setAllIssues([]);
      setFilteredIssues([]);
      setBacklog([]);
      setCapacity(null);
      setSelectedIssueId(null);
      return;
    }

    let cancelled = false;
    setLoading(true);
    setError('');
    Promise.all([
      api.listReleaseVersions(workspaceId, projectId),
      api.getEpicRoadmap(workspaceId, projectId),
      api.listSprints(workspaceId, projectId),
      api.getPlanningIssues(workspaceId, projectId),
      api.getBacklog(workspaceId, projectId),
    ])
      .then(([versionItems, roadmapItems, sprintItems, issueItems, backlogItems]) => {
        if (cancelled) return;
        setVersions(versionItems);
        setRoadmap(roadmapItems);
        setSprints(sprintItems);
        setAllIssues(issueItems);
        setFilteredIssues(issueItems);
        setBacklog(backlogItems);
        setSelectedSprintId((current) =>
          current !== null && sprintItems.some((sprint) => sprint.id === current)
            ? current
            : sprintItems.find((sprint) => sprint.status === 'ACTIVE')?.id
              ?? sprintItems.find((sprint) => sprint.status === 'FUTURE')?.id
              ?? null
        );
        setSelectedIssueId((current) =>
          current !== null && issueItems.some((issue) => issue.id === current)
            ? current
            : issueItems[0]?.id ?? null
        );
      })
      .catch((err: Error) => {
        if (!cancelled) setError(err.message);
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, [workspaceId, projectId]);

  useEffect(() => {
    if (projectId === null) return;
    let cancelled = false;
    api.getPlanningIssues(workspaceId, projectId, {
      epicId: epicFilter ? Number(epicFilter) : null,
      sprintId: sprintFilter ? Number(sprintFilter) : null,
      releaseId: releaseFilter ? Number(releaseFilter) : null,
      status: statusFilter || undefined,
    })
      .then((items) => {
        if (!cancelled) setFilteredIssues(items);
      })
      .catch((err: Error) => {
        if (!cancelled) setError(err.message);
      });
    return () => {
      cancelled = true;
    };
  }, [workspaceId, projectId, epicFilter, sprintFilter, releaseFilter, statusFilter]);

  useEffect(() => {
    if (projectId === null || selectedSprintId === null) {
      setCapacity(null);
      setCapacityDraft({});
      return;
    }
    let cancelled = false;
    api.getSprintCapacity(workspaceId, projectId, selectedSprintId)
      .then((result) => {
        if (cancelled) return;
        setCapacity(result);
        setCapacityDraft(Object.fromEntries(
          result.members.map((member) => [
            member.userId,
            member.capacityPoints === null ? '' : String(member.capacityPoints),
          ])
        ));
      })
      .catch((err: Error) => {
        if (!cancelled) setError(err.message);
      });
    return () => {
      cancelled = true;
    };
  }, [workspaceId, projectId, selectedSprintId]);

  useEffect(() => {
    if (projectId === null || selectedIssueId === null) {
      setDependencies([]);
      return;
    }
    let cancelled = false;
    api.listIssueDependencies(workspaceId, projectId, selectedIssueId)
      .then((items) => {
        if (!cancelled) setDependencies(items);
      })
      .catch((err: Error) => {
        if (!cancelled) setError(err.message);
      });
    return () => {
      cancelled = true;
    };
  }, [workspaceId, projectId, selectedIssueId]);

  useEffect(() => {
    if (!selectedIssue) return;
    setIssueDraft({
      fixVersionId: selectedIssue.fixVersionId === null ? '' : String(selectedIssue.fixVersionId),
      affectedVersionId: selectedIssue.affectedVersionId === null ? '' : String(selectedIssue.affectedVersionId),
      startDate: selectedIssue.startDate ?? '',
      dueDate: selectedIssue.dueDate ?? '',
    });
  }, [selectedIssue]);

  const statuses = useMemo(
    () => [...new Set(allIssues.map((issue) => issue.status))].sort(),
    [allIssues]
  );

  const timeline = useMemo(() => {
    const dated = roadmap.filter((epic) => epic.startDate && epic.dueDate);
    if (dated.length === 0) return { start: 0, range: 1 };
    const start = Math.min(...dated.map((epic) => Date.parse(`${epic.startDate}T00:00:00`)));
    const end = Math.max(...dated.map((epic) => Date.parse(`${epic.dueDate}T00:00:00`)));
    return { start, range: Math.max(end - start, 24 * 60 * 60 * 1000) };
  }, [roadmap]);

  async function createRelease(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (projectId === null) return;
    setBusy(true);
    setError('');
    setNotice('');
    try {
      const release = await api.createReleaseVersion(workspaceId, projectId, {
        name: releaseName,
        version: releaseNumber,
        description: releaseDescription || null,
        releaseDate: releaseDate || null,
      });
      setVersions((current) => [...current, release].sort((a, b) =>
        (a.releaseDate ?? '').localeCompare(b.releaseDate ?? '')
      ));
      setReleaseName('');
      setReleaseNumber('');
      setReleaseDescription('');
      setReleaseDate('');
      setNotice(`Release ${release.version} created.`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not create the release.');
    } finally {
      setBusy(false);
    }
  }

  async function toggleReleaseStatus(release: ReleaseVersion) {
    if (projectId === null) return;
    setBusy(true);
    setError('');
    try {
      const updated = await api.updateReleaseVersion(workspaceId, projectId, release.id, {
        name: release.name,
        version: release.version,
        description: release.description,
        releaseDate: release.releaseDate,
        status: release.status === 'RELEASED' ? 'UNRELEASED' : 'RELEASED',
      });
      setVersions((items) => items.map((item) => item.id === updated.id ? updated : item));
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not update release status.');
    } finally {
      setBusy(false);
    }
  }

  function beginEditRelease(release: ReleaseVersion) {
    setEditingReleaseId(release.id);
    setEditingReleaseName(release.name);
    setEditingReleaseNumber(release.version);
    setEditingReleaseDescription(release.description ?? '');
    setEditingReleaseDate(release.releaseDate ?? '');
  }

  async function saveRelease(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (projectId === null || editingReleaseId === null) return;
    const release = versions.find((item) => item.id === editingReleaseId);
    if (!release) return;
    setBusy(true);
    setError('');
    try {
      const updated = await api.updateReleaseVersion(workspaceId, projectId, release.id, {
        name: editingReleaseName,
        version: editingReleaseNumber,
        description: editingReleaseDescription || null,
        releaseDate: editingReleaseDate || null,
        status: release.status,
      });
      setVersions((items) => items.map((item) => item.id === updated.id ? updated : item));
      setEditingReleaseId(null);
      setNotice(`Release ${updated.version} updated.`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not update release.');
    } finally {
      setBusy(false);
    }
  }

  async function deleteRelease(release: ReleaseVersion) {
    if (projectId === null) return;
    setBusy(true);
    setError('');
    try {
      await api.deleteReleaseVersion(workspaceId, projectId, release.id);
      setVersions((items) => items.filter((item) => item.id !== release.id));
      if (releaseFilter === String(release.id)) setReleaseFilter('');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not delete release.');
    } finally {
      setBusy(false);
    }
  }

  async function saveIssuePlan(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (projectId === null || selectedIssue === null) return;
    setBusy(true);
    setError('');
    try {
      const updated = await api.updateIssuePlanning(workspaceId, projectId, selectedIssue.id, {
        fixVersionId: issueDraft.fixVersionId ? Number(issueDraft.fixVersionId) : null,
        affectedVersionId: issueDraft.affectedVersionId ? Number(issueDraft.affectedVersionId) : null,
        startDate: issueDraft.startDate || null,
        dueDate: issueDraft.dueDate || null,
      });
      setAllIssues((items) => items.map((item) => item.id === updated.id ? updated : item));
      setBacklog((items) => items.map((item) => item.id === updated.id ? updated : item));
      const [versionItems, roadmapItems, filteredItems] = await Promise.all([
        api.listReleaseVersions(workspaceId, projectId),
        api.getEpicRoadmap(workspaceId, projectId),
        api.getPlanningIssues(workspaceId, projectId, {
          epicId: epicFilter ? Number(epicFilter) : null,
          sprintId: sprintFilter ? Number(sprintFilter) : null,
          releaseId: releaseFilter ? Number(releaseFilter) : null,
          status: statusFilter || undefined,
        }),
      ]);
      setVersions(versionItems);
      setRoadmap(roadmapItems);
      setFilteredIssues(filteredItems);
      setNotice(`${updated.issueKey} planning details saved.`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not save issue planning details.');
    } finally {
      setBusy(false);
    }
  }

  async function addDependency(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (projectId === null || selectedIssueId === null || !dependencyTarget) return;
    setBusy(true);
    setError('');
    try {
      const created = await api.createIssueDependency(
        workspaceId,
        projectId,
        selectedIssueId,
        Number(dependencyTarget),
        dependencyType
      );
      setDependencies((items) => [...items, created]);
      setDependencyTarget('');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not create the issue relationship.');
    } finally {
      setBusy(false);
    }
  }

  async function removeDependency(dependency: IssueDependency) {
    if (projectId === null) return;
    setBusy(true);
    setError('');
    try {
      await api.deleteIssueDependency(workspaceId, projectId, dependency.id);
      setDependencies((items) => items.filter((item) => item.id !== dependency.id));
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not remove the issue relationship.');
    } finally {
      setBusy(false);
    }
  }

  async function saveCapacities(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (projectId === null || selectedSprintId === null) return;
    const submitted = Object.entries(capacityDraft)
      .filter(([, value]) => value.trim() !== '')
      .map(([userId, value]) => ({ userId: Number(userId), capacityPoints: Number(value) }));
    if (submitted.some((member) => !Number.isFinite(member.capacityPoints) || member.capacityPoints < 0)) {
      setError('Capacity must be a non-negative number of story points.');
      return;
    }
    if (submitted.length === 0) {
      setError('Enter capacity for at least one team member.');
      return;
    }
    setBusy(true);
    setError('');
    try {
      const updated = await api.updateSprintCapacity(workspaceId, projectId, selectedSprintId, submitted);
      setCapacity(updated);
      setCapacityDraft(Object.fromEntries(
        updated.members.map((member) => [
          member.userId,
          member.capacityPoints === null ? '' : String(member.capacityPoints),
        ])
      ));
      setNotice('Sprint capacities saved.');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not save sprint capacities.');
    } finally {
      setBusy(false);
    }
  }

  async function persistBacklogOrder(order: Issue[]) {
    if (projectId === null) return;
    setBacklog(order);
    setBusy(true);
    setError('');
    try {
      const saved = await api.reorderBacklog(workspaceId, projectId, order.map((issue) => issue.id));
      setBacklog(saved);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not save backlog order.');
      try {
        setBacklog(await api.getBacklog(workspaceId, projectId));
      } catch (reloadError) {
        setError(reloadError instanceof Error ? reloadError.message : 'Could not refresh backlog ordering.');
      }
    } finally {
      setBusy(false);
      setDraggedIssueId(null);
    }
  }

  function moveBacklogIssue(targetIssueId: number) {
    if (draggedIssueId === null || draggedIssueId === targetIssueId) return;
    const from = backlog.findIndex((issue) => issue.id === draggedIssueId);
    const to = backlog.findIndex((issue) => issue.id === targetIssueId);
    if (from < 0 || to < 0) return;
    const reordered = [...backlog];
    const [moved] = reordered.splice(from, 1);
    reordered.splice(to, 0, moved);
    void persistBacklogOrder(reordered);
  }

  if (projectId === null) {
    return (
      <section className="panel data-panel">
        <h2>Advanced backlog &amp; planning</h2>
        <p className="muted">Select a project to plan epics, releases, issues and sprint capacity.</p>
        <select className="detail-control" value="" onChange={(event) => onProjectChange(Number(event.target.value))}>
          <option value="">Select a project</option>
          {projects.map((project) => <option key={project.id} value={project.id}>{project.name}</option>)}
        </select>
      </section>
    );
  }

  return (
    <section className="panel data-panel">
      <div className="panel-heading">
        <div>
          <h2><Activity size={19}/> Advanced backlog &amp; planning</h2>
          <p className="muted">Plan epic timelines, releases, issue relationships, backlog order and sprint capacity.</p>
        </div>
        <label>
          <strong>Project</strong>
          <select className="detail-control" value={projectId} onChange={(event) => onProjectChange(Number(event.target.value))}>
            {projects.map((project) => <option key={project.id} value={project.id}>{project.name}</option>)}
          </select>
        </label>
      </div>

      {error && <div className="form-alert error" role="alert">{error}</div>}
      {notice && <div className="form-alert success" role="status">{notice}</div>}
      {loading ? (
        <div className="empty-state"><RefreshCw size={20} className="spin"/><p>Loading planning data...</p></div>
      ) : (
        <>
          <section className="team-invite-form">
            <h3><CalendarDays size={16}/> Epic roadmap</h3>
            <p className="muted">Timeline bars use each epic's planned dates, or the earliest and latest dates of its linked work.</p>
            {roadmap.length === 0 ? <p className="muted">Create an Epic issue to begin the roadmap.</p> : (
              <div className="team-members-list">
                {roadmap.map((epic) => {
                  const start = epic.startDate ? Date.parse(`${epic.startDate}T00:00:00`) : null;
                  const end = epic.dueDate ? Date.parse(`${epic.dueDate}T00:00:00`) : null;
                  const left = start === null ? 0 : Math.max(0, ((start - timeline.start) / timeline.range) * 100);
                  const width = start === null || end === null
                    ? 0
                    : Math.max(3, ((end - start) / timeline.range) * 100);
                  const progress = epic.totalStoryPoints > 0
                    ? Math.round((epic.completedStoryPoints / epic.totalStoryPoints) * 100)
                    : epic.issueCount > 0
                      ? Math.round((epic.completedIssueCount / epic.issueCount) * 100)
                      : 0;
                  return (
                    <div className="team-member-row" key={epic.epicId} style={{ display: 'block' }}>
                      <div style={{ display: 'flex', justifyContent: 'space-between', gap: 12 }}>
                        <strong>{epic.issueKey} · {epic.summary}</strong>
                        <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
                          <span className="muted">{epic.startDate ?? 'No start'} – {epic.dueDate ?? 'No due date'}</span>
                          <button className="text-button" type="button" onClick={() => setSelectedIssueId(epic.epicId)}>Set dates</button>
                        </div>
                      </div>
                      <div style={{ position: 'relative', height: 18, margin: '10px 0', background: 'var(--surface-muted, #f1f3f5)', borderRadius: 9 }}>
                        {width > 0 && <div style={{ position: 'absolute', left: `${left}%`, width: `${Math.min(width, 100 - left)}%`, height: '100%', minWidth: 18, background: 'var(--accent, #6c63ff)', borderRadius: 9 }} />}
                      </div>
                      <small className="muted">{epic.completedIssueCount}/{epic.issueCount} issues complete · {progress}% · {epic.completedStoryPoints}/{epic.totalStoryPoints} points</small>
                    </div>
                  );
                })}
              </div>
            )}
          </section>

          <section className="team-invite-form">
            <h3><PackageCheck size={16}/> Releases and versions</h3>
            <form className="team-form-controls" onSubmit={createRelease}>
              <input aria-label="Release name" value={releaseName} onChange={(event) => setReleaseName(event.target.value)} placeholder="Release name" required maxLength={120}/>
              <input aria-label="Version number" value={releaseNumber} onChange={(event) => setReleaseNumber(event.target.value)} placeholder="Version" required maxLength={60}/>
              <input aria-label="Release description" value={releaseDescription} onChange={(event) => setReleaseDescription(event.target.value)} placeholder="Description"/>
              <input aria-label="Release date" type="date" value={releaseDate} onChange={(event) => setReleaseDate(event.target.value)}/>
              <button className="primary-button" type="submit" disabled={busy}><Plus size={14}/> Add release</button>
            </form>
            {versions.length === 0 ? <p className="muted">No releases or versions are defined for this project.</p> : (
              <div className="team-members-list">
                {versions.map((release) => (
                  <div className="team-member-row" key={release.id}>
                    {editingReleaseId === release.id ? (
                      <form className="team-form-controls" onSubmit={saveRelease} style={{ width: '100%' }}>
                        <input aria-label="Edit release name" value={editingReleaseName} onChange={(event) => setEditingReleaseName(event.target.value)} required maxLength={120}/>
                        <input aria-label="Edit release version" value={editingReleaseNumber} onChange={(event) => setEditingReleaseNumber(event.target.value)} required maxLength={60}/>
                        <input aria-label="Edit release description" value={editingReleaseDescription} onChange={(event) => setEditingReleaseDescription(event.target.value)} placeholder="Description"/>
                        <input aria-label="Edit release date" type="date" value={editingReleaseDate} onChange={(event) => setEditingReleaseDate(event.target.value)}/>
                        <button className="primary-button" type="submit" disabled={busy}>Save</button>
                        <button className="secondary-button" type="button" onClick={() => setEditingReleaseId(null)}>Cancel</button>
                      </form>
                    ) : (
                      <>
                        <div className="team-member-info">
                          <strong>{release.name} · {release.version}</strong>
                          <small>{release.releaseDate ?? 'No target date'} · {release.completedIssueCount}/{release.issueCount} complete · {release.remainingStoryPoints} points remaining · {release.overdueIssueCount} overdue</small>
                        </div>
                        <div className="team-member-actions">
                          <span className={`team-role role-${release.status === 'RELEASED' ? 'owner' : 'member'}`}>{release.status}</span>
                          <button className="secondary-button" type="button" disabled={busy} onClick={() => beginEditRelease(release)}>Edit</button>
                          <button className="secondary-button" type="button" disabled={busy} onClick={() => void toggleReleaseStatus(release)}>
                            {release.status === 'RELEASED' ? 'Reopen' : 'Mark released'}
                          </button>
                          <button className="text-button" type="button" disabled={busy || release.issueCount > 0} title={release.issueCount > 0 ? 'Unassign issues before deleting' : 'Delete release'} onClick={() => void deleteRelease(release)}>
                            <Trash2 size={14}/>
                          </button>
                        </div>
                      </>
                    )}
                  </div>
                ))}
              </div>
            )}
          </section>

          <section className="team-invite-form">
            <h3>Planning issue filters</h3>
            <div className="team-form-controls">
              <select aria-label="Filter by epic" value={epicFilter} onChange={(event) => setEpicFilter(event.target.value)}>
                <option value="">All epics</option>
                {roadmap.map((epic) => <option key={epic.epicId} value={epic.epicId}>{epic.issueKey} · {epic.summary}</option>)}
              </select>
              <select aria-label="Filter by sprint" value={sprintFilter} onChange={(event) => setSprintFilter(event.target.value)}>
                <option value="">All sprints</option>
                {sprints.map((sprint) => <option key={sprint.id} value={sprint.id}>{sprint.name}</option>)}
              </select>
              <select aria-label="Filter by release" value={releaseFilter} onChange={(event) => setReleaseFilter(event.target.value)}>
                <option value="">All releases</option>
                {versions.map((release) => <option key={release.id} value={release.id}>{release.version}</option>)}
              </select>
              <select aria-label="Filter by issue status" value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}>
                <option value="">All statuses</option>
                {statuses.map((status) => <option key={status} value={status}>{status}</option>)}
              </select>
            </div>
            <div className="team-members-list">
              {filteredIssues.length === 0 ? <p className="muted">No issues match these filters.</p> : filteredIssues.map((issue) => (
                <button className="issue-row" key={issue.id} type="button" onClick={() => setSelectedIssueId(issue.id)} onDoubleClick={() => onOpenIssue(issue)}>
                  <div className="issue-main"><span className="issue-key">{issue.issueKey}</span><strong>{issue.summary}</strong></div>
                  <div className="issue-meta"><span className="issue-type-pill">{issue.issueType}</span><span className="issue-status-pill">{issue.status}</span></div>
                </button>
              ))}
            </div>
          </section>

          <section className="team-invite-form">
            <h3>Fix version, affected version and dates</h3>
            {selectedIssue === null ? <p className="muted">Select an issue from the filtered list.</p> : (
              <form className="team-form-controls" onSubmit={saveIssuePlan}>
                <strong>{selectedIssue.issueKey} · {selectedIssue.summary}</strong>
                <select aria-label="Fix version" value={issueDraft.fixVersionId} onChange={(event) => setIssueDraft((draft) => ({ ...draft, fixVersionId: event.target.value }))}>
                  <option value="">No fix version</option>
                  {versions.map((version) => <option key={version.id} value={version.id}>{version.version}</option>)}
                </select>
                <select aria-label="Affected version" value={issueDraft.affectedVersionId} onChange={(event) => setIssueDraft((draft) => ({ ...draft, affectedVersionId: event.target.value }))}>
                  <option value="">No affected version</option>
                  {versions.map((version) => <option key={version.id} value={version.id}>{version.version}</option>)}
                </select>
                <label>Start <input type="date" value={issueDraft.startDate} onChange={(event) => setIssueDraft((draft) => ({ ...draft, startDate: event.target.value }))}/></label>
                <label>Due <input type="date" value={issueDraft.dueDate} onChange={(event) => setIssueDraft((draft) => ({ ...draft, dueDate: event.target.value }))}/></label>
                <button className="primary-button" type="submit" disabled={busy}>Save issue plan</button>
                <button className="secondary-button" type="button" onClick={() => onOpenIssue(selectedIssue)}>Open issue details</button>
              </form>
            )}
          </section>

          <section className="team-invite-form">
            <h3><Link2 size={16}/> Issue dependencies</h3>
            {selectedIssue === null ? <p className="muted">Select an issue to manage its relationships.</p> : (
              <>
                <form className="team-form-controls" onSubmit={addDependency}>
                  <select aria-label="Relationship type" value={dependencyType} onChange={(event) => setDependencyType(event.target.value as IssueDependency['linkType'])}>
                    <option value="BLOCKS">Blocks</option>
                    <option value="BLOCKED_BY">Is blocked by</option>
                    <option value="RELATES_TO">Relates to</option>
                  </select>
                  <select aria-label="Linked issue" value={dependencyTarget} onChange={(event) => setDependencyTarget(event.target.value)} required>
                    <option value="">Select issue</option>
                    {allIssues.filter((issue) => issue.id !== selectedIssue.id).map((issue) => (
                      <option key={issue.id} value={issue.id}>{issue.issueKey} · {issue.summary}</option>
                    ))}
                  </select>
                  <button className="primary-button" type="submit" disabled={busy || !dependencyTarget}><Plus size={14}/> Link issue</button>
                </form>
                {dependencies.length === 0 ? <p className="muted">No relationships for this issue.</p> : dependencies.map((dependency) => (
                  <div className="team-member-row" key={dependency.id}>
                    <div className="team-member-info"><strong>{dependency.linkType.replace('_', ' ')} · {dependency.linkedIssueKey}</strong><small>{dependency.linkedIssueSummary} · {dependency.linkedIssueStatus}</small></div>
                    <button className="text-button" type="button" disabled={busy} onClick={() => void removeDependency(dependency)} aria-label="Remove relationship"><Trash2 size={14}/></button>
                  </div>
                ))}
              </>
            )}
          </section>

          <section className="team-invite-form">
            <h3>Prioritized backlog</h3>
            <p className="muted">Drag backlog items to reorder. The complete order is saved to the server.</p>
            {backlog.length === 0 ? <p className="muted">No issues in the backlog.</p> : backlog.map((issue, index) => (
              <div
                className="scrum-issue-card"
                key={issue.id}
                draggable={!busy}
                onDragStart={() => setDraggedIssueId(issue.id)}
                onDragOver={(event) => event.preventDefault()}
                onDrop={() => moveBacklogIssue(issue.id)}
                onDragEnd={() => setDraggedIssueId(null)}
                style={{ cursor: 'grab', opacity: draggedIssueId === issue.id ? 0.55 : 1 }}
              >
                <div><strong>{index + 1}. {issue.issueKey}</strong><p>{issue.summary}</p><small className="muted">{issue.storyPoints ?? 0} points · {issue.status}</small></div>
                <button className="text-button" type="button" onClick={() => setSelectedIssueId(issue.id)}>Plan</button>
              </div>
            ))}
          </section>

          <section className="team-invite-form">
            <h3>Sprint capacity planning</h3>
            <div className="team-form-controls">
              <select aria-label="Sprint capacity sprint" value={selectedSprintId ?? ''} onChange={(event) => setSelectedSprintId(event.target.value ? Number(event.target.value) : null)}>
                <option value="">Select sprint</option>
                {sprints.filter((sprint) => sprint.status !== 'COMPLETED').map((sprint) => <option key={sprint.id} value={sprint.id}>{sprint.name} · {sprint.status}</option>)}
              </select>
              {capacity && <span className="muted">{capacity.totalAssignedStoryPoints} assigned / {capacity.totalCapacityPoints} configured points</span>}
            </div>
            {selectedSprintId === null ? <p className="muted">Select a sprint to set member capacity.</p> : capacity ? (
              <form onSubmit={saveCapacities}>
                <div className="team-members-list">
                  {capacity.members.map((member) => (
                    <div className="team-member-row" key={member.userId}>
                      <div className="team-member-info"><strong>{member.fullName}</strong><small>{member.assignedStoryPoints} assigned story points {member.overCapacity ? '· Over capacity' : ''}</small></div>
                      <label>Capacity points
                        <input
                          type="number"
                          min="0"
                          step="0.5"
                          value={capacityDraft[member.userId] ?? ''}
                          onChange={(event) => setCapacityDraft((draft) => ({ ...draft, [member.userId]: event.target.value }))}
                        />
                      </label>
                      {member.remainingPoints !== null && <span className="muted">{member.remainingPoints} remaining</span>}
                    </div>
                  ))}
                </div>
                <button className="primary-button" type="submit" disabled={busy}><GitBranch size={14}/> Save capacity</button>
              </form>
            ) : <div className="empty-state"><RefreshCw size={18} className="spin"/><p>Loading sprint capacity...</p></div>}
          </section>
        </>
      )}
    </section>
  );
}

export default PlanningPage;
