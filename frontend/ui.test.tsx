// @vitest-environment jsdom
import React from "react";
import { test, expect } from "vitest";
import { render } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { navigation, Tickets } from "./ui";
test("employee excludes audit", () =>
  expect(navigation("EMPLOYEE")).not.toContain("Audit logs"));
test("engineer queue", () =>
  expect(navigation("ENGINEER")).toContain("Assigned tickets"));
test("admin controls", () =>
  expect(navigation("ADMIN")).toContain("SLA policies"));
test("empty results", () =>
  expect(
    render(<Tickets rows={[]} />).getByText("No tickets to display"),
  ).toBeTruthy());
test("ticket destination", () =>
  expect(
    render(
      <MemoryRouter>
        <Tickets rows={[{ id: "abc", title: "Printer", status: "OPEN" }]} />
      </MemoryRouter>,
    )
      .getByRole("link")
      .getAttribute("href"),
  ).toBe("/tickets/abc"));
