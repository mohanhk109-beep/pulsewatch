import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { apiRequest, clearToken, getToken, setToken } from './api.js';

function App() {
  const [token, setCurrentToken] = useState(getToken());
  return token ? (
    <Dashboard onLogout={() => { clearToken(); setCurrentToken(null); }} />
  ) : (
    <AuthPage onAuthenticated={(value) => { setToken(value); setCurrentToken(value); }} />
  );
}

function AuthPage({ onAuthenticated }) {
  const [mode, setMode] = useState('login');
  const [form, setForm] = useState({ username: '', email: '', password: '' });
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [error, setError] = useState('');

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setError('');
    setNotice('');
    try {
      if (mode === 'register') {
        await apiRequest('/auth/register', { method: 'POST', body: form });
        setMode('login');
        setNotice('Account created. Sign in with your email and password.');
      } else {
        const result = await apiRequest('/auth/login', {
          method: 'POST',
          body: { email: form.email, password: form.password },
        });
        onAuthenticated(result.accessToken);
      }
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="auth-layout">
      <section className="auth-story">
        <div className="brand-mark">P</div>
        <p className="eyebrow">PULSEWATCH · API OBSERVABILITY</p>
        <h1>Know when your APIs<br />need attention.</h1>
        <p className="story-copy">Availability, latency, and failure history in one clear workspace.</p>
        <div className="story-status"><span className="pulse-dot" /> Monitoring workspace</div>
      </section>
      <section className="auth-panel">
        <div className="auth-card">
          <p className="eyebrow">WELCOME TO PULSEWATCH</p>
          <h2>{mode === 'login' ? 'Sign in' : 'Create your account'}</h2>
          <p className="muted">{mode === 'login' ? 'Use your PulseWatch account to continue.' : 'Start by setting up your developer account.'}</p>
          <form onSubmit={submit} className="form-stack">
            {mode === 'register' && <Field label="Username" value={form.username} onChange={(value) => setForm({ ...form, username: value })} required />}
            <Field label="Email" type="email" value={form.email} onChange={(value) => setForm({ ...form, email: value })} required />
            <Field label="Password" type="password" value={form.password} onChange={(value) => setForm({ ...form, password: value })} minLength={8} required />
            {notice && <p className="notice">{notice}</p>}
            {error && <p className="error-banner">{error}</p>}
            <button className="button button-primary button-wide" disabled={busy}>
              {busy ? 'Please wait…' : mode === 'login' ? 'Sign in' : 'Create account'}
            </button>
          </form>
          <p className="auth-switch">
            {mode === 'login' ? 'New to PulseWatch?' : 'Already registered?'}{' '}
            <button className="text-button" onClick={() => { setError(''); setNotice(''); setMode(mode === 'login' ? 'register' : 'login'); }}>
              {mode === 'login' ? 'Create an account' : 'Sign in'}
            </button>
          </p>
        </div>
      </section>
    </main>
  );
}

