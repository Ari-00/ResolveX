import { Workflow, Failures, Library, Downloads } from "./Operations";
import { Offers, Review, draftKey } from "./Queues";
import { Routing, Preferences, useLiveUpdates } from "./Preferences";
import { Records, populateEditor } from "./Records";
import { ErrorBoundary } from "./ErrorBoundary";
import React, { useState, useEffect, Suspense, lazy } from "react";
const DemoApp = lazy(() => import("./DemoApp"));
import { createRoot } from "react-dom/client";
import {
  BrowserRouter,
  Link,
  useNavigate,
  useLocation,
} from "react-router-dom";
import {
  QueryClient,
  QueryClientProvider,
  useQuery,
} from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { z } from "zod";
import {
  AreaChart,
  Area,
  ResponsiveContainer,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
} from "recharts";
import {
  Layers,
  LayoutDashboard,
  Inbox,
  TriangleAlert,
  BookOpen,
  ChartSpline,
  Users,
  Building,
  Tags,
  Timer,
  History,
  Settings,
  PanelLeft,
  Bell,
  Moon,
  Plus,
  Search,
  ArrowRight,
  Clock,
  CheckCircle,
  Ticket,
  Activity,
  LogOut,
} from "lucide-react";
import axios from "axios";
import { Tickets, navigation, date } from "./ui";
import "@fontsource-variable/inter";
import "./style.css";
const api = axios.create({ baseURL: "/api/v1", headers: { "X-Resolve": "1" } }),
  client = new QueryClient({
    defaultOptions: { queries: { retry: false, refetchInterval: 30000 } },
  });
