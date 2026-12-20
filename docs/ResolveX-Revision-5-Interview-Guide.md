# ResolveX Revision 5 interview guide

Practice the questions in English. Explain the answers aloud in Hinglish, then repeat them in English. Use docs/INTERVIEW-PREPARATION.md for additional English explanations.

## Project workflow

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

## Find the source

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

## React and TypeScript

### 11. What is a prop?

Parent se aaya rows ya retry input.

### 12. Why type the row?

Field mismatch build time pe pakad sakte hain.

### 13. Why a callback?

UI ko network implementation se alag rakhta hai.

### 14. Why a key?

React ko list mein stable record identity milti hai.

### 15. What is a controlled input?

Uski value React state se aati hai. Is form mein FormData bhi use hota hai.

## Java and Spring

### 16. What is dependency injection?

Spring constructor ko required objects deta hai.

### 17. What is a record?

Draft jaise input ka concise data carrier.

### 18. Why use a transaction?

Half-created ticket se bachne ke liye.

### 19. What does rollback cover?

Database changes, pehle deliver hua SMTP mail nahi.

### 20. Why validate fields?

Invalid impact priority calculation tak na pahunche.

## REST requests

### 21. What is POST used for?

Ticket create ya workflow action bhejne ke liye.

### 22. Why HTTP 409?

Saved version ya request details conflict karti hain.

### 23. What is GET?

Existing data read karne ki request.

### 24. Why use UUID?

Client request ko unique identifier milta hai.

### 25. How does retry work?

Same input same key se server original ticket identify karta hai.

## PostgreSQL

### 26. What is a primary key?

Row ki unique identity.

### 27. Why a foreign key?

Child ko valid parent se jodta hai.

### 28. What is an index?

Selected rows tak faster access ka structure.

### 29. What does Flyway do?

Schema updates version order mein apply karta hai.

### 30. How to test upgrade?

Disposable copy par old records seed karke next migration verify karo.

## Login and roles

### 31. Authentication?

Identity verify karna.

### 32. Authorization?

Kaunsa action allow hai decide karna.

### 33. Why hash passwords?

Plain password database mein store na ho.

### 34. Why check expiry?

Old token indefinite access na de.

### 35. Why close sockets?

Role change ke baad live access bhi band hona chahiye.

## Ticket lifecycle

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

## Routing algorithm

### 41. Why cap at 20?

Ek engineer par unlimited open work na aaye.

### 42. What if tied?

Lower load phir email order.

### 43. Why configure weights?

Team priorities change ho sakti hain.

### 44. Is selection always fair?

Skill preference specialist par extra load daal sakti hai.

### 45. What if nobody qualifies?

Ticket open pool mein reh sakta hai.

## Grouping incidents

### 46. Why a time window?

Purani unrelated complaints exclude hoti hain.

### 47. How many reporters?

Default five distinct reporters in ten minutes.

### 48. What is precision?

Predicted matches mein correct fraction.

### 49. What is recall?

Actual positives mein detect hua fraction.

### 50. Why human review?

Similar symptoms ki causes alag ho sakti hain.

## SLA and concurrency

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

## Messaging

### 56. Why an outbox?

Ticket transaction ke saath durable notification record.

### 57. Why broker confirms?

Publication acceptance verify karne ke liye.

### 58. Why UNCERTAIN?

SMTP accept aur DB commit ke beech failure possible hai.

### 59. Can replay duplicate?

Haan, incorrect manual verification se.

### 60. Why Redis fallback?

Cache down ho tab bhi database authoritative hai.

## Deployment and monitoring

### 61. What is an image?

Run karne ke liye packaged application.

### 62. What is a volume?

Container ke bahar persistent data storage.

### 63. Why loopback?

Test ports ko laptop tak restrict karta hai.

### 64. What does Grafana do?

Time series ko panels mein dikhata hai.

### 65. What is readiness?

Service expected request handle kar sakti hai.

## Performance testing

### 66. Why warm up?

Cache aur JVM startup effect kam karne ke liye.

### 67. Why monitor generator?

Same laptop ki CPU shared hai.

### 68. Why drain?

