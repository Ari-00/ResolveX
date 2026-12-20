# Day 11 | SLA and concurrency

Deadline alarm clock jaisi hai. Duplicate alarm avoid karne ke liye stage record hota hai.

## Follow the request

75% engineer → 90% admin too → 100% breach

Ticket cycle aur threshold ka unique record duplicate scan se bachata hai. ClaimService version guard ek claimant ko jeetne deta hai.

Open [backend/src/main/java/rx/Automation.java](../../backend/src/main/java/rx/Automation.java#L207) and find `public void scan`. Read the following section with its caller.

## Alternative

Polling is easier to recover than one in-memory timer per ticket.

## Common mistake

Scheduler ki exact second delivery assume mat karo.

## Exercise

10 baje P1 ticket ke 3 alert times calculate karo.

## Self-assessment

Close the code. Answer these five questions without notes. For each answer, identify the file or example that supports it.

- First warning?

- When does admin hear?

- Why inject Clock?

- Why optimistic locking?

- How is race tested?

## Answer key

### 51. First warning?

10:45 scheduled threshold.

### 52. When does admin hear?

90 percent aur 100 percent par.

### 53. Why inject Clock?

Real wait ke bina time boundary test hoti hai.

### 54. Why optimistic locking?

Stale writes prevent hoti hain.

### 55. How is race tested?

Do eligible logins se parallel claim, ek success ek conflict.

## Revision

Ticket cycle aur threshold ka unique record duplicate scan se bachata hai. ClaimService version guard ek claimant ko jeetne deta hai. Scheduler ki exact second delivery assume mat karo.
