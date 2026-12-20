# Day 5 | REST requests

Request key parcel receipt jaisi hai. Response kho gaya toh same form retry par wahi ID milni chahiye.

## Follow the request

Draft → UUID → POST → response

Server creator aur request key se duplicate pakadta hai. Alag payload par conflict aata hai.

Open [frontend/Queues.tsx](../../frontend/Queues.tsx#L176) and find `draftKey`. Read the following section with its caller.

## Alternative

Disabling the button alone cannot handle a lost response.

## Common mistake

Har retry par nayi key duplicate ticket bana sakti hai.

## Exercise

Same draft aur edited draft ke keys compare karo.

## Self-assessment

Close the code. Answer these five questions without notes. For each answer, identify the file or example that supports it.

- What is POST used for?

- Why HTTP 409?

- What is GET?

- Why use UUID?

- How does retry work?

## Answer key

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

## Revision

Server creator aur request key se duplicate pakadta hai. Alag payload par conflict aata hai. Har retry par nayi key duplicate ticket bana sakti hai.