function Dashboard({ onLogout }) {
  const [view, setView] = useState('overview');
  const [apis, setApis] = useState([]);
  const [summaries, setSummaries] = useState({});
  const [latest, setLatest] = useState({});
  const [alerts, setAlerts] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [history, setHistory] = useState([]);
  const [aiAnalyses, setAiAnalyses] = useState({});
  const [aiBusyId, setAiBusyId] = useState(null);
  const [selectedApiId, setSelectedApiId] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [apiForm, setApiForm] = useState(emptyApiForm());
  const [editingApiId, setEditingApiId] = useState(null);

  const selectedApi = useMemo(() => apis.find((api) => String(api.id) === String(selectedApiId)), [apis, selectedApiId]);

  const loadDashboard = useCallback(async () => {
    setError('');
    try {
      const loadedApis = await apiRequest('/monitored-apis');
      setApis(loadedApis);
      if (loadedApis.length && !loadedApis.some((api) => String(api.id) === String(selectedApiId))) {
        setSelectedApiId(String(loadedApis[0].id));
      }
      const [summaryEntries, latestEntries, alertsPage, unread] = await Promise.all([
        Promise.all(loadedApis.map(async (api) => [api.id, await apiRequest(`/monitored-apis/${api.id}/analytics`)])),
        Promise.all(loadedApis.map(async (api) => [api.id, await apiRequest(`/monitored-apis/${api.id}/results?size=1`)])),
        apiRequest('/alerts?size=100'),
        apiRequest('/alerts/unread-count'),
      ]);
      setSummaries(Object.fromEntries(summaryEntries));
      setLatest(Object.fromEntries(latestEntries.map(([id, page]) => [id, page.content[0] || null])));
      setAlerts(alertsPage.content);
      setUnreadCount(unread.unreadCount);
    } catch (requestError) {
      setError(requestError.message);
    }
  }, [selectedApiId]);

  useEffect(() => { loadDashboard(); }, [loadDashboard]);

  useEffect(() => {
    if (!selectedApiId) { setHistory([]); return; }
    apiRequest(`/monitored-apis/${selectedApiId}/results?size=30`)
      .then((page) => setHistory([...page.content].reverse()))
      .catch((requestError) => setError(requestError.message));
  }, [selectedApiId, apis]);

  function startNewApi() {
    setEditingApiId(null);
    setApiForm(emptyApiForm());
  }

  function startEditApi(api) {
    setEditingApiId(api.id);
    setApiForm({
      name: api.name,
      url: api.url,
      httpMethod: api.httpMethod,
      monitoringIntervalSeconds: api.monitoringIntervalSeconds,
      timeoutMillis: api.timeoutMillis,
      expectedStatusCode: api.expectedStatusCode,
      enabled: api.enabled,
      confirmWriteMethodMonitoring: api.writeMethodMonitoringConfirmed,
      requestBody: api.requestBody,
      contentType: api.contentType,
    });
    setView('apis');
  }

  async function saveApi(event) {
    event.preventDefault();
    setBusy(true);
    setError('');
    setMessage('');
    try {
      const saved = editingApiId
        ? await apiRequest(`/monitored-apis/${editingApiId}`, { method: 'PUT', body: apiForm })
        : await apiRequest('/monitored-apis', { method: 'POST', body: apiForm });
      setApiForm(emptyApiForm());
      setEditingApiId(null);
      setSelectedApiId(String(saved.id));
      setMessage(editingApiId ? 'API configuration updated.' : 'API configuration created.');
      setView('apis');
      await loadDashboard();
      return true;
    } catch (requestError) {
      setError(requestError.message);
      return false;
    } finally {
      setBusy(false);
    }
  }

  async function manualCheck(api) {
    setBusy(true);
    setError('');
    setMessage('');
    try {
      const result = await apiRequest(`/monitored-apis/${api.id}/checks`, { method: 'POST' });
      setMessage(`${api.name}: ${result.status}${result.httpStatusCode ? ` · HTTP ${result.httpStatusCode}` : ''}`);
      await loadDashboard();
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setBusy(false);
    }
  }

  async function removeApi(api) {
    if (!window.confirm(`Delete “${api.name}” and its monitoring history?`)) return;
    try {
      await apiRequest(`/monitored-apis/${api.id}`, { method: 'DELETE' });
      setMessage('API and its history deleted.');
      await loadDashboard();
    } catch (requestError) {
      setError(requestError.message);
    }
  }

  async function markAlertRead(alertId) {
    try {
      await apiRequest(`/alerts/${alertId}/read`, { method: 'PATCH' });
      await loadDashboard();
    } catch (requestError) {
      setError(requestError.message);
    }
  }

  async function analyzeFailure(result) {
    setAiBusyId(result.id);
    setError('');
    try {
      const analysis = await apiRequest(
        `/monitored-apis/${result.monitoredApiId}/results/${result.id}/analysis`,
        { method: 'POST' },
      );
      setAiAnalyses((current) => ({ ...current, [result.id]: analysis }));
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setAiBusyId(null);
    }
  }

  const results = Object.values(latest).filter(Boolean);
  const healthyCount = results.filter((result) => result.status === 'HEALTHY').length;
  const slowCount = results.filter((result) => result.status === 'SLOW').length;
  const failedCount = results.filter((result) => result.status === 'FAILED').length;
  const averageResponse = results.length
    ? Math.round(results.reduce((sum, result) => sum + (result.responseTimeMs || 0), 0) / results.length)
    : 0;
  const totalChecks = Object.values(summaries).reduce((sum, item) => sum + (item?.totalChecks || 0), 0);
  const successfulChecks = Object.values(summaries).reduce((sum, item) => sum + (item?.successfulChecks || 0), 0);
  const uptime = totalChecks ? ((successfulChecks / totalChecks) * 100).toFixed(1) : '—';

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand"><div className="brand-mark small">P</div><span>PulseWatch</span></div>
        <p className="side-label">WORKSPACE</p>
        <nav className="side-nav">
          <NavButton active={view === 'overview'} onClick={() => setView('overview')} icon="◫" label="Overview" />
          <NavButton active={view === 'apis'} onClick={() => setView('apis')} icon="⌘" label="Monitored APIs" />
          <NavButton active={view === 'history'} onClick={() => setView('history')} icon="◷" label="History" />
          <NavButton active={view === 'alerts'} onClick={() => setView('alerts')} icon="♢" label="Alerts" badge={unreadCount} />
        </nav>
        <div className="sidebar-bottom">
          <div className="user-chip"><div className="avatar">{tokenInitial()}</div><div><strong>Developer</strong><small>PulseWatch account</small></div></div>
          <button className="logout-button" onClick={onLogout}>Sign out</button>
        </div>
      </aside>

      <main className="main-area">
        <header className="topbar">
          <div><p className="eyebrow">API OPERATIONS</p><h1>{viewTitle(view)}</h1></div>
          <div className="top-actions"><span className="live-label"><span className="pulse-dot" /> Service online</span><button className="button button-quiet" onClick={loadDashboard}>↻ Refresh</button></div>
        </header>
        <section className="content-area">
          {error && <div className="error-banner page-message">{error}</div>}
          {message && <div className="notice page-message">{message}<button onClick={() => setMessage('')}>×</button></div>}
          {view === 'overview' && <Overview apis={apis} latest={latest} healthy={healthyCount} slow={slowCount} failed={failedCount} avg={averageResponse} uptime={uptime} totalChecks={totalChecks} alerts={alerts} onViewAlerts={() => setView('alerts')} />}
          {view === 'apis' && <ApiManagement apis={apis} latest={latest} form={apiForm} setForm={setApiForm} busy={busy} editingApiId={editingApiId} onNew={startNewApi} onCancelEdit={() => setEditingApiId(null)} onSave={saveApi} onEdit={startEditApi} onCheck={manualCheck} onDelete={removeApi} />}
          {view === 'history' && <HistoryView apis={apis} selectedApiId={selectedApiId} setSelectedApiId={setSelectedApiId} history={history} aiAnalyses={aiAnalyses} aiBusyId={aiBusyId} onAnalyze={analyzeFailure} />}
          {view === 'alerts' && <AlertsView alerts={alerts} unreadCount={unreadCount} onMarkRead={markAlertRead} onRefresh={loadDashboard} />}
        </section>
      </main>
    </div>
  );
}

