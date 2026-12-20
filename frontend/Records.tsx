import React, { useState } from "react";
import { date } from "./ui";
type RecordRow = Record<string, string | number | boolean | null>;
export function populateEditor(form: HTMLFormElement, row: RecordRow) {
  const values = row.email
    ? {
        name: row.email,
        value: row.role,
        department: row.department,
        skill: row.skill,
        available: row.available ? "yes" : "no",
      }
    : { name: row.priority, value: row.minutes };
  const skills = String(row.additional ?? "")
    .split(",")
    .map((s) => s.trim());
  form.reset();
  for (const [name, value] of Object.entries(values)) {
    const control = form.elements.namedItem(name);
    if (
      control instanceof HTMLInputElement ||
      control instanceof HTMLSelectElement
    )
      control.value = String(value ?? "");
  }
  form
    .querySelectorAll<HTMLInputElement>('input[name="extra"]')
    .forEach((c) => {
      c.checked = skills.includes(c.value);
    });
  form.querySelector<HTMLElement>('[name="value"]')?.focus();
}
export function Records({
  rows,
  edit,
}: {
  rows: RecordRow[];
  edit?: (row: RecordRow) => void;
}) {
  const [page, setPage] = useState(0),
    [search, setSearch] = useState("");
  const keys = Object.keys(rows[0] || {}).filter(
    (k) => !["id", "recipient"].includes(k),
  );
  const filtered = rows.filter((r) =>
    keys.some((k) => String(r[k]).toLowerCase().includes(search.toLowerCase())),
  );
  const last = Math.max(0, Math.ceil(filtered.length / 20) - 1),
    current = Math.min(last, page);
  function display(key: string, v: RecordRow[string]) {
    if (key === "created") return date(String(v));
    if (typeof v === "boolean") return v ? "Yes" : "No";
    return String(v ?? "—");
  }
  return (
    <>
      {rows.length > 8 && (
        <div className="filters">
          <input
            type="search"
            placeholder="Filter entries"
            aria-label="Filter entries"
            onChange={(e) => {
              setPage(0);
              setSearch(e.target.value);
            }}
          />
          <small>{filtered.length} entries</small>
        </div>
      )}
      {filtered.length ? (
        <div className="scroll records">
          <table>
            <thead>
              <tr>
                {keys.map((k) => (
                  <th key={k}>{k.replaceAll("_", " ")}</th>
                ))}
                {edit && <th>Action</th>}
              </tr>
            </thead>
            <tbody>
              {filtered.slice(current * 20, current * 20 + 20).map((r, i) => (
                <tr key={i}>
                  {keys.map((k) => (
                    <td key={k} data-name={k}>
                      {display(k, r[k])}
                    </td>
                  ))}
                  {edit && (
                    <td data-name="Action">
                      <button
                        type="button"
                        aria-label={
                          "Edit " + String(r.email ?? "priority " + r.priority)
                        }
                        onClick={() => edit(r)}
                      >
                        Edit
                      </button>
                    </td>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : (
        <p>No matching entries</p>
      )}
      {last > 0 && (
        <div className="filters">
          <button disabled={current === 0} onClick={() => setPage(current - 1)}>
            Previous
          </button>
          <small>
            {current + 1} of {last + 1}
          </small>
          <button
            disabled={current >= last}
            onClick={() => setPage(current + 1)}
          >
            Next
          </button>
        </div>
      )}
    </>
  );
}
