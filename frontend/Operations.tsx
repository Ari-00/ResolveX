import React, { useRef, useState } from "react";
import { Link } from "react-router-dom";
import { date } from "./ui";
export function Workflow({
  actions,
  apply,
}: {
  actions: string[];
  apply: (action: string, text: string) => Promise<void>;
}) {
  const [action, choose] = useState(""),
    dialog = useRef<HTMLDialogElement>(null);
  return (
    <>
      <div className="filters">
        {actions
          .filter((a) => a !== "ASSIGNED")
          .map((a) => (
            <button
              key={a}
              onClick={() => {
                choose(a);
                dialog.current?.showModal();
              }}
            >
              {a}
            </button>
          ))}
      </div>
      <dialog ref={dialog} aria-labelledby="state-heading">
        <form
          key={action}
          onSubmit={(e) => {
            e.preventDefault();
            const text = String(
              new FormData(e.currentTarget).get("text") || "",
            );
            dialog.current?.close();
            apply(action, text);
          }}
        >
          <h2 id="state-heading">
            Change status to {action.replaceAll("_", " ").toLowerCase()}?
          </h2>
          {action === "RESOLVED" && (
            <label>
              Resolution notes
              <textarea autoFocus name="text" required maxLength={8000} />
            </label>
          )}
          <div className="filters">
            <button type="button" onClick={() => dialog.current?.close()}>
              Cancel
            </button>
            <button className="primary">Confirm status</button>
          </div>
        </form>
      </dialog>
    </>
  );
}
type Failure = {
  id: number;
  stage: string;
  failed: string;
  replays: number;
  attempts: number;
};
export function Failures({
  rows,
  retry,
}: {
  rows: Failure[];
  retry: (f: Failure, reason: string, decision: string) => void;
}) {
  return (
    <section>
      <h2>Failed deliveries</h2>
      {!rows?.length ? (
        <p>No pending failures</p>
      ) : (
        rows.slice(0, 20).map((f) => (
          <details key={f.id}>
            <summary>
              #{f.id} · {f.stage} · {date(f.failed)}
            </summary>
            <p>
              Publication failures {f.attempts} · Replays {f.replays}. Check the
              mailbox before retrying. SMTP may have accepted an earlier
              delivery.
            </p>
            <form
              onSubmit={(e) => {
                e.preventDefault();
                const form = new FormData(e.currentTarget);
                retry(
                  f,
                  String(form.get("reason")),
                  String(form.get("decision") || "retry"),
                );
              }}
            >
              <label>
                Review reason
                <input name="reason" required maxLength={256} />
              </label>
              {f.stage === "UNCERTAIN" ? (
                <>
                  <label>
                    Mailbox verification
                    <select required name="decision" defaultValue="">
                      <option value="" disabled>
                        Verify with recipient first
                      </option>
                      <option value="received">
                        Received — confirm without sending
                      </option>
                      <option value="missing">Confirmed missing — retry</option>
                    </select>
                  </label>
                  <button className="primary">Save decision</button>
                </>
              ) : (
                <button className="primary">Retry delivery</button>
              )}
            </form>
          </details>
        ))
      )}
    </section>
  );
}
export function Library({ rows, id }: { rows: any[]; id?: string }) {
  const [s, search] = useState("");
  if (id) {
    const item = rows.find((r) => String(r.id) === id);
    return (
      <>
        <Link to="/articles">Back to library</Link>
        {item ? (
          <article>
            <h2>{item.title}</h2>
            <small>{item.author}</small>
            <p>{item.body}</p>
          </article>
        ) : (
          <p>Article unavailable</p>
        )}
      </>
    );
  }
  const match = rows.filter((r) =>
    (r.title + " " + r.body).toLowerCase().includes(s.toLowerCase()),
  );
  return (
    <>
      <input
        type="search"
        aria-label="Find articles"
        placeholder="Find articles"
        value={s}
        onChange={(e) => search(e.target.value)}
      />
      {match.length ? (
        match.map((r) => (
          <Link key={r.id} className="row" to={"/articles/" + r.id}>
            {r.title}
            <small>{r.published ? "Published" : "Draft"}</small>
          </Link>
        ))
      ) : (
        <p>No matching articles</p>
      )}
    </>
  );
}
export function Downloads({
  download,
}: {
  download: (format: string) => void;
}) {
  return (
    <>
      {[
        ["pdf", "Download PDF"],
        ["csv", "Export CSV"],
        ["tickets", "Ticket CSV"],
      ].map(([format, label]) => (
        <button key={format} onClick={() => download(format)}>
          {label}
        </button>
      ))}
    </>
  );
}