function Overview({ apis, latest, healthy, slow, failed, avg, uptime, totalChecks, alerts, onViewAlerts }) {
  const recentFailures = apis.map((api) => ({ api, result: latest[api.id] })).filter(({ result }) => result?.status === 'FAILED').slice(0, 5);
  return (
    <>
      <div className="welcome-row"><div><h2>Good to see you.</h2><p className="muted">Here’s the current health of your monitored endpoints.</p></div><span className="period-pill">All monitored APIs</span></div>
      <div className="stat-grid">
        <StatCard label="Registered APIs" value={apis.length} tone="neutral" hint="Configured endpoints" icon="⌘" />
        <StatCard label="Healthy" value={healthy} tone="green" hint="Latest checks passed" icon="✓" />
        <StatCard label="Slow" value={slow} tone="amber" hint="Above 2 second threshold" icon="◷" />
        <StatCard label="Failed" value={failed} tone="red" hint="Latest checks failed" icon="!" />
      </div>
      <div className="secondary-stats">
        <div className="metric-panel"><span className="metric-icon">↗</span><div><small>Aggregate uptime</small><strong>{uptime}{uptime === '—' ? '' : '%'}</strong><span className="muted">{totalChecks} checks recorded</span></div></div>
        <div className="metric-panel"><span className="metric-icon">◉</span><div><small>Average latest response</small><strong>{avg ? `${avg} ms` : '—'}</strong><span className="muted">Across APIs with results</span></div></div>
      </div>
      <div className="two-column">
        <section className="panel"><div className="panel-heading"><div><h3>Recent failures</h3><p className="muted">Latest known failed checks</p></div><span className="count-pill red-pill">{recentFailures.length}</span></div>
          {recentFailures.length ? <div className="failure-list">{recentFailures.map(({ api, result }) => <div className="failure-row" key={api.id}><StatusDot status="FAILED" /><div className="grow"><strong>{api.name}</strong><small>{result.errorMessage || `HTTP ${result.httpStatusCode}`}</small></div><time>{formatTime(result.checkedAt)}</time></div>)}</div> : <EmptyState title="No current failures" text="Your latest checks are healthy." />}
        </section>
        <section className="panel"><div className="panel-heading"><div><h3>Recent alerts</h3><p className="muted">In-app notifications</p></div><button className="text-button" onClick={onViewAlerts}>View all →</button></div>
          {alerts.length ? <div className="alert-list compact">{alerts.slice(0, 4).map((alert) => <AlertRow key={alert.id} alert={alert} />)}</div> : <EmptyState title="All caught up" text="New failures will appear here." />}
        </section>
      </div>
    </>
  );
}

