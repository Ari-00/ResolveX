import React, { useRef, useState } from "react";
import { Tickets } from "./ui";
type Offer = {
  id: string;
  number: string;
  category: string;
  priority: number;
  version: number;
};
export function Offers({
  rows,
  page,
  go,
  claim,
}: {
  rows: Offer[];
  page: number;
  go: (n: number) => void;
  claim: (o: Offer) => void;
}) {
  return (
    <section>
      <h2>Available to claim</h2>
      {rows?.length ? (
        rows.slice(0, 20).map((o) => (
          <div key={o.id} className="row">
            <span>
              {o.number} · P{o.priority} · {o.category}
            </span>
            <button onClick={() => claim(o)}>Claim and start</button>
          </div>
        ))
      ) : (
        <p>No eligible open tickets.</p>
      )}
      {(page > 0 || rows?.length > 20) && (
        <Pages page={page} go={go} next={rows.length > 20} />
      )}
    </section>
  );
}
function Pages({
  page,
  go,
  next,
}: {
  page: number;
  go: (n: number) => void;
  next: boolean;
}) {
  return (
    <div className="filters">
      <button disabled={page === 0} onClick={() => go(page - 1)}>
        Previous
      </button>
      Page {page + 1}
      <button disabled={!next} onClick={() => go(page + 1)}>
        Next
      </button>
    </div>
  );
}
type Summary = {
  snapshot: string;
  affected: number;
  linked: number;
  unresolved: number;
  state: string;
  owner: string | null;
};
export function Review({
  review,
  page,
  go,
  apply,
}: {
  review: { summary: Summary; rows: any[] };
  page: number;
  go: (n: number) => void;
  apply: (b: Record<string, string>) => Promise<void>;
}) {
  const dialog = useRef<HTMLDialogElement>(null);
  const [pending, set] = useState<{
    summary: Summary;
    note: string;
    value: string;
  }>();
  const [busy, wait] = useState(false);
  if (!review) return null;
  const { summary: s, rows } = review;
  return (
    <>
      <p>
        {s.linked} linked · {s.unresolved} unresolved · {s.affected} affected
        employees
      </p>
      <Tickets rows={rows} />
      <Pages page={page} go={go} next={(page + 1) * 20 < s.linked} />
      {["SUSPECTED", "CONFIRMED"].includes(s.state) && (
        <form
          key={s.state}
          onSubmit={(e) => {
            e.preventDefault();
            const b = new FormData(e.currentTarget);
            set({
              summary: s,
              note: String(b.get("note")),
              value: String(b.get("value")),
            });
            dialog.current?.showModal();
          }}
        >
          <label>
            Decision
            <select name="value">
              {(s.state === "SUSPECTED"
                ? ["CONFIRMED", "REJECTED"]
                : ["UPDATE", "RESOLVED"]
              ).map((v) => (
                <option key={v}>{v}</option>
              ))}
            </select>
          </label>
          <label>
            Update or root cause
            <textarea name="note" required maxLength={7900} />
          </label>
          <button className="primary">Apply decision</button>
        </form>
      )}
      <dialog aria-labelledby="review-title" ref={dialog}>
        {pending && (
          <>
            <h2 id="review-title">Confirm {pending.value.toLowerCase()}</h2>
            <p>{pending.note}</p>
            <p>
              {pending.summary.unresolved} unresolved out of{" "}
              {pending.summary.linked} linked tickets.{" "}
              {pending.summary.affected} affected employees.
            </p>
            {s.snapshot !== pending.summary.snapshot && (
              <p role="alert">
                The incident changed. Cancel and review the latest tickets.
              </p>
            )}
            <div className="filters">
              <button autoFocus onClick={() => dialog.current?.close()}>
                Cancel
              </button>
              <button
                className="primary"
                disabled={busy || s.snapshot !== pending.summary.snapshot}
                onClick={async () => {
                  wait(true);
                  try {
                    await apply({
                      value: pending.value,
                      note: pending.note,
                      snapshot: pending.summary.snapshot,
                    });
                  } finally {
                    wait(false);
                    dialog.current?.close();
                  }
                }}
              >
                Confirm decision
              </button>
            </div>
          </>
        )}
      </dialog>
    </>
  );
}
export function draftKey() {
  let current = "",
    key = "";
  return {
    forDraft: (draft: object) => {
      const value = JSON.stringify(draft);
      if (value !== current) {
        current = value;
        key = crypto.randomUUID();
      }
      return key;
    },
    clear: () => {
      current = "";
      key = "";
    },
  };
}
