import React from "react";
import { Link } from "react-router-dom";
export const date = (v: string) =>
  v
    ? new Date(v).toLocaleString("en-US", {
        day: "numeric",
        month: "short",
        hour: "numeric",
        minute: "2-digit",
      })
    : "—";
export function Tickets({ rows }: { rows: any[] }) {
  return rows?.length ? (
    <div className="scroll">
      <table>
        <thead>
          <tr>
            {["Ticket", "Status", "Priority", "Engineer", "SLA due"].map(
              (h) => (
                <th key={h}>{h}</th>
              ),
            )}
          </tr>
        </thead>
        <tbody>
          {rows.slice(0, 20).map((t) => (
            <tr key={t.id}>
              <td>
                <Link to={"/tickets/" + t.id}>
                  <small>{t.number}</small>
                  {t.title}
                </Link>
              </td>
              <td>
                <span className={"tag " + t.status}>
                  {t.status.replace("_", " ")}
                </span>
              </td>
              <td>
                <b className={"p" + t.priority}>P{t.priority}</b>
              </td>
              <td>{t.engineer?.split("@")[0] || "Unassigned"}</td>
              <td>{date(t.deadline)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  ) : (
    <p>No tickets to display</p>
  );
}
export const navigation = (role: string) => [
  "Overview",
  role === "EMPLOYEE"
    ? "My tickets"
    : role === "ADMIN"
      ? "All tickets"
      : "Assigned tickets",
  ...(role === "ADMIN" ? ["Incidents"] : []),
  "Knowledge base",
  "Analytics",
  ...(role === "ADMIN"
    ? ["Team", "Departments", "Categories", "SLA policies", "Audit logs"]
    : []),
  "Settings",
];
