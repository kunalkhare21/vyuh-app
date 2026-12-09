import { useEffect, useRef, useState, type FormEvent } from 'react';
import {
  Activity, ArrowRight, Bell, CalendarDays, Check, Clock, Eye, EyeOff, Gauge, GitBranch,
  KanbanSquare, ListTodo, Lock, Menu, Minus, Paperclip, Plus, Rocket, ShieldCheck, Target,
  Users, X, Zap, type LucideIcon
} from 'lucide-react';
import './marketing.css';

/* ------------------------------------------------------------------ */
/*  Props (unchanged, so App.tsx keeps working as it is)               */
/* ------------------------------------------------------------------ */

type MarketingLandingProps = {
  email: string;
  password: string;
  error: string;
  notice: string;
  busy: boolean;
  onEmailChange: (value: string) => void;
  onPasswordChange: (value: string) => void;
  onSubmit: (event: FormEvent<HTMLFormElement>) => void;
  /** 'dark' is the default hero; 'light' gives a bright, airy hero instead. */
  heroTone?: 'dark' | 'light';
};

/* ------------------------------------------------------------------ */
/*  Page content. Edit the words here, not inside the JSX below.       */
/* ------------------------------------------------------------------ */

const NAV_LINKS = [
  { label: 'Product', target: 'product' },
  { label: 'How it works', target: 'how-it-works' },
  { label: 'For teams', target: 'teams' },
  { label: 'Plans', target: 'plans' },
  { label: 'FAQ', target: 'faq' },
];

type Feature = { icon: LucideIcon; title: string; text: string; tone: 'indigo' | 'violet' | 'cyan' | 'green' | 'amber' | 'rose' };

const FEATURES: Feature[] = [
  {
    icon: ListTodo, tone: 'indigo', title: 'Issues that carry context',
    text: 'Tasks, bugs, stories and epics with owners, priorities, story points, acceptance criteria, comments, @mentions, files and time logs, all in one place.'
  },
  {
    icon: Rocket, tone: 'violet', title: 'Scrum without the ceremony',
    text: 'Plan sprints from the backlog, start and complete them in a click, and read burndown and carry-over reports the moment a sprint ends.'
  },
  {
    icon: KanbanSquare, tone: 'cyan', title: 'Kanban that respects limits',
    text: 'Drag work across columns, set WIP limits per column and group lanes by assignee, priority or epic so overload is visible before it hurts.'
  },
  {
    icon: GitBranch, tone: 'green', title: 'Workflows with real approvals',
    text: 'Shape your own statuses and transitions, restrict who can move work, and require staged approvals before an issue can change state.'
  },
  {
    icon: CalendarDays, tone: 'amber', title: 'Roadmaps and releases',
    text: 'Track epics on a timeline, group issues into release versions, link dependencies and check sprint capacity before you commit.'
  },
  {
    icon: Gauge, tone: 'rose', title: 'Workload you can trust',
    text: 'See who is overloaded and who has room, by project, sprint or date range, using story points and logged time instead of guesses.'
  },
];

const PAIN_POINTS = [
  { before: 'Status lives in chat threads', after: 'Every change is on the issue, with who did it and when' },
  { before: 'Nobody knows who owns what', after: 'One owner per issue, visible on every board' },
  { before: 'Sprints end with surprises', after: 'Scope changes and carry-over are recorded as they happen' },
  { before: 'Approvals get lost in email', after: 'Approval stages are part of the workflow itself' },
];

const STEPS = [
  { title: 'Create your workspace', text: 'Bring in your team, give them roles (owner, admin, member) and decide what admins are allowed to manage.' },
  { title: 'Shape the way you work', text: 'Create projects, define workflow statuses, set WIP limits and add approval stages only where they matter.' },
  { title: 'Plan, ship, learn', text: 'Run sprints or a continuous board, watch workload and burndown, and review what carried over before the next plan.' },
];

type TeamTab = { id: string; label: string; icon: LucideIcon; headline: string; text: string; points: string[] };

