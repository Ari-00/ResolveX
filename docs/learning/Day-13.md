# Day 13 | Deployment and monitoring

Docker containers alag service rooms jaise hain. Monitoring room mein measurements dikhte hain.

## Follow the request

Application metrics → Prometheus → Grafana

Scrape service status aur actual panel data alag check karo. Management endpoint public proxy se alag hai.

Open [compose.yaml](../../compose.yaml#L50) and find `prometheus:`. Read the following section with its caller.

## Alternative

Running services directly is lighter but less reproducible.

## Common mistake

Missing 5xx series ko measured zero mat bolo.

## Exercise

Dashboard JSON mein pool query identify karo.

## Self-assessment

Close the code. Answer these five questions without notes. For each answer, identify the file or example that supports it.

- What is an image?

- What is a volume?

- Why loopback?

- What does Grafana do?

- What is readiness?

## Answer key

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

## Revision

Scrape service status aur actual panel data alag check karo. Management endpoint public proxy se alag hai. Missing 5xx series ko measured zero mat bolo.
