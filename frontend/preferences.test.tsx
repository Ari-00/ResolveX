// @vitest-environment jsdom
import React from "react";
import { afterEach, test, vi, expect } from "vitest";
import { cleanup, fireEvent, render } from "@testing-library/react";
import { Preferences, Routing } from "./Preferences";
afterEach(cleanup);
const initial = {
  skill: 40,
  capacity: 30,
  availability: 20,
  performance: 10,
  version: 0,
};
test("reject invalid total", () => {
  const ui = render(<Routing initial={initial} save={vi.fn()} />);
  fireEvent.change(ui.getByLabelText("Skill match (%)"), {
    target: { value: "30" },
  });
  expect(ui.getByRole("button").hasAttribute("disabled")).toBe(true);
});
test("preserve version on save", () => {
  const save = vi.fn();
  const ui = render(<Routing initial={initial} save={save} />);
  fireEvent.click(ui.getByRole("button"));
  expect(save).toHaveBeenCalledWith(initial);
});
test("opt out of email", () => {
  const save = vi.fn();
  const ui = render(
    <Preferences
      profile={{ dark: false, name: "Alex", alerts: true }}
      save={save}
    />,
  );
  fireEvent.click(ui.getByLabelText("Email me ticket notifications"));
  fireEvent.click(ui.getByRole("button"));
  expect(save).toHaveBeenCalledWith({
    dark: false,
    displayName: "Alex",
    alerts: false,
  });
});