const TEAM_TABS: TeamTab[] = [
  {
    id: 'engineering', label: 'Engineering', icon: Zap,
    headline: 'Ship on a rhythm you can see',
    text: 'Backlog ranking, sprint planning and burndown give engineers and leads the same picture of what is in flight.',
    points: ['Story points and sprint capacity', 'Bug, task, story and sub-task types', 'Burndown and carry-over reports']
  },
  {
    id: 'product', label: 'Product', icon: Target,
    headline: 'Connect the roadmap to the work',
    text: 'Epics, release versions and dependencies keep what you promised tied to what is actually being built.',
    points: ['Epic roadmap with progress', 'Fix-version and affected-version tracking', 'Acceptance criteria on every story']
  },
  {
    id: 'operations', label: 'Operations', icon: Activity,
    headline: 'Run repeatable processes',
    text: 'Use custom workflows and approval stages for requests that need a sign-off before they move forward.',
    points: ['Staged approvals with comments', 'Role-based transition rules', 'Full activity history per issue']
  },
  {
    id: 'leads', label: 'Team leads', icon: Users,
    headline: 'Balance the load early',
    text: 'Workload views and Kanban limits help leads spot overload and rebalance before deadlines slip.',
    points: ['Workload by member and sprint', 'WIP limits and swimlanes', 'Overdue and blocked issue counts']
  },
];

const COMPARISON_ROWS = [
  { label: 'One owner per issue, always visible', vyuh: true, sheets: false },
  { label: 'Sprint reports with scope changes', vyuh: true, sheets: false },
  { label: 'Approval stages inside workflows', vyuh: true, sheets: false },
  { label: 'Workload based on points and logged time', vyuh: true, sheets: false },
  { label: 'Activity history on every change', vyuh: true, sheets: false },
  { label: 'Setup in an afternoon, not a quarter', vyuh: true, sheets: true },
];

const TRUST_ITEMS = [
  { icon: Lock, title: 'Sign-in protected', text: 'Every request is authenticated and sessions expire.' },
  { icon: ShieldCheck, title: 'Role-based access', text: 'Owners, admins and members see and change only what they should.' },
  { icon: Bell, title: 'Notifications you control', text: 'Choose mentions, comments, assignments and approvals separately.' },
  { icon: Paperclip, title: 'Files with the work', text: 'Attach files to issues and comments, and download them later.' },
];

/* Everything built into Vyuh, shown as a scrolling strip under the hero. */
const CAPABILITY_PILLS: { icon: LucideIcon; label: string }[] = [
  { icon: ListTodo, label: 'Issues and epics' },
  { icon: Rocket, label: 'Scrum sprints' },
  { icon: KanbanSquare, label: 'Kanban and WIP limits' },
  { icon: GitBranch, label: 'Custom workflows' },
  { icon: ShieldCheck, label: 'Approval stages' },
  { icon: CalendarDays, label: 'Roadmap and releases' },
  { icon: Gauge, label: 'Workload view' },
  { icon: Bell, label: 'Smart notifications' },
  { icon: Paperclip, label: 'File attachments' },
  { icon: Clock, label: 'Time tracking' },
];

const WHAT_YOU_GET: { icon: LucideIcon; tone: Feature['tone']; title: string; text: string }[] = [
  { icon: Rocket, tone: 'indigo', title: 'Sprints and boards', text: 'Backlog, sprint planning, Kanban and burndown reports in one place.' },
  { icon: GitBranch, tone: 'green', title: 'Workflows and approvals', text: 'Your own statuses, role-based transitions and staged sign-offs.' },
  { icon: Gauge, tone: 'amber', title: 'Workload and capacity', text: 'See who is overloaded before the sprint, not after it.' },
  { icon: Bell, tone: 'rose', title: 'Notifications you control', text: 'Mentions, comments, assignments and approvals, each on or off.' },
];