Pending work API ke baad bhi ho sakta hai.

### 69. What is regression?

Comparable test mein pehle se worse result.

### 70. Does coverage prove correctness?

Nahi, assertions aur negative cases bhi chahiye.

## Demo rehearsal

### 71. Why this project?

Support ownership, deadlines aur related incidents ek jagah track karne ke liye.

### 72. Why modular monolith?

Single deployment aur shared transaction boundary practical hai.

### 73. What did you contribute?

Apne actual design, review aur testing contributions honestly describe karo.

### 74. What is the hardest failure?

SMTP outcome aur DB commit mismatch ko explain karo.

### 75. What would you improve?

Measured bottleneck aur independent labels se shuru karo.
## 30 seconds

ResolveX manages employee support requests from submission through verification. It uses Spring Boot, PostgreSQL and React. The engineering focus is ownership under concurrent claims, understandable routing, safe grouping of related incidents and notification recovery.

Hinglish mein, employee issue report karta hai, engineer solution deta hai aur admin delays aur related complaints monitor karta hai. Main demo mein dikhaunga ki duplicate claims aur uncertain email delivery ko system kaise handle karta hai.

## One minute

Start with the short introduction. Then add the following.

A department-scoped routing policy ranks available engineers. Similar titles from five distinct reporters can trigger an administrator review. A stale review cannot silently resolve newly linked tickets. I can demonstrate how an SMTP rollback is reconciled without immediately sending a second email. The local tests use synthetic data and have separate functional and latency criteria.

Hinglish mein, suitable engineer select karne ke liye pehle eligibility aur phir score check hota hai. Paanch alag employees related issue report karein toh admin review kar sakta hai. Agar review ke baad data badal jaaye toh fresh confirmation chahiye. Email ka result unclear ho toh admin pehle delivery verify karta hai.

## Three-minute walkthrough

| Time | English talking point | Hinglish practice |
|---|---|---|
| 0–30 s | Show one VPN ticket and its owner. | Ek employee ki complaint aur ticket number dikhao. |
| 30–60 s | Show how impact and urgency determine priority. | P1 ka deadline aur priority matrix samjhao. |
| 60–90 s | Describe the routing score and optimistic concurrency. | Do claims mein ek winner aur ek 409 kyun hai batao. |
| 90–120 s | Explain cosine similarity, location checks and admin review. | Similar words ko final proof kyun nahi maan sakte, example do. |
| 120–150 s | Walk through the outbox and uncertain SMTP state. | Inbox check kiye bina resend ka risk samjhao. |
| 150–180 s | Show the current workload CSV and one limitation. | p95 aur pending notifications ko alag explain karo. |

## Five-minute live demo

1. Sign in with the local employee account. Create a network request. Ticket ID note karo aur impact explain karo.
2. Open a separate authorized engineer session and locate the same ticket. Assignment aur workload ka relation batao.
3. Accept, add a comment and resolve with a solution. Employee view mein internal note absent hona verify karo.
4. Return as employee and review the solution. Reopening aur closing ka difference samjhao. Choose one.
5. Open the admin dashboard. Show the incident review evidence and the workload report. Sample data ko real customer usage mat batao.

## Ten-minute technical interview

Use the five-minute demo, followed by five one-minute investigations.

1. Find TicketService.create and show the idempotency key. Lost response ke baad duplicate kaise prevent hota hai?
2. Trace Rules.choose and the version check. Availability change hone par kya hota hai?
3. Open evaluation5.csv, pick a missed pair and explain why word overlap failed. Unseen phrases ke liye kya improve karoge?
4. Trace sending_at, consumed and administrator review. SMTP rollback ka failure window draw karo.
5. Read the comparison page and describe one regression. Kaunse variables badle aur causal conclusion kyun limited hai?

## Contribution statement

State which decisions you personally made and which checks you personally reproduced. Credit AI-assisted implementation and testing accurately. Demonstrate a small change yourself before claiming independent proficiency.

Hinglish mein apna actual contribution batao. Jo code AI ki help se bana hai uska credit clear rakho. Jo test tumne khud nahi chalaya usko saved verification evidence ke roop mein present karo.
