# Day 8 | Ticket lifecycle

Railway stations jaise status transitions fixed hain. ASSIGNED se direct close valid nahi hai.

## Follow the request

ASSIGNED → IN_PROGRESS → RESOLVED → CLOSED

PENDING_USER se work resume hota hai. Reopen pe owner capacity check hoti hai aur naya SLA cycle start hota hai.

Open [backend/src/main/java/rx/Rules.java](../../backend/src/main/java/rx/Rules.java#L8) and find `next = Map.of`. Read the following section with its caller.

## Alternative

Free-form states simplify editing but allow invalid transitions.

## Common mistake

Pending user ka matlab automatically timer pause nahi hai.

## Exercise

Ek valid aur do invalid state sequences likho.

## Self-assessment

Close the code. Answer these five questions without notes. For each answer, identify the file or example that supports it.

- Who can reopen?

- Why require a solution?

- What happens after closure?

- What is a private note?

- Who checks transitions?

## Answer key

### 36. Who can reopen?

Ticket owner ya authorized admin.

### 37. Why require a solution?

Fix ka record rahe.

### 38. What happens after closure?

Current rules mein next action nahi.

### 39. What is a private note?

Employee se hidden internal investigation detail.

### 40. Who checks transitions?

TicketService.change Rules.next use karta hai.

## Revision

PENDING_USER se work resume hota hai. Reopen pe owner capacity check hoti hai aur naya SLA cycle start hota hai. Pending user ka matlab automatically timer pause nahi hai.