/* No prices are invented here: plans point people to contact Vyuh until real pricing exists. */
const PLANS = [
  {
    name: 'Starter',
    audience: 'Small teams getting organised',
    featured: false,
    points: ['Projects and issues', 'Kanban board', 'Comments and attachments', 'Member roles'],
    cta: 'Sign in to get started',
  },
  {
    name: 'Team',
    audience: 'Teams that run sprints',
    featured: true,
    points: ['Everything in Starter', 'Scrum sprints and reports', 'Roadmaps and releases', 'Workload and capacity'],
    cta: 'Sign in to get started',
  },
  {
    name: 'Organisation',
    audience: 'Several teams, tighter control',
    featured: false,
    points: ['Everything in Team', 'Custom workflows and approvals', 'Admin permission controls', 'Guided setup'],
    cta: 'Sign in to get started',
  },
];

const FAQ_ITEMS = [
  {
    question: 'How do I get an account?',
    answer: 'Accounts are created by your workspace owner or admin. If you need a new workspace for your organisation, contact the Vyuh team and we will set it up.'
  },
  {
    question: 'Can we use Scrum and Kanban together?',
    answer: 'Yes. Issues belong to a project, and the same issues appear in the sprint backlog and on the Kanban board, so teams can pick the view that suits them.'
  },
  {
    question: 'Can we change our statuses?',
    answer: 'Yes. Each project has its own workflow. You can add statuses, choose which transitions are allowed, and add approval stages to the ones that need a sign-off.'
  },
  {
    question: 'Who can manage settings?',
    answer: 'Workspace owners can manage everything. Admins get only the permissions the owner has granted them, such as adding members or managing project settings.'
  },
  {
    question: 'Will we be notified about what matters?',
    answer: 'Notification preferences are per person. You can turn mentions, comments, assignments, issue updates and workflow approvals on or off individually.'
  },
];

/* ------------------------------------------------------------------ */
/*  Small helpers                                                       */
/* ------------------------------------------------------------------ */

function scrollToSection(sectionId: string) {
  document.getElementById(sectionId)?.scrollIntoView({ behavior: 'smooth', block: 'start' });
}

/** Fades a section in the first time it scrolls into view. */
function useRevealOnScroll<T extends HTMLElement>() {
  const elementRef = useRef<T | null>(null);

  useEffect(() => {
    const element = elementRef.current;
    if (!element) return;

    const prefersReducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (prefersReducedMotion || typeof IntersectionObserver === 'undefined') {
      element.classList.add('is-visible');
      return;
    }

    const observer = new IntersectionObserver(
      (entries) => {
        if (entries.some((entry) => entry.isIntersecting)) {
          element.classList.add('is-visible');
          observer.disconnect();
        }
      },
      { threshold: 0.12 }
    );

    observer.observe(element);
    return () => observer.disconnect();
  }, []);

  return elementRef;
}

function Reveal({ children, className = '', id }: { children: React.ReactNode; className?: string; id?: string }) {
  const ref = useRevealOnScroll<HTMLDivElement>();
  return (
    <div ref={ref} id={id} className={`vl-reveal ${className}`.trim()}>
      {children}
    </div>
  );
}

function SectionHeading({ eyebrow, title, text }: { eyebrow: string; title: string; text?: string }) {
  return (
    <header className="vl-section-heading">
      <span className="vl-eyebrow">{eyebrow}</span>
      <h2>{title}</h2>
      {text && <p>{text}</p>}
    </header>
  );
}

/* ------------------------------------------------------------------ */
/*  Page                                                                */
/* ------------------------------------------------------------------ */

