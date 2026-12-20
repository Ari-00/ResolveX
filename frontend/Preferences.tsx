import React, { useEffect, useState } from "react";
export type Weights = {
  skill: number;
  capacity: number;
  availability: number;
  performance: number;
  version: number;
};
type Profile = { name: string; dark: boolean; alerts: boolean };
export function Preferences({
  profile,
  save,
}: {
  profile: Profile;
  save: (value: object) => void;
}) {
  return (
    <form
      onSubmit={(e) => {
        e.preventDefault();
        const data = new FormData(e.currentTarget);
        save({
          displayName: data.get("name"),
          dark: data.has("dark"),
          alerts: data.has("alerts"),
        });
      }}
    >
      <label>
        Display name
        <input defaultValue={profile.name} name="name" maxLength={70} />
      </label>
      <label className="option">
        <input type="checkbox" name="dark" defaultChecked={profile.dark} />
        Use dark mode by default
      </label>
      <label className="option">
        <input type="checkbox" name="alerts" defaultChecked={profile.alerts} />
        Email me ticket notifications
      </label>
      <button className="primary">Save preferences</button>
    </form>
  );
}
export function Routing({
  initial,
  save,
}: {
  initial: Weights;
  save: (value: Weights) => void;
}) {
  const [value, set] = useState(initial);
  const labels = {
    skill: "Skill match",
    capacity: "Workload capacity",
    availability: "Availability",
    performance: "Resolution history",
  };
  const names = Object.keys(labels) as (keyof typeof labels)[];
  const total = names.reduce((sum, key) => sum + value[key], 0);
  return (
    <form
      onSubmit={(e) => {
        e.preventDefault();
        if (total === 100) save(value);
      }}
    >
      <p>
        Weights must add up to 100%. Unavailable engineers and those at capacity
        are excluded before scoring.
      </p>
      <div className="weights">
        {names.map((key) => (
          <label key={key}>
            {labels[key]} (%)
            <input
              type="number"
              required
              min={0}
              max={100}
              value={value[key]}
              onChange={(e) => set({ ...value, [key]: Number(e.target.value) })}
            />
          </label>
        ))}
      </div>
      <small aria-live="polite">Total {total}%</small>
      <button disabled={total !== 100} className="primary">
        Save routing weights
      </button>
    </form>
  );
}
export function useLiveUpdates(
  active: boolean,
  token: () => string,
  refresh: () => void,
) {
  useEffect(() => {
    if (!active) return;
    let closed = false,
      ws: WebSocket,
      timer: number,
      debounce: number;
    function connect() {
      ws = new WebSocket(
        (location.protocol === "https:" ? "wss://" : "ws://") +
          location.host +
          "/api/v1/live",
      );
      ws.onopen = () => ws.send(token());
      ws.onmessage = (e) => {
        if (e.data === "refresh") {
          clearTimeout(debounce);
          debounce = window.setTimeout(refresh, 180);
        }
      };
      ws.onclose = () => {
        if (!closed) timer = window.setTimeout(connect, 5000);
      };
    }
    connect();
    return () => {
      closed = true;
      clearTimeout(timer);
      clearTimeout(debounce);
      ws.close();
    };
  }, [active]);
}