function ApiManagement({ apis, latest, form, setForm, busy, editingApiId, onNew, onCancelEdit, onSave, onEdit, onCheck, onDelete }) {
  const [showForm, setShowForm] = useState(false);
  useEffect(() => { if (editingApiId) setShowForm(true); }, [editingApiId]);
  return (
    <div className="stack-layout">
      <div className="section-toolbar"><div><h2>Your endpoints</h2><p className="muted">Manage check settings and trigger a check on demand.</p></div><button className="button button-primary" onClick={() => { if (showForm) { setShowForm(false); onCancelEdit(); } else { onNew(); setShowForm(true); } }}>{showForm ? 'Close form' : '+ Add API'}</button></div>
      {showForm && <section className="panel form-panel"><div className="panel-heading"><div><h3>{editingApiId ? 'Edit API' : 'Register an API'}</h3><p className="muted">Monitoring intervals start at 30 seconds.</p></div></div>
        <form className="api-form" onSubmit={async (event) => { if (await onSave(event)) setShowForm(false); }}>
          <Field label="API name" value={form.name} onChange={(value) => setForm({ ...form, name: value })} required />
          <Field label="Endpoint URL" type="url" value={form.url} onChange={(value) => setForm({ ...form, url: value })} placeholder="https://api.example.com/health" required />
          <label className="field"><span>HTTP method</span><select value={form.httpMethod} onChange={(event) => setForm({ ...form, httpMethod: event.target.value })}>{['GET', 'POST', 'PUT', 'PATCH', 'DELETE'].map((method) => <option key={method}>{method}</option>)}</select></label>
          <Field label="Interval (seconds)" type="number" min="30" value={form.monitoringIntervalSeconds} onChange={(value) => setForm({ ...form, monitoringIntervalSeconds: Number(value) })} required />
          <Field label="Timeout (ms)" type="number" min="500" value={form.timeoutMillis} onChange={(value) => setForm({ ...form, timeoutMillis: Number(value) })} required />
          <Field label="Expected status" type="number" min="100" max="599" value={form.expectedStatusCode} onChange={(value) => setForm({ ...form, expectedStatusCode: Number(value) })} required />
          <label className="check-field"><input type="checkbox" checked={form.enabled} onChange={(event) => setForm({ ...form, enabled: event.target.checked })} /><span>Monitoring is enabled for this API.</span></label>
          {form.httpMethod !== 'GET' && <label className="check-field"><input type="checkbox" checked={form.confirmWriteMethodMonitoring} onChange={(event) => setForm({ ...form, confirmWriteMethodMonitoring: event.target.checked })} /><span>I confirm this is a safe test or health-check endpoint for repeated {form.httpMethod} requests.</span></label>}
          <button className="button button-primary" disabled={busy}>{editingApiId ? 'Save changes' : 'Save API'}</button>
        </form>
      </section>}
      {apis.length ? <div className="api-grid">{apis.map((api) => <article className="panel api-card" key={api.id}><div className="api-card-top"><div className="api-method">{api.httpMethod}</div><StatusBadge status={latest[api.id]?.status || 'NO DATA'} /></div><h3>{api.name}</h3><p className="url-text">{api.url}</p><div className="api-meta"><span>Every {api.monitoringIntervalSeconds}s</span><span>Expected {api.expectedStatusCode}</span><span>{api.enabled ? 'Enabled' : 'Paused'}</span></div>{latest[api.id] && <div className="latest-result"><span>Latest response</span><strong>{latest[api.id].responseTimeMs} ms</strong><small>{latest[api.id].httpStatusCode ? `HTTP ${latest[api.id].httpStatusCode}` : latest[api.id].errorMessage}</small></div>}<div className="card-actions"><button className="button button-quiet" disabled={busy} onClick={() => onCheck(api)}>Check now</button><button className="text-button" onClick={() => onEdit(api)}>Edit</button><button className="text-button danger-text" onClick={() => onDelete(api)}>Delete</button></div></article>)}</div> : <div className="panel"><EmptyState title="No APIs registered yet" text="Add a safe health endpoint to start monitoring." /></div>}
    </div>
  );
}

