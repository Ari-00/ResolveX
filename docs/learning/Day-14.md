# Day 14 | Performance testing

Traffic test exam jaisa hai. Speed aur answer correctness dono check karne hain.

## Follow the request

Seed → ramp → plateau → cooldown → drain

p95 600 ms ka matlab lagbhag 95 percent observations us duration tak complete hue. Workflow errors HTTP se alag measure hote hain.

Open [tests/performance/ladder.py](../../tests/performance/ladder.py#L33) and find `for n in`. Read the following section with its caller.

## Alternative

Fixed arrival tests answer a different capacity question.

## Common mistake

Read-only traffic ko writes ke equivalent mat bolo.

## Exercise

workload-appendix.csv mein 25 aur 50 users ki latency compare karo.

## Self-assessment

Close the code. Answer these five questions without notes. For each answer, identify the file or example that supports it.

- Why warm up?

- Why monitor generator?

- Why drain?

- What is regression?

- Does coverage prove correctness?

## Answer key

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

## Revision

p95 600 ms ka matlab lagbhag 95 percent observations us duration tak complete hue. Workflow errors HTTP se alag measure hote hain. Read-only traffic ko writes ke equivalent mat bolo.
