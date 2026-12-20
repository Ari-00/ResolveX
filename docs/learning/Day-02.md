# Day 2 | Find the source

Folder ko office ke departments jaisa dekho. HTTP entry Desk mein hai, ticket ka actual decision TicketService mein.

## Follow the request

frontend → Desk → TicketService → PostgreSQL

Controller request padhta hai. Business decision alag rakhne se wahi rule doosri jagah reuse ho sakta hai.

Open [backend/src/main/java/rx/Desk.java](../../backend/src/main/java/rx/Desk.java#L208) and find `@PostMapping("/tickets")`. Read the following section with its caller.

## Alternative

One large controller is quick to start but harder to isolate.

## Common mistake

Har SQL query Desk mein search karne se naya service flow miss hoga.

## Exercise

TicketService.create se Automation.route tak teen calls locate karo.

## Self-assessment

Close the code. Answer these five questions without notes. For each answer, identify the file or example that supports it.

- Where is authorization checked?

- Where do rules live?

- Where is SQL?

- Where are migrations?

- Why separate tests?

## Answer key

### 6. Where is authorization checked?

Access.current session verify karta hai, service role check karti hai.

### 7. Where do rules live?

Rules.java pure priority aur similarity functions rakhta hai.

### 8. Where is SQL?

QueueRepository aur services mein parameterized SQL milega.

### 9. Where are migrations?

backend/src/main/resources/db/migration mein versioned SQL hai.

### 10. Why separate tests?

Production data ko touch kiye bina regressions reproduce karte hain.

## Revision

Controller request padhta hai. Business decision alag rakhne se wahi rule doosri jagah reuse ho sakta hai. Har SQL query Desk mein search karne se naya service flow miss hoga.
