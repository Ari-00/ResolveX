# Day 4 | Java and Spring

Service bank counter jaisi hai. Ticket, routing aur history ek transaction mein save hote hain.

## Follow the request

Controller → transactional service → database commit

Constructor se JdbcTemplate, Automation aur Access milte hain. Runtime error par transaction rollback ho sakta hai.

Open [backend/src/main/java/rx/TicketService.java](../../backend/src/main/java/rx/TicketService.java#L33) and find `public Object create`. Read the following section with its caller.

## Alternative

Manual connection management gives control but increases cleanup work.

## Common mistake

Private method par annotation lagane se proxy boundary automatically nahi banti.

## Exercise

Draft record ke validation constraints list karo.

## Self-assessment

Close the code. Answer these five questions without notes. For each answer, identify the file or example that supports it.

- What is dependency injection?

- What is a record?

- Why use a transaction?

- What does rollback cover?

- Why validate fields?

## Answer key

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

## Revision

Constructor se JdbcTemplate, Automation aur Access milte hain. Runtime error par transaction rollback ho sakta hai. Private method par annotation lagane se proxy boundary automatically nahi banti.