let refresh: Promise<any> | undefined;
function authorize(t: string) {
  api.defaults.headers.common.Authorization = "Bearer " + t;
}
function renew() {
  return (refresh ??= api
    .post("/auth/refresh", {})
    .then((r) => {
      if (!r.data?.token) return Promise.reject(new Error("unauthenticated"));
      authorize(r.data.token);
    })
    .finally(() => (refresh = undefined)));
}
api.interceptors.response.use(
  (r) => r,
  async (e) => {
    let c = e.config;
    if (e.response?.status === 401 && !c.url.startsWith("/auth") && !c.tried) {
      c.tried = true;
      await renew();
      delete c.headers.Authorization;
      return api(c);
    }
    throw e;
  },
);
const logo = (
  <strong>
    <Layers />
    ResolveX
  </strong>
);
const paths = [
  "",
  "tickets",
  "incidents",
  "articles",
  "analytics",
  "team",
  "departments",
  "categories",
  "policies",
  "audit",
  "settings",
  "notifications",
];
const icons = [
  LayoutDashboard,
  Inbox,
  TriangleAlert,
  BookOpen,
  ChartSpline,
  Users,
  Building,
  Tags,
  Timer,
  History,
  Settings,
  Bell,
];
const statuses = [
  "OPEN",
  "ASSIGNED",
  "IN_PROGRESS",
  "PENDING_USER",
  "RESOLVED",
  "CLOSED",
  "REOPENED",
];
function App() {
  const nav = useNavigate(),
    loc = useLocation(),
    [path, id] = loc.pathname.slice(1).split("/");
  const editor = React.useRef<HTMLFormElement>(null);
  const [keys] = useState(draftKey);
  const [offerPage, offerGo] = useState(0);
  const [linkPage, linkGo] = useState(0);
  useEffect(() => {
    linkGo(0);
    offerGo(0);
    keys.clear();
  }, [loc.pathname, keys]);
  const [ready, login] = useState<boolean | null>(null),
    [mode, setMode] = useState("login"),
    [msg, say] = useState(""),
    [mini, toggle] = useState(false),
    [q, search] = useState(""),
    [status, filter] = useState(""),
    [p, priority] = useState("0"),
    [page, go] = useState(0),
    [due, sort] = useState(false),
    [range, dates] = useState(["", ""]),
    [busy, wait] = useState(false),
    [demoSession, setDemoSession] = useState<any>(null);
  const { register, handleSubmit } = useForm();
  useEffect(() => {
    renew()
      .then(() => login(true))
      .catch(() => login(false));
    document.onkeydown = (e) => {
      if ((e.metaKey || e.ctrlKey) && e.key === "k") {
        e.preventDefault();
        document.getElementById("search")?.focus();
      }
    };
  }, []);
  useEffect(() => {
    if (msg) {
      let x = setTimeout(() => say(""), 4500);
      return () => clearTimeout(x);
    }
  }, [msg]);
  useEffect(() => {
    document.querySelector("h1")?.focus();
    go(0);
  }, [loc.pathname]);
  const useRead = (url: string, enabled = true) =>
    useQuery({
      queryKey: [url],
      queryFn: async () => (await api.get(url)).data,
      enabled: !!ready && enabled,
    });
  const me = useRead("/me"),
    m = me.data,
    u = m?.user,
    admin = u?.role === "ADMIN",
    employee = u?.role === "EMPLOYEE",
    home = !path || path === "analytics",
    list = path === "tickets" && !id;
  const metrics = useRead(
      "/metrics?from=" +
        (range[0] || "2000-01-01") +
        "&to=" +
        (range[1] || "2100-01-01"),
      home,
    ),
    a = metrics.data;
  const [category, setCategory] = useState("");
  const [order, setOrder] = useState("newest");
  const [logPage, logGo] = useState(0);
  const [failurePage, failGo] = useState(0);
  useEffect(() => {
    logGo(0);
    failGo(0);
  }, [path]);
  const failures = useRead(
    "/delivery-failures?page=" + failurePage,
    admin && path === "notifications",
  );
  const tickets = useRead(
    "/tickets?" +
      new URLSearchParams({
        q: list ? q : "",
        status: list ? status : "",
        priority: list ? p : "0",
        page: list ? String(page) : "0",
        due: String(!list || due),
        category: list ? category : "",
        sort: list ? order : "newest",
      }),
    home || list,
  );
  const detail = useRead("/tickets/" + id, path === "tickets" && !!id),
    d = path === "tickets" && id ? detail.data : undefined,
    t = d?.ticket;
  const resource = useRead(
      "/resources/" +
        (home ? "incidents" : path) +
        (["notifications", "audit"].includes(path) ? "?page=" + logPage : ""),
      home
        ? admin
        : [
            "notifications",
            "team",
            "articles",
            "audit",
            "policies",
            "incidents",
          ].includes(path),
    ),
    rows = resource.data;
  const offers = useRead(
    "/offers?page=" + offerPage,
    list && u?.role === "ENGINEER",
  );
  const linked = useRead(
    "/incidents/" + id + "/review?page=" + linkPage,
    path === "incidents" && !!id,
  );
  const timeline = useRead(
    "/incidents/" + id + "/history",
    admin && path === "incidents" && !!id,
  );
  useLiveUpdates(
    !!u,
    () => String(api.defaults.headers.common.Authorization).slice(7),
    () => client.invalidateQueries(),
  );
  useEffect(() => {
    if (m?.profile) document.body.classList.toggle("dark", m.profile.dark);
  }, [m?.profile?.dark]);
  async function run(fn: () => Promise<any>) {
    if (busy) return;
    wait(true);
    try {
      await fn();
      await client.invalidateQueries();
    } catch (e: any) {
      say(
        (
          {
            401: "Check your email and password.",
            409: "Record changed or action unavailable. Refresh and try again.",
            403: "Access denied.",
            429: "Too many attempts. Try again later.",
          } as any
        )[e.response?.status] ||
          "Could not save. Check the fields and try again.",
      );
      client.invalidateQueries();
    } finally {
      wait(false);
    }
  }
  const toast = msg && <aside role="status">{msg}</aside>;
  if (ready === null) return <p>Opening workspace…</p>;
  if (demoSession)
    return (
      <Suspense fallback={<p>Loading isolated demo workspace…</p>}>
        <DemoApp
          initialSession={demoSession}
          onExit={() => setDemoSession(null)}
        />
      </Suspense>
    );
  async function startDemo(role: "EMPLOYEE" | "ENGINEER" | "ADMIN") {
    if (busy) return;
    wait(true);
    try {
      const r = await axios.post("/api/v1/demo/start", { role });
      setDemoSession(r.data);
    } catch {
      say("Could not start live demo. Try again shortly.");
    } finally {
      wait(false);
    }
  }
  if (!ready)
    return (
      <div className="login" style={{ flexWrap: "wrap", gap: "1.5rem", alignItems: "stretch", justifyContent: "center" }}>
        {toast}
        <form
          key={mode}
          onSubmit={handleSubmit((b) =>
            run(async () => {
              if (mode !== "reset" && !z.email().safeParse(b.email).success) {
                say("Enter a valid email");
                return;
              }
              let r = await api.post("/auth/" + mode, b);
              if (mode === "login") {
                authorize(r.data.token);
                login(true);
              } else {
                say(
                  mode === "forgot"
                    ? "Check your inbox for a code."
                    : "Password changed",
                );
                setMode(mode === "forgot" ? "reset" : "login");
              }
            }),
          )}
        >
          {logo}
          <h1>
            {mode === "login"
              ? "Sign in to your workspace"
              : mode === "forgot"
                ? "Request a reset code"
                : "Reset password"}
          </h1>
          {mode === "reset" ? (
            <label>
              Reset code
              <input required {...register("code")} />
            </label>
          ) : (
            <label>
              Work email
              <input required type="email" {...register("email")} />
            </label>
          )}
          {mode !== "forgot" && (
            <label>
              Password
              <input
                required
                minLength={mode === "reset" ? 12 : 1}
                type="password"
                {...register("password")}
              />
            </label>
          )}
          <button disabled={busy} className="primary">
            {mode === "login" ? "Sign in" : "Continue"}
            <ArrowRight />
          </button>
          <button
            type="button"
            onClick={() => setMode(mode === "login" ? "forgot" : "login")}
          >
            {mode === "login" ? "Forgot password?" : "Back to sign in"}
          </button>
        </form>
        <section
          aria-label="Explore the live demo"
          style={{
            background: "#fff",
            border: "1px solid #e2e8f0",
            borderRadius: "0.75rem",
            padding: "1.75rem",
            width: "min(360px, 100%)",
            display: "flex",
            flexDirection: "column",
            gap: "0.75rem",
            justifyContent: "center",
          }}
        >
          {logo}
          <h2 style={{ margin: 0 }}>Explore the Live Demo</h2>
          <p style={{ margin: 0, fontSize: "0.875rem", color: "#475569" }}>
            Try the real Spring Boot + PostgreSQL backend with weighted routing,
            SLA tracking, and incident review in an isolated 30-minute workspace.
          </p>
          <button type="button" className="primary" disabled={busy} onClick={() => startDemo("EMPLOYEE")}>
            Continue as Employee
          </button>
          <button type="button" disabled={busy} onClick={() => startDemo("ENGINEER")}>
            Continue as Engineer
          </button>
          <button type="button" disabled={busy} onClick={() => startDemo("ADMIN")}>
            Continue as Admin
          </button>
          <small style={{ color: "#64748b", fontSize: "0.75rem" }}>
            No registration required · Temporary isolated sample workspace · External email disabled
          </small>
        </section>
      </div>
    );
  const all = [
      me,
      metrics,
      tickets,
      detail,
      resource,
      offers,
      failures,
      linked,
      timeline,
    ],
    err = all.find((x) => x.isError && x.isEnabled);
  const retry = (
    <section>
      <p>Unable to load this view.</p>
      <button onClick={() => err?.refetch()}>Retry</button>
      <button onClick={() => location.reload()}>Reconnect</button>
    </section>
  );
  if (!u) return err ? retry : <p>Loading account…</p>;
  const labels = navigation(u.role),
    index = paths.indexOf(path),
    title =
      path === "new"
        ? "New ticket"
        : t
          ? t.number
          : labels.find((l) => route(l) === path) ||
            (path === "notifications"
              ? "Notifications"
              : index < 0
                ? "Page not found"
                : "Unauthorized");
  function route(l: string) {
    return paths[
      [
        "Overview",
        "tickets",
        "Incidents",
        "Knowledge base",
        "Analytics",
        "Team",
        "Departments",
        "Categories",
        "SLA policies",
        "Audit logs",
        "Settings",
      ].indexOf(l.endsWith("tickets") ? "tickets" : l)
    ];
  }
  function form(
    button: string,
    fields: any,
    submit: (b: any) => Promise<any>,
    editable = false,
  ) {
    return (
      <form
        ref={editable ? editor : undefined}
        onSubmit={(e) => {
          e.preventDefault();
          const f = e.currentTarget,
            b = Object.fromEntries(new FormData(f));
          run(async () => {
            if (f.elements.namedItem("extra"))
              b.skills = new FormData(f).getAll("extra").join(",");
            await submit(b);
            f.reset();
            say("Saved");
          });
        }}
      >
        {fields}
        <button className="primary" disabled={busy}>
          {button}
        </button>
      </form>
    );
  }
  const field = (name: string, label: string, options?: any[], val?: any) => (
    <label>
      {label}
      {options ? (
        <select name={name} required defaultValue={val}>
          {options.map((x) => (
            <option key={x}>{x}</option>
          ))}
        </select>
      ) : name === "description" || name === "text" ? (
        <textarea required name={name} maxLength={8000} />
      ) : (
        <input name={name} defaultValue={val} required maxLength={150} />
      )}
    </label>
  );
  const manage = (kind: string, b: any) => api.post("/resources/" + kind, b);
  const change = (action: string, b = {}) =>
    api.post("/tickets/" + id, { action, version: t.version, ...b });
  const signout = () =>
    run(async () => {
      await api.post("/auth/logout", {});
      location.replace("/");
    });
  const newTicket = employee && path !== "new" && (
    <Link className="primary" to="/new">
      <Plus />
      New ticket
    </Link>
  );
  const summary = a?.summary,
    incident = rows?.find((r: any) => String(r.id) === id);
  function panel(name: string, children: any) {
    return (
      <section>
        <h2>{name}</h2>
        {children}
      </section>
    );
  }
  function chart(key: string) {
    return a.volume.length ? (
      <ResponsiveContainer width="100%" height={210}>
        <AreaChart data={a.volume}>
          <CartesianGrid vertical={false} stroke="#8882" />
          <XAxis
            dataKey="day"
            tickFormatter={(x) => x.slice(5)}
            tickLine={false}
            axisLine={false}
          />
          <YAxis width={30} axisLine={false} tickLine={false} />
          <Tooltip />
          <Area
            type="monotone"
            dataKey={key}
            stroke="#4F46E5"
            strokeWidth={2}
            fill="#4F46E515"
            dot={{ r: 3 }}
          />
        </AreaChart>
      </ResponsiveContainer>
    ) : (
      <p>No activity in this period</p>
    );
  }
  function bars(data: any[], key: string) {
    return data.length ? (
      data.map((r) => (
        <div className="bar" key={r[key]}>
          <span>
            {key === "priority" ? "P" : ""}
            {r[key] || "Unassigned"}
          </span>
          <progress value={r.total} max={Math.max(1, summary.total)} />
          <b>{r.total}</b>
        </div>
      ))
    ) : (
      <p>No records yet</p>
    );
  }
  const incidentList = rows?.slice(0, home ? 4 : undefined).map((i: any) => (
    <Link className="row" key={i.id} to={"/incidents/" + i.id}>
      <b className="p1">P{i.severity}</b>
      {i.title}
      <small>
        {i.affected} affected · {i.state}
      </small>
    </Link>
  ));
  return (
    <div className={mini ? "shell mini" : "shell"}>
      {toast}
      <nav>
        {logo}
        <small>Workspace</small>
        {labels.map((l) => {
          let r = route(l),
            Icon = icons[paths.indexOf(r)];
          return (
            <Link
              title={l}
              key={l}
              className={path === r ? "active" : ""}
              to={"/" + r}
              onClick={() => {
                search("");
                if (innerWidth < 800) toggle(false);
              }}
            >
              <Icon />
              {l}
            </Link>
          );
        })}
        <footer>
          <small>Signed in as</small>
          {m.profile?.name || u.email}
          <small>{u.role}</small>
        </footer>
      </nav>
      <div className="body">
        <header>
          <button aria-label="Toggle navigation" onClick={() => toggle(!mini)}>
            <PanelLeft />
          </button>
          <span>Service desk　 /　 {title}</span>
          <div className="search">
            <Search />
            <input
              id="search"
              placeholder="Search tickets    Ctrl K"
              value={q}
              onChange={(e) => {
                search(e.target.value);
                go(0);
                if (!list) nav("/tickets");
              }}
            />
          </div>
          <Link aria-label="Notifications" to="/notifications">
            <Bell />
          </Link>
          <button
            aria-label="Switch theme"
            onClick={() => document.body.classList.toggle("dark")}
          >
            <Moon />
          </button>
          <details>
            <summary>{u.email.slice(0, 2).toUpperCase()}</summary>
            <section>
              <Link to="/settings">{u.email}</Link>
              <button onClick={signout}>
                <LogOut />
                Sign out
              </button>
            </section>
          </details>
        </header>
        <main key={loc.pathname}>
          <div className="heading">
            <h1 tabIndex={-1}>{title}</h1>
            {newTicket}
          </div>
          {err ? (
            retry
          ) : all.some((x) => x.isLoading) ? (
            <section className="animate-pulse">Loading workspace…</section>
          ) : (
            <>
              {home && a && (
                <>
                  {path && (
                    <div className="filters">
                      {["From", "Through"].map((l, i) => (
                        <label key={l}>
                          {l}
                          <input
                            type="date"
                            value={range[i]}
                            onChange={(e) =>
                              dates(
                                range.map((v, n) =>
                                  n === i ? e.target.value : v,
                                ),
                              )
                            }
                          />
                        </label>
                      ))}
                      <Downloads
                        download={(format) =>
                          run(async () => {
                            const result = await api.get("/reports/" + format, {
                              params: {
                                from: range[0] || "2000-01-01",
                                to: range[1] || "2100-01-01",
                              },
                              responseType: "blob",
                            });
                            const link = document.createElement("a");
                            link.href = URL.createObjectURL(result.data);
                            link.download =
                              format === "tickets"
                                ? "tickets.csv"
                                : "metrics." + format;
                            link.click();
                            setTimeout(
                              () => URL.revokeObjectURL(link.href),
                              3000,
                            );
                          })
                        }
                      />
                    </div>
                  )}
                  <div className="stats">
                    {[
                      ["Total tickets", summary.total, Ticket],
                      ["Open tickets", summary.open, Activity],
                      [
                        "Avg. resolution",
                        summary.hours == null ? "—" : summary.hours + " h",
                        Clock,
                      ],
                      [
                        "SLA compliance",
                        summary.compliance == null
                          ? "—"
                          : summary.compliance + "%",
                        CheckCircle,
                      ],
                    ].map(([l, v, I]) => (
                      <section key={l}>
                        <div>
                          <I />
                          {l}
                        </div>
                        <h3>{v}</h3>
                      </section>
                    ))}
                  </div>
                  <div className="columns">
                    {panel("Ticket volume", chart("total"))}
                    {panel(
                      "Priority distribution",
                      bars(a.priority, "priority"),
                    )}
                  </div>
                  {path ? (
                    <>
                      <div className="columns">
                        {panel("Resolution time · hours", chart("hours"))}
                        {panel("By category", bars(a.categories, "category"))}
                      </div>
                      {panel(
                        "Performance",
                        <p>
                          {summary.resolved} resolved ·{" "}
                          {summary.response ?? "—"} min to first response ·{" "}
                          {summary.reopen ?? "—"}% reopened ·{" "}
                          {summary.satisfaction ?? "—"} / 5 satisfaction ·{" "}
                          {summary.incidents} incidents
                        </p>,
                      )}
                    </>
                  ) : (
                    <>
                      {panel(
                        "Upcoming deadlines",
                        <Tickets rows={tickets.data?.slice(0, 5)} />,
                      )}
                      {admin &&
                        panel(
                          "Recent incidents",
                          rows?.length ? incidentList : <p>No incidents</p>,
                        )}
                    </>
                  )}
                  {!employee &&
                    panel("Engineer workload", bars(a.workload, "engineer"))}
                </>
              )}
              {list && u.role === "ENGINEER" && (
                <Offers
                  rows={offers.data}
                  page={offerPage}
                  go={offerGo}
                  claim={(o) =>
                    run(async () => {
                      await api.post("/offers/" + o.id, { version: o.version });
                      nav("/tickets/" + o.id);
                    })
                  }
                />
              )}
              {list && (
                <section>
                  <div className="filters">
                    <select
                      aria-label="Ticket category"
                      value={category}
                      onChange={(e) => {
                        setCategory(e.target.value);
                        go(0);
                      }}
                    >
                      <option value="">All categories</option>
                      {m.categories.map((x: string) => (
                        <option key={x}>{x}</option>
                      ))}
                    </select>
                    <select
                      aria-label="Sort tickets"
                      disabled={due}
                      value={order}
                      onChange={(e) => {
                        setOrder(e.target.value);
                        go(0);
                      }}
                    >
                      {[
                        "newest",
                        "oldest",
                        "deadline",
                        "priority",
                        "title",
                      ].map((x) => (
                        <option value={x} key={x}>
                          {x}
                        </option>
                      ))}
                    </select>
                    <select
                      aria-label="Status"
                      value={status}
                      onChange={(e) => {
                        filter(e.target.value);
                        go(0);
                      }}
                    >
                      <option value="">All statuses</option>
                      {statuses.map((x) => (
                        <option key={x}>{x}</option>
                      ))}
                    </select>
                    <select
                      aria-label="Priority"
                      value={p}
                      onChange={(e) => {
                        priority(e.target.value);
                        go(0);
                      }}
                    >
                      <option value="0">All priorities</option>
                      {[1, 2, 3, 4].map((x) => (
                        <option value={x} key={x}>
                          P{x}
                        </option>
                      ))}
                    </select>
                    <button
                      onClick={() => {
                        sort(!due);
                        go(0);
                      }}
                    >
                      {due ? "Show all" : "Open by deadline"}
                    </button>
                  </div>
                  <Tickets rows={tickets.data} />
                  <div className="filters">
                    <button disabled={!page} onClick={() => go(page - 1)}>
                      Previous
                    </button>
                    {page + 1}
                    <button
                      disabled={tickets.data?.length < 21}
                      onClick={() => go(page + 1)}
                    >
                      Next
                    </button>
                  </div>
                </section>
              )}
              {path === "new" &&
                employee &&
                panel(
                  "Request IT support",
                  form(
                    "Submit ticket",
                    <>
                      {field("title", "Subject")}
                      {field("description", "Description")}
                      {field("category", "Category", m.categories)}
                      {field("impact", "Impact · 1 highest", [1, 2, 3], 2)}
                      {field("urgency", "Urgency · 1 highest", [1, 2, 3], 2)}
                    </>,
                    async (b) => {
                      let r = await api.post("/tickets", b, {
                        headers: { "Idempotency-Key": keys.forDraft(b) },
                      });
                      keys.clear();
                      nav("/tickets/" + r.data.id);
                    },
                  ),
                )}
              {t && (
                <div className="columns">
                  <div>
                    {panel(
                      t.title,
                      <>
                        <p>{t.description}</p>
                        {d.files.map((f: any) => (
                          <button
                            key={f.id}
                            onClick={async () => {
                              let link = document.createElement("a");
                              link.href = URL.createObjectURL(
                                (
                                  await api.get(
                                    "/tickets/" + id + "/files/" + f.id,
                                    { responseType: "blob" },
                                  )
                                ).data,
                              );
                              link.download = f.id + "." + f.ext;
                              link.click();
                            }}
                          >
                            Download {f.ext}
                          </button>
                        ))}
                        {form(
                          "Attach",
                          <input
                            required
                            aria-label="File"
                            type="file"
                            name="file"
                            accept=".png,.jpg,.pdf"
                          />,
                          (b) => api.postForm("/tickets/" + id + "/files", b),
                        )}
                      </>,
                    )}
                    {panel(
                      "Conversation & activity",
                      <>
                        {d.history.map((h: any) => (
                          <article key={h.id}>
                            <small>
                              {h.actor} · {date(h.created)}{" "}
                              {h.private ? "· Internal" : ""}
                            </small>
                            {h.body}
                          </article>
                        ))}
                        {form(
                          "Send",
                          <>
                            {field(
                              "action",
                              "Visibility",
                              employee
                                ? ["comment"]
                                : ["comment", "note", "request"],
                            )}
                            {field("text", "Message")}
                          </>,
                          (b) => change(b.action, b),
                        )}
                      </>,
                    )}
                  </div>
                  <div>
                    {panel(
                      "Ticket details",
                      <>
                        {[
                          "status",
                          "priority",
                          "engineer",
                          "category",
                          "department",
                          "created",
                          "deadline",
                          "resolved",
                        ].map((k) => (
                          <p key={k}>
                            <small>{k}</small>
                            {["created", "deadline", "resolved"].includes(k)
                              ? date(t[k])
                              : t[k] || "—"}
                          </p>
                        ))}
                        {!t.resolved && <Countdown value={t.deadline} />}
                        <Workflow
                          actions={d.actions}
                          apply={(action, text) =>
                            run(() => change(action, { text }))
                          }
                        />
                      </>,
                    )}
                    {admin &&
                      !t.resolved &&
                      panel(
                        "Administration",
                        <>
                          {form(
                            "Assign",
                            field("value", "Engineer", m.engineers),
                            (b) => change("assign", b),
                          )}
                          {form(
                            "Override priority",
                            <>
                              {field("value", "Priority", [1, 2, 3, 4])}
                              {field("text", "Reason")}
                            </>,
                            (b) => change("priority", b),
                          )}
                        </>,
                      )}
                    {employee &&
                      t.resolved &&
                      panel(
                        "Feedback",
                        form(
                          "Rate",
                          field("value", "Rating", [5, 4, 3, 2, 1]),
                          (b) => change("rate", b),
                        ),
                      )}
                  </div>
                </div>
              )}
              {path === "incidents" &&
                admin &&
                (id
                  ? incident &&
                    panel(
                      incident.title,
                      <>
                        <p>
                          {incident.state} · {incident.affected} affected ·{" "}
                          {date(incident.created)} · {incident.owner_email}{" "}
                          {incident.root_cause}
                        </p>
                        <Review
                          key={id}
                          review={linked.data}
                          page={linkPage}
                          go={linkGo}
                          apply={(b) =>
                            run(async () => {
                              await manage(path, { name: id, ...b });
                              say("Incident updated");
                            })
                          }
                        />
                        <h2>Incident timeline</h2>
                        {timeline.data?.map((event: any) => (
                          <article key={event.id}>
                            <small>
                              {date(event.created)} � {event.actor}
                            </small>
                            {event.decision} � {event.body}
                          </article>
                        ))}
                      </>,
                    )
                  : panel(
                      "Major incidents",
                      rows?.length ? incidentList : "No incidents",
                    ))}
              {path === "articles" && (
                <>
                  {panel("Knowledge library", <Library rows={rows} id={id} />)}
                  {!employee &&
                    panel(
                      "Submit for review",
                      form(
                        "Submit",
                        <>
                          {field("name", "Title")}
                          {field("text", "Article")}
                        </>,
                        (b) => manage(path, { name: b.name, value: b.text }),
                      ),
                    )}
                  {admin &&
                    rows
                      ?.filter((r: any) => !r.published)
                      .map((r: any) => (
                        <button
                          key={r.id}
                          onClick={() =>
                            run(() => manage("publish", { name: String(r.id) }))
                          }
                        >
                          Publish {r.title}
                        </button>
                      ))}
                </>
              )}
              {admin &&
                ["departments", "categories"].includes(path) &&
                panel(
                  title,
                  <>
                    {m[path].join(" · ")}
                    {form("Add", field("name", "Name"), (b) => manage(path, b))}
                  </>,
                )}
              {admin &&
                path === "team" &&
                panel(
                  "Create or update by email",
                  form(
                    "Save user",
                    <>
                      {field("name", "Email")}
                      {field("value", "Role", [
                        "EMPLOYEE",
                        "ENGINEER",
                        "ADMIN",
                      ])}
                      {field("department", "Department", m.departments)}
                      {field("skill", "Primary skill", m.categories)}
                      <fieldset>
                        <legend>Additional skills</legend>
                        {m.categories.map((cat: string) => (
                          <label className="option" key={cat}>
                            <input type="checkbox" name="extra" value={cat} />
                            {cat}
                          </label>
                        ))}
                      </fieldset>
                      {field("available", "Available", ["yes", "no"])}
                    </>,
                    (b) => manage(path, b),
                    true,
                  ),
                )}
              {admin &&
                path === "policies" &&
                panel(
                  "Resolution targets",
                  form(
                    "Save target",
                    <>
                      {field("name", "Priority", [1, 2, 3, 4])}
                      {field("value", "Minutes")}
                    </>,
                    (b) => manage(path, b),
                    true,
                  ),
                )}
              {path === "notifications" && admin && (
                <>
                  <Failures
                    rows={failures.data}
                    retry={(f, reason, decision) =>
                      run(async () => {
                        await api.post(
                          "/delivery-failures/" +
                            f.id +
                            (decision === "received" ? "/acknowledge" : ""),
                          {
                            confirmedMissing: decision === "missing",
                            reason,
                            replays: f.replays,
                          },
                        );
                        say(
                          decision === "received"
                            ? "Delivery acknowledged"
                            : "Delivery queued",
                        );
                      })
                    }
                  />
                  {(failurePage > 0 || failures.data?.length > 20) && (
                    <div className="filters">
                      <button
                        disabled={!failurePage}
                        onClick={() => failGo(failurePage - 1)}
                      >
                        Previous failures
                      </button>
                      <button
                        disabled={failures.data.length < 21}
                        onClick={() => failGo(failurePage + 1)}
                      >
                        More failures
                      </button>
                    </div>
                  )}
                </>
              )}
              {["audit", "notifications"].includes(path) && rows && (
                <section>
                  <Records key={path + logPage} rows={rows.slice(0, 20)} />
                  <div className="filters">
                    <button
                      disabled={!logPage}
                      onClick={() => logGo(logPage - 1)}
                    >
                      Previous
                    </button>
                    {logPage + 1}
                    <button
                      disabled={rows.length < 21}
                      onClick={() => logGo(logPage + 1)}
                    >
                      Next
                    </button>
                  </div>
                </section>
              )}
              {["policies", "team"].includes(path) &&
                rows &&
                panel(
                  title,
                  <Records
                    key={path}
                    rows={rows}
                    edit={
                      admin
                        ? (row) => {
                            if (editor.current)
                              populateEditor(editor.current, row);
                          }
                        : undefined
                    }
                  />,
                )}
              {admin &&
                path === "team" &&
                m.routing &&
                panel(
                  "Assignment scoring",
                  <Routing
                    key={m.routing.version}
                    initial={m.routing}
                    save={(weights) =>
                      run(async () => {
                        await api.put("/routing", weights);
                        say("Routing saved");
                      })
                    }
                  />,
                )}
              {path === "settings" &&
                m.profile &&
                panel(
                  "Preferences",
                  <Preferences
                    profile={m.profile}
                    save={(profile) =>
                      run(async () => {
                        await api.put("/profile", profile);
                        say("Preferences saved");
                      })
                    }
                  />,
                )}
              {path === "settings" &&
                panel(
                  "Profile",
                  <>
                    <p>
                      {u.email} · {u.department} · {u.role}
                    </p>
                    <button onClick={signout}>Sign out</button>
                  </>,
                )}
            </>
          )}
        </main>
      </div>
    </div>
  );
}
function Countdown({ value }: any) {
  let [now, set] = useState(Date.now());
  useEffect(() => {
    let i = setInterval(() => set(Date.now()), 1000);
    return () => clearInterval(i);
  }, []);
  let s = Math.floor((Date.parse(value) - now) / 1000);
  return (
    <p>
      {s < 0
        ? "Overdue"
        : Math.floor(s / 3600) +
          "h " +
          (Math.floor(s / 60) % 60) +
          "m " +
          (s % 60) +
          "s remaining"}
    </p>
  );
}
createRoot(document.getElementById("root")!).render(
  <ErrorBoundary>
    <BrowserRouter>
      <QueryClientProvider client={client}>
        <App />
      </QueryClientProvider>
    </BrowserRouter>
  </ErrorBoundary>,
);
