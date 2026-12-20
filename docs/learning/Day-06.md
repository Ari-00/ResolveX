# Day 6 | PostgreSQL

Outbox dispatch register hai. Notification content aur uski delivery progress alag records hain.

## Follow the request

notifications → outbox_events → consumer

V5 existing table mein attempt count aur in-flight timestamp add karta hai. Partial index sirf interrupted items ko target karta hai.

Open [backend/src/main/resources/db/migration/V5__delivery.sql](../../backend/src/main/resources/db/migration/V5__delivery.sql#L1) and find `sending_at`. Read the following section with its caller.

## Alternative

Full indexes cover more reads but cost extra updates and storage.

## Common mistake

Applied migration edit karne se checksum conflict aa sakta hai.

## Exercise

V2 trigger aur V5 index compare karo. Explain karo kis row ka index banega.

## Self-assessment

Close the code. Answer these five questions without notes. For each answer, identify the file or example that supports it.

- What is a primary key?

- Why a foreign key?

- What is an index?

- What does Flyway do?

- How to test upgrade?

## Answer key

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

## Revision

V5 existing table mein attempt count aur in-flight timestamp add karta hai. Partial index sirf interrupted items ko target karta hai. Applied migration edit karne se checksum conflict aa sakta hai.
