// @vitest-environment jsdom
import React from "react";
import { afterEach, test, expect } from "vitest";
import { cleanup, fireEvent, render } from "@testing-library/react";
import { Records } from "./Records";
afterEach(cleanup);
const rows = Array.from({ length: 22 }, (_, i) => ({
  email: "user" + i + "@rx.test",
  available: i % 2 === 0,
}));
test("Roster pages limit visible rows", () => {
  const ui = render(<Records rows={rows} />);
  expect(ui.queryByText("user21@rx.test")).toBeNull();
  fireEvent.click(ui.getByText("Next"));
  expect(ui.getByText("user21@rx.test")).toBeTruthy();
});
test("Case-insensitive record filter", () => {
  const ui = render(<Records rows={rows} />);
  fireEvent.change(ui.getByLabelText("Filter entries"), {
    target: { value: "USER21@" },
  });
  expect(ui.getByText("user21@rx.test")).toBeTruthy();
  expect(ui.queryByText("user0@rx.test")).toBeNull();
});
test("Empty roster", () =>
  expect(
    render(<Records rows={[]} />).getByText("No matching entries"),
  ).toBeTruthy());
