# Day 1 | Project workflow

Employee ki complaint courier tracking jaisi hai. Ticket number se owner, status aur history dekh sakte ho.

## Follow the request

Employee submits → engineer works → employee verifies

Ek complaint ko har employee ka private record rakho. Common problem ko admin alag incident mein track karta hai.

Open [frontend/main.tsx](../../frontend/main.tsx#L1) and find `New Ticket`. Read the following section with its caller.

## Alternative

One shared email thread loses per-person status.

## Common mistake

Ticket aur incident ko same mat samjho.

## Exercise

Ek VPN ticket ka OPEN se CLOSED tak flow draw karo.

## Self-assessment

Close the code. Answer these five questions without notes. For each answer, identify the file or example that supports it.

- Who creates a ticket?

- Who resolves it?

- Is resolved final?

- What is an incident?

- Why preserve history?

## Answer key

### 1. Who creates a ticket?

Employee apni problem submit karta hai.

### 2. Who resolves it?

Assigned engineer solution note ke saath resolve karta hai.

### 3. Is resolved final?

Employee verify karke close ya seven days ke andar reopen kar sakta hai.

### 4. What is an incident?

Kai related tickets ka common investigation record.

### 5. Why preserve history?

Har employee ka outcome alag verify kar sakte hain.

## Revision

Ek complaint ko har employee ka private record rakho. Common problem ko admin alag incident mein track karta hai. Ticket aur incident ko same mat samjho.