function HistoryView({ apis, selectedApiId, setSelectedApiId, history, aiAnalyses, aiBusyId, onAnalyze }) {
  const dailyMetrics = Object.values(history.reduce((days, result) => {
    const day = new Date(result.checkedAt).toLocaleDateString();
    if (!days[day]) days[day] = { day, checks: 0, available: 0, failed: 0 };
    days[day].checks += 1;
    if (result.status === 'HEALTHY' || result.status === 'SLOW') days[day].available += 1;
    if (result.status === 'FAILED') days[day].failed += 1;
    return days;
  }, {})).map((day) => ({ ...day, uptime: day.checks ? Math.round((day.available / day.checks) * 1000) / 10 : 0 }));
  return (
    <div className="stack-layout">
      <div className="section-toolbar"><div><h2>Monitoring history</h2><p className="muted">Response time and availability results.</p></div><label className="select-inline"><span>API</span><select value={selectedApiId} onChange={(event) => setSelectedApiId(event.target.value)}>{apis.map((api) => <option value={api.id} key={api.id}>{api.name}</option>)}</select></label></div>
      <section className="panel chart-panel"><div className="panel-heading"><div><h3>Response time</h3><p className="muted">Latest {history.length} recorded checks · milliseconds</p></div></div>{history.length ? <div className="chart-wrap"><ResponsiveContainer width="100%" height="100%"><LineChart data={history} margin={{ top: 10, right: 16, bottom: 4, left: 0 }}><CartesianGrid stroke="#e9edf4" vertical={false} /><XAxis dataKey="checkedAt" tickFormatter={formatAxisTime} tickLine={false} axisLine={false} /><YAxis tickLine={false} axisLine={false} width={48} /><Tooltip labelFormatter={(value) => new Date(value).toLocaleString()} formatter={(value) => [`${value} ms`, 'Response']} /><Line type="monotone" dataKey="responseTimeMs" stroke="#4f74e8" strokeWidth={2.5} dot={{ r: 3, fill: '#4f74e8' }} activeDot={{ r: 5 }} /></LineChart></ResponsiveContainer></div> : <EmptyState title="No check history yet" text="Run a manual check or wait for the scheduler." />}</section>
      {dailyMetrics.length > 0 && <div className="chart-grid">
        <section className="panel chart-panel compact-chart"><div className="panel-heading"><div><h3>Availability over time</h3><p className="muted">Daily share of expected responses</p></div></div><div className="chart-wrap"><ResponsiveContainer width="100%" height="100%"><AreaChart data={dailyMetrics}><CartesianGrid stroke="#e9edf4" vertical={false} /><XAxis dataKey="day" tickLine={false} axisLine={false} /><YAxis domain={[0, 100]} unit="%" tickLine={false} axisLine={false} width={48} /><Tooltip formatter={(value) => [`${value}%`, 'Uptime']} /><Area type="monotone" dataKey="uptime" stroke="#36b68b" fill="#36b68b" fillOpacity={0.14} /></AreaChart></ResponsiveContainer></div></section>
        <section className="panel chart-panel compact-chart"><div className="panel-heading"><div><h3>Failure frequency</h3><p className="muted">Failed checks per day</p></div></div><div className="chart-wrap"><ResponsiveContainer width="100%" height="100%"><BarChart data={dailyMetrics}><CartesianGrid stroke="#e9edf4" vertical={false} /><XAxis dataKey="day" tickLine={false} axisLine={false} /><YAxis allowDecimals={false} tickLine={false} axisLine={false} width={36} /><Tooltip /><Bar dataKey="failed" name="Failures" fill="#d65b61" radius={[4, 4, 0, 0]} /></BarChart></ResponsiveContainer></div></section>
      </div>}
      <section className="panel"><div className="panel-heading"><div><h3>Recent checks</h3><p className="muted">Newest results appear first.</p></div></div><div className="table-wrap"><table><thead><tr><th>Checked at</th><th>Status</th><th>HTTP</th><th>Response</th><th>Details / AI analysis</th></tr></thead><tbody>{[...history].reverse().map((item) => <tr key={item.id}><td>{new Date(item.checkedAt).toLocaleString()}</td><td><StatusBadge status={item.status} /></td><td>{item.httpStatusCode || '—'}</td><td>{item.responseTimeMs ?? '—'} ms</td><td className="detail-cell">{item.errorMessage || '—'}{item.status === 'FAILED' && <div><button className="text-button" disabled={aiBusyId === item.id} onClick={() => onAnalyze(item)}>{aiBusyId === item.id ? 'Analyzing…' : aiAnalyses[item.id] ? 'View AI analysis' : 'Analyze with AI'}</button></div>}{aiAnalyses[item.id] && <div className="ai-analysis"><strong>Possible cause</strong><p>{aiAnalyses[item.id].possibleCause}</p><strong>Explanation</strong><p>{aiAnalyses[item.id].explanation}</p><strong>Recommended steps</strong><p>{aiAnalyses[item.id].recommendations}</p><small>AI generated · verify before acting</small></div>}</td></tr>)}</tbody></table></div></section>
    </div>
  );
}

