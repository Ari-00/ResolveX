# Day 3 | React and TypeScript

Form ek checklist hai. UNCERTAIN notification ke liye mailbox check karna zaroori hai. React selection se API decision banata hai.

## Follow the request

details → select → form submit → retry callback

Required select ke empty default se accidental resend kam hota hai. Backend review flag bhi check karta hai.

Open [frontend/Operations.tsx](../../frontend/Operations.tsx#L69) and find `export function Failures`. Read the following section with its caller.

## Alternative

A single retry button is simpler but hides uncertainty.

## Common mistake

Client validation ko authorization mat samajhna.

## Exercise

queues.test.tsx mein received ki jagah missing ka separate test design karo.

## Self-assessment

Close the code. Answer these five questions without notes. For each answer, identify the file or example that supports it.

- What is a prop?

- Why type the row?

- Why a callback?

- Why a key?

- What is a controlled input?

## Answer key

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

## Revision

Required select ke empty default se accidental resend kam hota hai. Backend review flag bhi check karta hai. Client validation ko authorization mat samajhna.
