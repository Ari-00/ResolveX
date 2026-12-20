import React, { useState, useEffect, useCallback, useMemo } from "react";
import axios from "axios";
import { Layers, RotateCcw, LogOut, Plus, ShieldCheck, Compass } from "lucide-react";

type DemoRole = "EMPLOYEE" | "ENGINEER" | "ADMIN";

interface DemoSession {
  token: string;
  workspaceId: string;
  role: DemoRole;
  email: string;
  expiresInMinutes?: number;
}

interface DemoTicket {
  id: string;
  number: string;
  title: string;
  description: string;
  category: string;
  department: string;
  priority: number;
  status: string;
  creator: string;
  engineer: string | null;
  deadline: string;
  solution: string | null;
  version: number;
  feedback_rating: number | null;
}

interface DemoHistoryRow {
  id: number;
  actor: string;
  body: string;
  private: boolean;
  created: string;
}

interface DemoIncident {
  id: number;
  title: string;
  category: string;
  severity: number;
  state: string;
  affected: number;
  linked: number;
}

interface DemoMetrics {
  summary: {
    total: number;
    open_count: number;
    resolved_count: number;
    breached_count: number;
    avg_rating: number;
  };
  byStatus: { key: string; count: number }[];
  byCategory: { key: string; count: number }[];
  workload: { key: string; count: number }[];
}

