# Day 9 | Routing algorithm

Engineer selection mein skill aur free capacity dono matter karte hain. Availability pehle filter hoti hai.

## Follow the request

Department → eligible pool → score → tie break

Default points 40 skill, 30 remaining capacity, 20 availability aur 10 performance hain. Unknown performance ko neutral 0.5 milta hai.

Open [backend/src/main/java/rx/RoutingConfig.java](../../backend/src/main/java/rx/RoutingConfig.java#L40) and find `double score`. Read the following section with its caller.

## Alternative

Round robin spreads turns but can ignore skill.

## Common mistake

High score se unavailable engineer eligible nahi banega.

## Exercise

Skill match, load 1 aur unknown history se 93.5 points calculate karo.

## Self-assessment

Close the code. Answer these five questions without notes. For each answer, identify the file or example that supports it.

- Why cap at 20?

- What if tied?

- Why configure weights?

- Is selection always fair?

- What if nobody qualifies?

## Answer key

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

## Revision

Default points 40 skill, 30 remaining capacity, 20 availability aur 10 performance hain. Unknown performance ko neutral 0.5 milta hai. High score se unavailable engineer eligible nahi banega.
