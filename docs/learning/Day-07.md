# Day 7 | Login and roles

ID card valid lag sakta hai par employee ka access revoke ho chuka ho. Server token ke saath account record check karta hai.

## Follow the request

JWT → epoch and session → role scope

Epoch change se purane session ka access reject ho jata hai. Refresh row bhi valid honi chahiye.

Open [backend/src/main/java/rx/Access.java](../../backend/src/main/java/rx/Access.java#L19) and find `current(Jwt`. Read the following section with its caller.

## Alternative

Pure stateless tokens reduce reads but delay revocation.

## Common mistake

Hidden button permission check ka replacement nahi.

## Exercise

Employee aur engineer ke ticket SQL scope compare karo.

## Self-assessment

Close the code. Answer these five questions without notes. For each answer, identify the file or example that supports it.

- Authentication?

- Authorization?

- Why hash passwords?

- Why check expiry?

- Why close sockets?

## Answer key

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

## Revision

Epoch change se purane session ka access reject ho jata hai. Refresh row bhi valid honi chahiye. Hidden button permission check ka replacement nahi.