export default function DemoApp({
  initialSession,
  onExit,
}: {
  initialSession: DemoSession;
  onExit: () => void;
}) {
  const [session, setSession] = useState<DemoSession>(initialSession);
  const [tab, setTab] = useState<"tickets" | "new" | "incidents" | "analytics">("tickets");
  const [tickets, setTickets] = useState<DemoTicket[]>([]);
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [detail, setDetail] = useState<{
    ticket: DemoTicket;
    history: DemoHistoryRow[];
    actions: string[];
  } | null>(null);
  const [incidents, setIncidents] = useState<DemoIncident[]>([]);
  const [metrics, setMetrics] = useState<DemoMetrics | null>(null);
  const [toast, setToast] = useState("");
  const [busy, setBusy] = useState(false);
  const [showTour, setShowTour] = useState(true);
  const [q, setQ] = useState("");
  const [statusFilter, setStatusFilter] = useState("");

  const client = useMemo(
    () =>
      axios.create({
        baseURL: "/api/v1/demo",
        headers: {
          Authorization: "Bearer " + session.token,
          "X-Resolve": "1",
        },
      }),
    [session.token],
  );

  const notify = useCallback((m: string) => {
    setToast(m);
    setTimeout(() => setToast(""), 3500);
  }, []);

  const handleAuthError = useCallback(
    (err: unknown, fallbackMsg: string) => {
      const status = (err as { response?: { status?: number } })?.response?.status;
      if (status === 401) {
        onExit();
        return;
      }
      notify(fallbackMsg);
    },
    [notify, onExit],
  );

  const loadTickets = useCallback(async () => {
    const r = await client.get<DemoTicket[]>("/tickets", {
      params: { q, status: statusFilter },
    });
    setTickets(r.data);
  }, [client, q, statusFilter]);

  const loadDetail = useCallback(
    async (id: string) => {
      const r = await client.get("/tickets/" + id);
      setDetail(r.data);
    },
    [client],
  );

  const loadAdmin = useCallback(async () => {
    if (session.role === "ADMIN") {
      const [inc, met] = await Promise.all([
        client.get<DemoIncident[]>("/incidents"),
        client.get<DemoMetrics>("/metrics"),
      ]);
      setIncidents(inc.data);
      setMetrics(met.data);
    } else if (session.role === "ENGINEER") {
      const met = await client.get<DemoMetrics>("/metrics");
      setMetrics(met.data);
    }
  }, [client, session.role]);

  useEffect(() => {
    loadTickets().catch((e) => handleAuthError(e, "Failed to load demo tickets"));
    loadAdmin().catch(() => undefined);
  }, [loadTickets, loadAdmin, handleAuthError]);

  useEffect(() => {
    if (selectedId) {
      loadDetail(selectedId).catch((e) => {
        setSelectedId(null);
        setDetail(null);
        handleAuthError(e, "Could not load ticket details");
      });
    }
  }, [selectedId, loadDetail, handleAuthError]);

  async function switchRole(next: DemoRole) {
    setBusy(true);
    try {
      const r = await client.post<DemoSession>("/switch", { role: next });
      setSession(r.data);
      setTab("tickets");
      setSelectedId(null);
      setDetail(null);
      notify(`Switched to ${next} in your isolated workspace`);
    } catch (e) {
      handleAuthError(e, "Could not switch demo role");
    } finally {
      setBusy(false);
    }
  }

  async function resetDemo() {
    setBusy(true);
    try {
      const r = await client.post<DemoSession>("/reset", {});
      setSession(r.data);
      setSelectedId(null);
      setDetail(null);
      notify("Sample workspace reset to fresh data");
    } catch (e) {
      handleAuthError(e, "Could not reset workspace");
    } finally {
      setBusy(false);
    }
  }

  async function createTicket(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const f = new FormData(e.currentTarget);
    setBusy(true);
    try {
      const r = await client.post<{ id: string; number: string }>("/tickets", {
        title: String(f.get("title") || ""),
        description: String(f.get("description") || ""),
        category: String(f.get("category") || "Network"),
        impact: Number(f.get("impact") || 2),
        urgency: Number(f.get("urgency") || 2),
      });
      notify(`Created ${r.data.number} — weighted routing assigned automatically`);
      setTab("tickets");
      await loadTickets();
      setSelectedId(r.data.id);
    } catch (err: unknown) {
      const status = (err as { response?: { status?: number } })?.response?.status;
      if (status === 401) {
        onExit();
        return;
      }
      notify(
        status === 429
          ? "Demo ticket limit reached (reset to continue)"
          : "Could not create ticket",
      );
    } finally {
      setBusy(false);
    }
  }

  async function doAction(action: string, text = "", value = "") {
    if (!detail) return;
    setBusy(true);
    try {
      await client.post("/tickets/" + detail.ticket.id, {
        action,
        text,
        value,
        version: detail.ticket.version,
      });
      await Promise.all([loadDetail(detail.ticket.id), loadTickets(), loadAdmin()]);
      notify(`Updated: ${action}`);
    } catch (e) {
      handleAuthError(e, "Action rejected (check role or required note)");
    } finally {
      setBusy(false);
    }
  }

  async function reviewInc(id: number, decision: string) {
    setBusy(true);
    try {
      await client.post("/incidents/" + id, {
        decision,
        note:
          decision === "RESOLVED"
            ? "Root cause mitigated in isolated demo workspace."
            : "Reviewed by Demo Admin",
      });
      await Promise.all([loadAdmin(), loadTickets()]);
      notify(`Incident #${id} marked ${decision}`);
    } catch (e) {
      handleAuthError(e, "Incident update failed");
    } finally {
      setBusy(false);
    }
  }

  const btnBase: React.CSSProperties = {
    width: "auto",
    display: "inline-flex",
    alignItems: "center",
    gap: "0.35rem",
    padding: "0.42rem 0.85rem",
    borderRadius: "0.45rem",
    fontSize: "0.82rem",
    fontWeight: 500,
    cursor: "pointer",
    whiteSpace: "nowrap",
  };

  return (
    <div style={{ minHeight: "100vh", background: "var(--soft, #f8f9fb)", color: "var(--ink, #171717)" }}>
      {toast && (
        <aside
          role="status"
          style={{
            position: "fixed",
            bottom: "1rem",
            right: "1rem",
            background: "#4F46E5",
            color: "#fff",
            padding: "0.7rem 1rem",
            borderRadius: "0.5rem",
            zIndex: 50,
            boxShadow: "0 4px 16px rgba(15,23,42,0.18)",
          }}
        >
          {toast}
        </aside>
      )}

      {/* Use div instead of global header/nav/strong to avoid style.css collisions */}
      <div
        role="banner"
        style={{
          display: "flex",
          flexWrap: "wrap",
          gap: "0.75rem",
          alignItems: "center",
          justifyContent: "space-between",
          padding: "0.75rem 1.25rem",
          background: "#fff",
          borderBottom: "1px solid #e5e7eb",
        }}
      >
        <div style={{ display: "flex", alignItems: "center", gap: "0.75rem", flexWrap: "wrap" }}>
          <span style={{ display: "inline-flex", alignItems: "center", gap: "0.45rem", color: "#4F46E5", fontWeight: 700, fontSize: "1.1rem" }}>
            <Layers size={20} /> ResolveX
          </span>
          <span
            style={{
              fontSize: "0.75rem",
              background: "#eef2ff",
              color: "#4338ca",
              padding: "0.22rem 0.6rem",
              borderRadius: "999px",
              display: "inline-flex",
              alignItems: "center",
              gap: "0.3rem",
              fontWeight: 500,
            }}
          >
            <ShieldCheck size={14} /> LIVE DEMO · Isolated Workspace {session.workspaceId.slice(0, 8)}
          </span>
        </div>

        <div style={{ display: "flex", flexWrap: "wrap", gap: "0.4rem", alignItems: "center" }}>
          <span style={{ fontSize: "0.78rem", color: "#64748b", marginRight: "0.2rem" }}>Switch role:</span>
          {(["EMPLOYEE", "ENGINEER", "ADMIN"] as DemoRole[]).map((r) => (
            <button
              key={r}
              type="button"
              disabled={busy || session.role === r}
              className={session.role === r ? "primary" : ""}
              onClick={() => switchRole(r)}
              style={{
                ...btnBase,
                border: session.role === r ? "1px solid #4F46E5" : "1px solid #e2e8f0",
              }}
            >
              {r}
            </button>
          ))}
          <button
            type="button"
            disabled={busy}
            onClick={resetDemo}
            title="Reset workspace"
            style={{ ...btnBase, border: "1px solid #e2e8f0", background: "#fff" }}
          >
            <RotateCcw size={14} /> Reset
          </button>
          <button
            type="button"
            onClick={onExit}
            style={{ ...btnBase, border: "1px solid #e2e8f0", background: "#fff" }}
          >
            <LogOut size={14} /> Exit
          </button>
        </div>
      </div>

      <main style={{ maxWidth: "1180px", margin: "0 auto", padding: "1.25rem" }}>
        {showTour && (
          <div
            style={{
              background: "#eef2ff",
              border: "1px solid #c7d2fe",
              borderRadius: "0.6rem",
              padding: "0.75rem 1rem",
              marginBottom: "1rem",
              display: "flex",
              justifyContent: "space-between",
              alignItems: "center",
              gap: "1rem",
              flexWrap: "wrap",
            }}
          >
            <div style={{ fontSize: "0.84rem", display: "flex", alignItems: "center", gap: "0.5rem", flex: 1, minWidth: "240px" }}>
              <Compass size={16} color="#4F46E5" style={{ flexShrink: 0 }} />
              <span>
                <b>Recruiter Quick Tour:</b> As <b>Employee</b> create a ticket → switch to <b>Engineer</b> to accept & resolve it → switch back to <b>Employee</b> to rate it → switch to <b>Admin</b> to review incidents & analytics. External SMTP emails are disabled in demo mode.
              </span>
            </div>
            <button
              type="button"
              onClick={() => setShowTour(false)}
              style={{ ...btnBase, border: "1px solid #c7d2fe", background: "#fff", color: "#4338ca" }}
            >
              Dismiss
            </button>
          </div>
        )}

        {/* Horizontal tab bar (div avoids global nav 100dvh column rule) */}
        <div role="tablist" style={{ display: "flex", gap: "0.5rem", marginBottom: "1rem", flexWrap: "wrap" }}>
          <button
            type="button"
            role="tab"
            aria-selected={tab === "tickets"}
            className={tab === "tickets" ? "primary" : ""}
            onClick={() => setTab("tickets")}
            style={btnBase}
          >
            Tickets ({tickets.length})
          </button>
          {session.role === "EMPLOYEE" && (
            <button
              type="button"
              role="tab"
              aria-selected={tab === "new"}
              className={tab === "new" ? "primary" : ""}
              onClick={() => setTab("new")}
              style={btnBase}
            >
              <Plus size={15} /> New Ticket
            </button>
          )}
          {session.role === "ADMIN" && (
            <button
              type="button"
              role="tab"
              aria-selected={tab === "incidents"}
              className={tab === "incidents" ? "primary" : ""}
              onClick={() => setTab("incidents")}
              style={btnBase}
            >
              Incidents ({incidents.length})
            </button>
          )}
          {(session.role === "ADMIN" || session.role === "ENGINEER") && (
            <button
              type="button"
              role="tab"
              aria-selected={tab === "analytics"}
              className={tab === "analytics" ? "primary" : ""}
              onClick={() => setTab("analytics")}
              style={btnBase}
            >
              Analytics
            </button>
          )}
        </div>

        {tab === "new" && session.role === "EMPLOYEE" && (
          <section style={{ background: "#fff", padding: "1.25rem", borderRadius: "0.6rem", border: "1px solid #e5e7eb", maxWidth: "600px" }}>
            <h2 style={{ marginTop: 0 }}>Create Ticket (Real Weighted Routing)</h2>
            <form onSubmit={createTicket} style={{ display: "grid", gap: "0.75rem" }}>
              <label>Title <input name="title" required maxLength={150} placeholder="e.g. East wing Wi-Fi dropping" /></label>
              <label>Description <textarea name="description" required maxLength={2000} rows={3} placeholder="Describe the issue..." /></label>
              <label>Category
                <select name="category" defaultValue="Network">
                  <option>Network</option><option>Access</option><option>Hardware</option><option>Software</option>
                </select>
              </label>
              <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "0.75rem" }}>
                <label>Impact (1=High, 3=Low)
                  <select name="impact" defaultValue="2"><option value="1">1 - High</option><option value="2">2 - Medium</option><option value="3">3 - Low</option></select>
                </label>
                <label>Urgency (1=High, 3=Low)
                  <select name="urgency" defaultValue="2"><option value="1">1 - High</option><option value="2">2 - Medium</option><option value="3">3 - Low</option></select>
                </label>
              </div>
              <button className="primary" disabled={busy} style={{ ...btnBase, justifySelf: "start" }}>
                Submit & Auto-Assign
              </button>
            </form>
          </section>
        )}

        {tab === "tickets" && (
          <div style={{ display: "grid", gridTemplateColumns: detail ? "minmax(0, 1fr) minmax(0, 1fr)" : "1fr", gap: "1rem", alignItems: "start" }}>
            <section style={{ background: "#fff", padding: "1rem", borderRadius: "0.6rem", border: "1px solid #e5e7eb" }}>
              <div style={{ display: "flex", gap: "0.5rem", marginBottom: "0.75rem", flexWrap: "wrap" }}>
                <input value={q} onChange={(e) => setQ(e.target.value)} placeholder="Search title or DEMO-#" style={{ flex: 1, minWidth: "150px" }} />
                <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
                  <option value="">All statuses</option>
                  {["OPEN", "ASSIGNED", "IN_PROGRESS", "PENDING_USER", "RESOLVED", "CLOSED", "REOPENED"].map((s) => (
                    <option key={s} value={s}>{s}</option>
                  ))}
                </select>
              </div>
              <div style={{ display: "grid", gap: "0.5rem", maxHeight: "65vh", overflowY: "auto" }}>
                {tickets.map((t) => (
                  <button
                    type="button"
                    key={t.id}
                    onClick={() => setSelectedId(t.id)}
                    style={{
                      textAlign: "left",
                      display: "block",
                      width: "100%",
                      padding: "0.7rem 0.85rem",
                      borderRadius: "0.45rem",
                      border: selectedId === t.id ? "2px solid #4F46E5" : "1px solid #e5e7eb",
                      background: "#fff",
                      cursor: "pointer",
                    }}
                  >
                    <div style={{ display: "flex", justifyContent: "space-between", fontSize: "0.8rem", color: "#475569" }}>
                      <b>{t.number} · P{t.priority}</b>
                      <span>{t.status}</span>
                    </div>
                    <div style={{ fontWeight: 500, marginTop: "0.2rem" }}>{t.title}</div>
                    <div style={{ fontSize: "0.75rem", color: "#64748b", marginTop: "0.2rem" }}>
                      {t.category} · {t.department} · {t.engineer || "Unassigned"}
                    </div>
                  </button>
                ))}
                {!tickets.length && <p>No tickets match your current role and filter.</p>}
              </div>
            </section>

            {detail && (
              <section style={{ background: "#fff", padding: "1rem", borderRadius: "0.6rem", border: "1px solid #e5e7eb" }}>
                <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: "0.5rem" }}>
                  <h2 style={{ margin: 0 }}>{detail.ticket.number}</h2>
                  <button type="button" style={btnBase} onClick={() => { setSelectedId(null); setDetail(null); }}>Close</button>
                </div>
                <p><b>{detail.ticket.title}</b></p>
                <p style={{ fontSize: "0.9rem", color: "#475569" }}>{detail.ticket.description}</p>
                <p style={{ fontSize: "0.8rem" }}>
                  Status: <b>{detail.ticket.status}</b> · Priority: <b>P{detail.ticket.priority}</b> · Assigned: <b>{detail.ticket.engineer || "None"}</b>
                </p>

                <div style={{ display: "flex", flexWrap: "wrap", gap: "0.4rem", margin: "0.75rem 0" }}>
                  {detail.actions.map((a) => (
                    <button
                      type="button"
                      key={a}
                      disabled={busy}
                      className={a === "RESOLVED" ? "primary" : ""}
                      style={btnBase}
                      onClick={() => doAction(a, a === "RESOLVED" ? "Verified fix and restored service in demo workspace." : "")}
                    >
                      {a}
                    </button>
                  ))}
                  {session.role === "EMPLOYEE" && detail.ticket.status === "RESOLVED" && (
                    <button type="button" disabled={busy} style={btnBase} onClick={() => doAction("rate", "", "5")}>
                      Rate 5 ★
                    </button>
                  )}
                </div>

                <form
                  onSubmit={(e) => {
                    e.preventDefault();
                    const fd = new FormData(e.currentTarget);
                    doAction(String(fd.get("kind")), String(fd.get("text")));
                    e.currentTarget.reset();
                  }}
                  style={{ display: "grid", gap: "0.4rem", marginBottom: "1rem" }}
                >
                  <select name="kind" defaultValue="comment">
                    <option value="comment">Public comment</option>
                    {session.role !== "EMPLOYEE" && <option value="note">Private internal note (hidden from Employee)</option>}
                  </select>
                  <textarea name="text" required rows={2} placeholder="Write an update..." />
                  <button type="submit" disabled={busy} style={{ ...btnBase, justifySelf: "start" }}>Post update</button>
                </form>

                <h3 style={{ marginBottom: "0.5rem" }}>Activity timeline</h3>
                <div style={{ display: "grid", gap: "0.4rem", maxHeight: "28vh", overflowY: "auto" }}>
                  {detail.history.map((h) => (
                    <div key={h.id} style={{ padding: "0.45rem 0.65rem", borderRadius: "0.35rem", background: h.private ? "#fef9c3" : "#f8fafc", fontSize: "0.82rem" }}>
                      <b>{h.actor}</b> {h.private && <span>(internal)</span>}
                      <div>{h.body}</div>
                    </div>
                  ))}
                </div>
              </section>
            )}
          </div>
        )}

        {tab === "incidents" && session.role === "ADMIN" && (
          <section style={{ display: "grid", gap: "0.75rem" }}>
            {incidents.map((inc) => (
              <div key={inc.id} style={{ background: "#fff", padding: "1rem", borderRadius: "0.6rem", border: "1px solid #e5e7eb" }}>
                <div style={{ display: "flex", justifyContent: "space-between", flexWrap: "wrap", gap: "0.5rem", alignItems: "center" }}>
                  <div>
                    <b>#{inc.id} · P{inc.severity} · {inc.title}</b>
                    <div style={{ fontSize: "0.8rem", color: "#64748b" }}>
                      {inc.category} · State: <b>{inc.state}</b> · Affected users: {inc.affected} · Linked tickets: {inc.linked}
                    </div>
                  </div>
                  <div style={{ display: "flex", gap: "0.4rem" }}>
                    {inc.state === "SUSPECTED" && (
                      <>
                        <button type="button" className="primary" style={btnBase} onClick={() => reviewInc(inc.id, "CONFIRMED")}>Confirm</button>
                        <button type="button" style={btnBase} onClick={() => reviewInc(inc.id, "REJECTED")}>Reject</button>
                      </>
                    )}
                    {inc.state === "CONFIRMED" && (
                      <button type="button" className="primary" style={btnBase} onClick={() => reviewInc(inc.id, "RESOLVED")}>Bulk Resolve</button>
                    )}
                  </div>
                </div>
              </div>
            ))}
          </section>
        )}

        {tab === "analytics" && metrics && (
          <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(220px, 1fr))", gap: "1rem" }}>
            <section style={{ background: "#fff", padding: "1rem", borderRadius: "0.6rem", border: "1px solid #e5e7eb" }}>
              <h3 style={{ marginTop: 0 }}>Workspace Summary</h3>
              <p>Total tickets: <b>{metrics.summary.total}</b></p>
              <p>Open: <b>{metrics.summary.open_count}</b></p>
              <p>Resolved: <b>{metrics.summary.resolved_count}</b></p>
              <p>SLA breached: <b>{metrics.summary.breached_count}</b></p>
              <p>Avg rating: <b>{metrics.summary.avg_rating} / 5</b></p>
            </section>
            <section style={{ background: "#fff", padding: "1rem", borderRadius: "0.6rem", border: "1px solid #e5e7eb" }}>
              <h3 style={{ marginTop: 0 }}>By Status</h3>
              {metrics.byStatus.map((r) => <p key={r.key}>{r.key}: <b>{r.count}</b></p>)}
            </section>
            <section style={{ background: "#fff", padding: "1rem", borderRadius: "0.6rem", border: "1px solid #e5e7eb" }}>
              <h3 style={{ marginTop: 0 }}>By Category</h3>
              {metrics.byCategory.map((r) => <p key={r.key}>{r.key}: <b>{r.count}</b></p>)}
            </section>
            <section style={{ background: "#fff", padding: "1rem", borderRadius: "0.6rem", border: "1px solid #e5e7eb" }}>
              <h3 style={{ marginTop: 0 }}>Open Workload</h3>
              {metrics.workload.map((r) => <p key={r.key}>{r.key}: <b>{r.count}</b></p>)}
            </section>
          </div>
        )}
      </main>
    </div>
  );
}