function AlertsView({ alerts, unreadCount, onMarkRead, onRefresh }) {
  return <section className="panel"><div className="panel-heading"><div><h2>Alerts</h2><p className="muted">{unreadCount} unread notifications</p></div><button className="button button-quiet" onClick={onRefresh}>Refresh</button></div>{alerts.length ? <div className="alert-list">{alerts.map((alert) => <div className="alert-item" key={alert.id}><AlertRow alert={alert} /><div className="alert-actions">{!alert.read && <button className="button button-quiet" onClick={() => onMarkRead(alert.id)}>Mark read</button>}</div></div>)}</div> : <EmptyState title="No alerts yet" text="Failure and recovery notifications will show here." />}</section>;
}

function Field({ label, value, onChange, type = 'text', ...props }) {
  return <label className="field"><span>{label}</span><input type={type} value={value} onChange={(event) => onChange(event.target.value)} {...props} /></label>;
}

function NavButton({ active, onClick, icon, label, badge }) {
  return <button className={`nav-button ${active ? 'active' : ''}`} onClick={onClick}><span className="nav-icon">{icon}</span><span>{label}</span>{badge > 0 && <span className="nav-badge">{badge}</span>}</button>;
}

function StatCard({ label, value, hint, tone, icon }) {
  return <div className={`stat-card ${tone}`}><div className="stat-top"><span>{label}</span><span className="stat-icon">{icon}</span></div><strong>{value}</strong><small>{hint}</small></div>;
}

function StatusBadge({ status }) {
  const tone = status === 'HEALTHY' ? 'green' : status === 'SLOW' ? 'amber' : status === 'FAILED' ? 'red' : 'neutral';
  return <span className={`status-badge ${tone}`}><StatusDot status={status} />{status === 'NO DATA' ? 'No data' : status}</span>;
}

function StatusDot({ status }) {
  const tone = status === 'HEALTHY' ? 'green' : status === 'SLOW' ? 'amber' : status === 'FAILED' ? 'red' : '';
  return <span className={`status-dot ${tone}`} />;
}

function AlertRow({ alert }) {
  return <div className={`alert-row ${alert.read ? 'is-read' : ''}`}><span className={`severity-icon ${alert.severity.toLowerCase()}`}>{alert.severity === 'INFO' ? 'i' : '!'}</span><div className="grow"><div className="alert-title"><strong>{alert.monitoredApiName}</strong><span className={`severity-label ${alert.severity.toLowerCase()}`}>{alert.severity}</span>{!alert.read && <span className="unread-dot" />}</div><p>{alert.message}</p><time>{new Date(alert.createdAt).toLocaleString()}</time></div></div>;
}

function EmptyState({ title, text }) {
  return <div className="empty-state"><span className="empty-icon">⌁</span><strong>{title}</strong><p>{text}</p></div>;
}

function emptyApiForm() {
  return { name: '', url: '', httpMethod: 'GET', monitoringIntervalSeconds: 300, timeoutMillis: 5000, expectedStatusCode: 200, enabled: true, confirmWriteMethodMonitoring: false, requestBody: null, contentType: null };
}

function viewTitle(view) {
  return ({ overview: 'Overview', apis: 'Monitored APIs', history: 'Monitoring history', alerts: 'Alerts' })[view];
}

function formatTime(value) {
  return new Date(value).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
}

function formatAxisTime(value) {
  return new Date(value).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
}

function tokenInitial() {
  return 'D';
}

export default App;
