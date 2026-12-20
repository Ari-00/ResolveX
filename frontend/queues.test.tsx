// @vitest-environment jsdom
import React from "react";
import { afterEach, expect, test, vi } from "vitest";
import { cleanup, fireEvent, render } from "@testing-library/react";
import { draftKey, Offers, Review } from "./Queues";
import { MemoryRouter } from "react-router-dom";
afterEach(cleanup);
test("key survives failed submission until edited or cleared", () => {
  const k = draftKey();
  const id = k.forDraft({ title: "A" });
  expect(k.forDraft({ title: "A" })).toBe(id);
  const edited = k.forDraft({ title: "B" });
  expect(edited).not.toBe(id);
  k.clear();
  expect(k.forDraft({ title: "B" })).not.toBe(edited);
});
test("claim passes observed version", () => {
  const claim = vi.fn();
  const o = { id: "a", number: "RX", priority: 2, version: 3, category: "IT" };
  const view = render(
    <Offers rows={[o]} page={0} go={() => {}} claim={claim} />,
  );
  fireEvent.click(view.getByRole("button"));
  expect(claim).toHaveBeenCalledWith(o);
});
test("next page includes last five of 25", () => {
  const go = vi.fn();
  const view = render(
    <MemoryRouter>
      <Review
        page={0}
        go={go}
        apply={vi.fn()}
        review={{
          rows: [],
          summary: {
            linked: 25,
            affected: 5,
            unresolved: 24,
            state: "CONFIRMED",
            owner: "x",
            snapshot: "one",
          },
        }}
      />
    </MemoryRouter>,
  );
  fireEvent.click(view.getByText("Next"));
  expect(go).toHaveBeenCalledWith(1);
});

import { populateEditor, Records } from "./Records";
test("editing a second user clears stale skills and focuses role", () => {
  const rows = [
    { email: "a", role: "ENGINEER", additional: "Network" },
    { email: "b", role: "EMPLOYEE", additional: null },
  ];
  const v = render(
    <>
      <form aria-label="editor">
        <input name="name" />
        <input name="value" />
        <input type="checkbox" name="extra" value="Network" />
      </form>
      <Records
        rows={rows}
        edit={(row) =>
          populateEditor(v.getByRole("form") as HTMLFormElement, row)
        }
      />
    </>,
  );
  fireEvent.click(v.getByText("a").closest("tr")!.querySelector("button")!);
  expect((v.getByRole("checkbox") as HTMLInputElement).checked).toBe(true);
  fireEvent.click(v.getByRole("button", { name: "Edit b" }));
  expect((v.getByRole("checkbox") as HTMLInputElement).checked).toBe(false);
  expect(document.activeElement).toBe(v.getByDisplayValue("EMPLOYEE"));
});

import { Failures } from "./Operations";
test("uncertain mail requires mailbox verification", () => {
  const retry = vi.fn();
  const row = {
    id: 1,
    stage: "UNCERTAIN",
    failed: "2026-01-01",
    replays: 0,
    attempts: 0,
  };
  const v = render(<Failures rows={[row]} retry={retry} />);
  fireEvent.click(v.getByText(/UNCERTAIN/));
  fireEvent.change(v.getByLabelText("Review reason"), {
    target: { value: "Mailbox checked" },
  });
  const decision = v.getByRole("combobox") as HTMLSelectElement;
  expect(decision.checkValidity()).toBe(false);
  fireEvent.change(decision, { target: { value: "received" } });
  fireEvent.click(v.getByRole("button", { name: "Save decision" }));
  expect(retry).toHaveBeenCalledWith(row, "Mailbox checked", "received");
});
