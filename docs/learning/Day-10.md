# Day 10 | Grouping incidents

Do titles ke common keywords compare hote hain. Location mismatch grouping rok sakta hai.

## Follow the request

Normalize → compare → count reporters → review

Cosine mein shared terms ko dono set sizes ke product ke square root se divide karte hain. Extra guards conflicting clues check karte hain.

Open [backend/src/main/java/rx/Rules.java](../../backend/src/main/java/rx/Rules.java#L93) and find `features(String`. Read the following section with its caller.

## Alternative

A trained model needs labeled examples and evaluation.

## Common mistake

High similarity root cause ka proof nahi hai.

## Exercise

West aur east VPN examples compare karo aur ek false negative dhundo.

## Self-assessment

Close the code. Answer these five questions without notes. For each answer, identify the file or example that supports it.

- Why a time window?

- How many reporters?

- What is precision?

- What is recall?

- Why human review?

## Answer key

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

## Revision

Cosine mein shared terms ko dono set sizes ke product ke square root se divide karte hain. Extra guards conflicting clues check karte hain. High similarity root cause ka proof nahi hai.