export default function MarketingLanding({
  email, password, error, notice, busy,
  onEmailChange, onPasswordChange, onSubmit, heroTone = 'dark'
}: MarketingLandingProps) {
  const [menuOpen, setMenuOpen] = useState(false);
  const [passwordVisible, setPasswordVisible] = useState(false);
  const [activeTeamId, setActiveTeamId] = useState(TEAM_TABS[0].id);
  const [openFaqIndex, setOpenFaqIndex] = useState<number | null>(0);
  const [navScrolled, setNavScrolled] = useState(false);
  const emailInputRef = useRef<HTMLInputElement | null>(null);

  const activeTeam = TEAM_TABS.find((tab) => tab.id === activeTeamId) ?? TEAM_TABS[0];

  useEffect(() => {
    const handleScroll = () => setNavScrolled(window.scrollY > 12);
    handleScroll();
    window.addEventListener('scroll', handleScroll, { passive: true });
    return () => window.removeEventListener('scroll', handleScroll);
  }, []);

  function goToSection(sectionId: string) {
    setMenuOpen(false);
    scrollToSection(sectionId);
  }

  function goToSignIn() {
    setMenuOpen(false);
    scrollToSection('signin');
    window.setTimeout(() => emailInputRef.current?.focus({ preventScroll: true }), 450);
  }

  return (
    <div className="vl-page">
      {/* ---------- Navigation ---------- */}
      <header className={`vl-nav ${navScrolled ? 'is-scrolled' : ''}`}>
        <div className="vl-wide vl-nav-inner">
          <a className="vl-brand" href="#top" onClick={(event) => { event.preventDefault(); window.scrollTo({ top: 0, behavior: 'smooth' }); }}>
            <span className="vl-brand-mark">V</span>
            <span className="vl-brand-name">vyuh</span>
            <span className="vl-brand-tag">Work</span>
          </a>

          <nav className="vl-nav-links" aria-label="Primary">
            {NAV_LINKS.map((link) => (
              <button key={link.target} type="button" onClick={() => goToSection(link.target)}>
                {link.label}
              </button>
            ))}
          </nav>

          <div className="vl-nav-actions">
            <button type="button" className="vl-btn vl-btn-ghost" onClick={goToSignIn}>
              Sign in <ArrowRight size={15} />
            </button>
            <button
              type="button"
              className="vl-menu-toggle"
              aria-label={menuOpen ? 'Close menu' : 'Open menu'}
              aria-expanded={menuOpen}
              onClick={() => setMenuOpen((open) => !open)}
            >
              {menuOpen ? <X size={20} /> : <Menu size={20} />}
            </button>
          </div>
        </div>

        {menuOpen && (
          <div className="vl-mobile-menu">
            {NAV_LINKS.map((link) => (
              <button key={link.target} type="button" onClick={() => goToSection(link.target)}>
                {link.label}
              </button>
            ))}
            <button type="button" className="vl-btn vl-btn-primary" onClick={goToSignIn}>
              Sign in <ArrowRight size={15} />
            </button>
          </div>
        )}
      </header>

      <main id="top">
        {/* ---------- Hero ---------- */}
        <section className={`vl-hero ${heroTone === 'light' ? 'is-light' : ''}`}>
          <div className="vl-hero-glow" aria-hidden="true" />
          <div className="vl-container vl-hero-grid">
            <div className="vl-hero-copy">
              <span className="vl-pill"><Zap size={14} /> Planning, sprints and boards in one workspace</span>
              <h1>
                Good work moves forward when <span className="vl-gradient-text">everyone sees the plan.</span>
              </h1>
              <p className="vl-lead">
                Vyuh brings projects, issues, sprints and approvals together, so your team spends less time
                asking for updates and more time shipping.
              </p>
              <div className="vl-hero-actions">
                <button type="button" className="vl-btn vl-btn-primary vl-btn-lg" onClick={() => goToSection('product')}>
                  Explore the product <ArrowRight size={17} />
                </button>
                <button type="button" className="vl-btn vl-btn-link" onClick={goToSignIn}>
                  Already have an account? Sign in
                </button>
              </div>
              <ul className="vl-hero-checks">
                <li><Check size={15} /> Scrum and Kanban</li>
                <li><Check size={15} /> Custom workflows</li>
                <li><Check size={15} /> Role-based access</li>
              </ul>
            </div>

            {/* Sign-in card: same form, same handlers as before */}
            <div className="vl-signin" id="signin">
              <div className="vl-signin-icon"><ShieldCheck size={22} /></div>
              <span className="vl-eyebrow">Welcome back</span>
              <h2>Sign in to Vyuh</h2>
              <p className="vl-muted">Pick up where your team left off.</p>

              <form onSubmit={onSubmit} className="vl-form">
                <label htmlFor="vl-email">Work email</label>
                <input
                  id="vl-email"
                  ref={emailInputRef}
                  type="email"
                  autoComplete="email"
                  placeholder="you@company.com"
                  value={email}
                  onChange={(event) => onEmailChange(event.target.value)}
                  required
                />

                <label htmlFor="vl-password">Password</label>
                <div className="vl-password-field">
                  <input
                    id="vl-password"
                    type={passwordVisible ? 'text' : 'password'}
                    autoComplete="current-password"
                    placeholder="Your password"
                    value={password}
                    onChange={(event) => onPasswordChange(event.target.value)}
                    required
                  />
                  <button
                    type="button"
                    className="vl-password-toggle"
                    aria-label={passwordVisible ? 'Hide password' : 'Show password'}
                    onClick={() => setPasswordVisible((visible) => !visible)}
                  >
                    {passwordVisible ? <EyeOff size={17} /> : <Eye size={17} />}
                  </button>
                </div>

                {error && <p className="vl-alert vl-alert-error" role="alert">{error}</p>}
                {notice && <p className="vl-alert vl-alert-info" role="status">{notice}</p>}

                <button type="submit" className="vl-btn vl-btn-primary vl-btn-block" disabled={busy}>
                  {busy ? 'Signing in...' : <>Sign in <ArrowRight size={16} /></>}
                </button>
              </form>

              <p className="vl-small">
                Need access? Contact your team. To set up a new workspace, contact Vyuh.
              </p>
              <p className="vl-small vl-signin-foot">
                <Lock size={13} /> Workspace access is protected by sign-in and assigned roles.
              </p>
            </div>
          </div>

          {/* Product preview: a simple board built from real feature names */}
          <div className="vl-container">
            <div className="vl-board" aria-label="Example board, for illustration">
              <div className="vl-board-top">
                <span className="vl-dots" aria-hidden="true"><i /><i /><i /></span>
                <span className="vl-board-path">Project / Release readiness</span>
                <span className="vl-board-status"><i /> On track</span>
              </div>
              <div className="vl-board-columns">
                <BoardColumn title="Planned" count={2} tone="slate" cards={[
                  { key: 'VY-204', tag: 'Product', title: 'Confirm release scope', owner: 'Alex R.' },
                  { key: 'VY-208', tag: 'Design', title: 'Review onboarding flow', owner: 'Kim M.' },
                ]} />
                <BoardColumn title="In progress" count={1} tone="indigo" cards={[
                  { key: 'VY-211', tag: 'Engineering', title: 'Prepare API changes', owner: 'Sam T.', highlight: true },
                ]} />
                <BoardColumn title="In review" count={1} tone="amber" cards={[
                  { key: 'VY-209', tag: 'Quality', title: 'Regression checklist', owner: 'Priya N.' },
                ]} />
                <BoardColumn title="Complete" count={1} tone="green" cards={[
                  { key: 'VY-199', tag: 'Delivery', title: 'Agree on launch date', owner: 'Alex R.' },
                ]} />
              </div>
              <p className="vl-board-note">Example content for illustration</p>
            </div>
          </div>
        </section>

        {/* ---------- Capability strip ---------- */}
        <section className="vl-strip" aria-label="Built-in capabilities">
          <p className="vl-strip-title">Everything built in, no add-ons to stitch together</p>
          <div className="vl-marquee">
            <div className="vl-marquee-track">
              {[...CAPABILITY_PILLS, ...CAPABILITY_PILLS].map((pill, index) => (
                <span className="vl-chip" key={`${pill.label}-${index}`} aria-hidden={index >= CAPABILITY_PILLS.length}>
                  <pill.icon size={16} /> {pill.label}
                </span>
              ))}
            </div>
          </div>
        </section>

        {/* ---------- What do you get ---------- */}
        <section className="vl-section vl-showcase" id="what-you-get">
          <div className="vl-wide">
            <Reveal className="vl-showcase-grid">
              <div className="vl-devices" aria-label="Example of the Vyuh interface, for illustration">
                <div className="vl-tablet">
                  <div className="vl-tablet-head">
                    <b>Sprint 12</b><span className="vl-live"><i /> Active</span>
                  </div>
                  <div className="vl-chart-label">Burndown <small>story points</small></div>
                  <svg viewBox="0 0 320 120" className="vl-chart" role="img" aria-label="Burndown chart trending down">
                    <defs>
                      <linearGradient id="vl-area" x1="0" y1="0" x2="0" y2="1">
                        <stop offset="0%" stopColor="#7c72ff" stopOpacity=".35" />
                        <stop offset="100%" stopColor="#7c72ff" stopOpacity="0" />
                      </linearGradient>
                    </defs>
                    <path d="M10 14 L310 106" className="vl-chart-ideal" />
                    <path d="M10 14 L58 26 L106 34 L154 58 L202 62 L250 84 L310 98 L310 116 L10 116 Z" fill="url(#vl-area)" className="vl-fade" />
                    <path d="M10 14 L58 26 L106 34 L154 58 L202 62 L250 84 L310 98" className="vl-chart-line vl-draw" pathLength={600} />
                    <circle cx="310" cy="98" r="4.5" className="vl-chart-dot" />
                  </svg>
                  <ul className="vl-mini-list">
                    <li><span>VY-211 Prepare API changes</span><em className="tone-indigo">In progress</em></li>
                    <li><span>VY-209 Regression checklist</span><em className="tone-amber">In review</em></li>
                    <li><span>VY-199 Agree on launch date</span><em className="tone-green">Done</em></li>
                  </ul>
                </div>

                <div className="vl-phone">
                  <div className="vl-phone-notch" />
                  <b>My work</b>
                  <div className="vl-phone-card"><small>VY-204</small>Confirm release scope<span>Due Friday</span></div>
                  <div className="vl-phone-card is-alert"><Bell size={13} /> Alex approved your request</div>
                </div>
              </div>

              <div className="vl-showcase-copy">
                <span className="vl-eyebrow">Why Vyuh</span>
                <h2>What do you get?</h2>
                <p className="vl-showcase-lead">One workspace where planning, doing and approving happen together.</p>
                <ul className="vl-get-list vl-stagger">
                  {WHAT_YOU_GET.map((item) => (
                    <li key={item.title}>
                      <span className={`vl-icon-chip round tone-${item.tone}`}><item.icon size={20} /></span>
                      <div><strong>{item.title}</strong><p>{item.text}</p></div>
                    </li>
                  ))}
                </ul>
                <button type="button" className="vl-btn vl-btn-primary vl-btn-lg" onClick={goToSignIn}>
                  Sign in to Vyuh <ArrowRight size={17} />
                </button>
              </div>
            </Reveal>
          </div>
        </section>

        {/* ---------- Why teams switch ---------- */}
        <section className="vl-section vl-section-soft" id="why">
          <div className="vl-container">
            <Reveal>
              <SectionHeading
                eyebrow="Why teams use Vyuh"
                title="Stop chasing updates. Start moving work."
                text="Most delivery problems are visibility problems. Vyuh keeps ownership, status and history in one shared place."
              />
              <div className="vl-before-after vl-stagger">
                {PAIN_POINTS.map((point) => (
                  <article key={point.before} className="vl-before-after-card">
                    <p className="vl-before"><X size={15} /> {point.before}</p>
                    <p className="vl-after"><Check size={15} /> {point.after}</p>
                  </article>
                ))}
              </div>
            </Reveal>
          </div>
        </section>

        {/* ---------- Product features ---------- */}
        <section className="vl-section" id="product">
          <div className="vl-container">
            <Reveal>
              <SectionHeading
                eyebrow="Product"
                title="Everything a delivery team needs, nothing it doesn't"
                text="Six connected areas that share the same issues, so you never copy work between tools."
              />
              <div className="vl-feature-grid vl-stagger">
                {FEATURES.map((feature) => (
                  <article key={feature.title} className="vl-feature-card">
                    <span className={`vl-icon-chip tone-${feature.tone}`}><feature.icon size={20} /></span>
                    <h3>{feature.title}</h3>
                    <p>{feature.text}</p>
                  </article>
                ))}
              </div>
            </Reveal>
          </div>
        </section>

        {/* ---------- How it works ---------- */}
        <section className="vl-section vl-section-dark" id="how-it-works">
          <div className="vl-container">
            <Reveal>
              <SectionHeading
                eyebrow="How it works"
                title="From first sign-in to first sprint in three steps"
                text="No long rollout. Set up the basics, then refine as your team learns what it needs."
              />
              <ol className="vl-steps vl-stagger">
                {STEPS.map((step, index) => (
                  <li key={step.title} className="vl-step">
                    <span className="vl-step-number">{index + 1}</span>
                    <h3>{step.title}</h3>
                    <p>{step.text}</p>
                  </li>
                ))}
              </ol>
            </Reveal>
          </div>
        </section>

        {/* ---------- For teams (tabs) ---------- */}
        <section className="vl-section" id="teams">
          <div className="vl-container">
            <Reveal>
              <SectionHeading
                eyebrow="For teams"
                title="Built for the people who run the work"
                text="Different roles care about different things. Pick yours."
              />
              <div className="vl-tabs" role="tablist" aria-label="Team types">
                {TEAM_TABS.map((tab) => (
                  <button
                    key={tab.id}
                    type="button"
                    role="tab"
                    aria-selected={tab.id === activeTeamId}
                    className={tab.id === activeTeamId ? 'is-active' : ''}
                    onClick={() => setActiveTeamId(tab.id)}
                  >
                    <tab.icon size={16} /> {tab.label}
                  </button>
                ))}
              </div>
              <div className="vl-tab-panel" role="tabpanel">
                <div>
                  <h3>{activeTeam.headline}</h3>
                  <p>{activeTeam.text}</p>
                </div>
                <ul>
                  {activeTeam.points.map((point) => (
                    <li key={point}><Check size={16} /> {point}</li>
                  ))}
                </ul>
              </div>
            </Reveal>
          </div>
        </section>

        {/* ---------- Comparison ---------- */}
        <section className="vl-section vl-section-soft" id="compare">
          <div className="vl-container vl-narrow">
            <Reveal>
              <SectionHeading
                eyebrow="Compared with spreadsheets and chat"
                title="Why a purpose-built tool pays off"
              />
              <div className="vl-compare" role="table" aria-label="Comparison">
                <div className="vl-compare-row vl-compare-head" role="row">
                  <span role="columnheader">What you get</span>
                  <span role="columnheader">Vyuh</span>
                  <span role="columnheader">Sheets and chat</span>
                </div>
                {COMPARISON_ROWS.map((row) => (
                  <div className="vl-compare-row" role="row" key={row.label}>
                    <span role="cell">{row.label}</span>
                    <span role="cell" className={row.vyuh ? 'is-yes' : 'is-no'}>
                      {row.vyuh ? <Check size={18} aria-label="Yes" /> : <Minus size={18} aria-label="No" />}
                    </span>
                    <span role="cell" className={row.sheets ? 'is-yes' : 'is-no'}>
                      {row.sheets ? <Check size={18} aria-label="Yes" /> : <Minus size={18} aria-label="No" />}
                    </span>
                  </div>
                ))}
              </div>
            </Reveal>
          </div>
        </section>

        {/* ---------- Trust ---------- */}
        <section className="vl-section" id="access">
          <div className="vl-container">
            <Reveal>
              <SectionHeading
                eyebrow="Access and control"
                title="The right people, the right access"
                text="Work stays private to your workspace, and you decide who can change what."
              />
              <div className="vl-trust-grid vl-stagger">
                {TRUST_ITEMS.map((item) => (
                  <article key={item.title} className="vl-trust-card">
                    <item.icon size={22} />
                    <h3>{item.title}</h3>
                    <p>{item.text}</p>
                  </article>
                ))}
              </div>
            </Reveal>
          </div>
        </section>

        {/* ---------- Plans ---------- */}
        <section className="vl-section" id="plans">
          <div className="vl-container">
            <Reveal>
              <SectionHeading
                eyebrow="Plans"
                title="Start small, grow when your team does"
                text="Tell us about your team and we will recommend the right setup."
              />
              <div className="vl-plan-grid vl-stagger">
                {PLANS.map((plan) => (
                  <article key={plan.name} className={`vl-plan ${plan.featured ? 'is-featured' : ''}`}>
                    {plan.featured && <span className="vl-plan-badge">Most teams start here</span>}
                    <h3>{plan.name}</h3>
                    <p className="vl-plan-audience">{plan.audience}</p>
                    <ul>
                      {plan.points.map((point) => (
                        <li key={point}><Check size={16} /> {point}</li>
                      ))}
                    </ul>
                    <button
                      type="button"
                      className={`vl-btn ${plan.featured ? 'vl-btn-primary' : 'vl-btn-ghost'} vl-btn-block`}
                      onClick={goToSignIn}
                    >
                      {plan.cta} <ArrowRight size={15} />
                    </button>
                  </article>
                ))}
              </div>
              <p className="vl-plan-note">Pricing is arranged with the Vyuh team. Existing users can sign in above.</p>
            </Reveal>
          </div>
        </section>

        {/* ---------- FAQ ---------- */}
        <section className="vl-section vl-section-soft" id="faq">
          <div className="vl-container vl-narrow">
            <Reveal>
              <SectionHeading eyebrow="FAQ" title="Questions teams ask first" />
              <div className="vl-faq">
                {FAQ_ITEMS.map((item, index) => {
                  const isOpen = openFaqIndex === index;
                  return (
                    <div key={item.question} className={`vl-faq-item ${isOpen ? 'is-open' : ''}`}>
                      <button
                        type="button"
                        aria-expanded={isOpen}
                        onClick={() => setOpenFaqIndex(isOpen ? null : index)}
                      >
                        <span>{item.question}</span>
                        {isOpen ? <Minus size={18} /> : <Plus size={18} />}
                      </button>
                      {isOpen && <p>{item.answer}</p>}
                    </div>
                  );
                })}
              </div>
            </Reveal>
          </div>
        </section>

        {/* ---------- Closing call to action ---------- */}
        <section className="vl-cta">
          <div className="vl-container">
            <Reveal className="vl-cta-card">
              <Clock size={26} />
              <h2>Give your team one plan to work from.</h2>
              <p>Sign in to your workspace, or talk to us about setting one up for your organisation.</p>
              <button type="button" className="vl-btn vl-btn-light vl-btn-lg" onClick={goToSignIn}>
                Sign in to Vyuh <ArrowRight size={17} />
              </button>
            </Reveal>
          </div>
        </section>
      </main>

      {/* ---------- Footer ---------- */}
      <footer className="vl-footer">
        <div className="vl-container vl-footer-inner">
          <div className="vl-brand">
            <span className="vl-brand-mark">V</span>
            <span className="vl-brand-name">vyuh</span>
            <span className="vl-brand-tag">Work</span>
          </div>
          <nav aria-label="Footer">
            {NAV_LINKS.map((link) => (
              <button key={link.target} type="button" onClick={() => goToSection(link.target)}>{link.label}</button>
            ))}
          </nav>
          <p>&copy; {new Date().getFullYear()} Vyuh. All rights reserved.</p>
        </div>
      </footer>
    </div>
  );
}

/* ------------------------------------------------------------------ */
/*  Board preview pieces                                                */
/* ------------------------------------------------------------------ */

type BoardCard = { key: string; tag: string; title: string; owner: string; highlight?: boolean };

function BoardColumn({ title, count, tone, cards }: {
  title: string; count: number; tone: 'slate' | 'indigo' | 'amber' | 'green'; cards: BoardCard[];
}) {
  return (
    <div className="vl-board-column">
      <div className="vl-board-column-head">
        <span><i className={`dot tone-${tone}`} /> {title}</span>
        <b>{count}</b>
      </div>
      {cards.map((card) => (
        <article key={card.key} className={`vl-board-card ${card.highlight ? 'is-highlight' : ''}`}>
          <small>{card.key} &middot; {card.tag}</small>
          <strong>{card.title}</strong>
          <span>Owner &middot; {card.owner}</span>
        </article>
      ))}
    </div>
  );
}