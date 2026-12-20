# Single-service multi-stage Dockerfile for zero-cost free-tier deployment (React + Spring Boot)
# Stage 1: Build React + TypeScript frontend
FROM node:22-alpine AS frontend-build
WORKDIR /app/frontend
COPY frontend/package*.json ./
RUN npm ci --no-audit --no-fund
COPY frontend/ ./
RUN npm run build

# Stage 2: Build Spring Boot backend JAR with embedded frontend static assets
FROM maven:3.9-eclipse-temurin-21 AS backend-build
WORKDIR /app/backend
COPY backend/pom.xml ./
RUN mvn -B dependency:go-offline
COPY backend/src ./src
COPY --from=frontend-build /app/frontend/dist ./src/main/resources/static
RUN mvn -B clean package -DskipTests

# Stage 3: Minimal runtime image tuned for constrained RAM (512 MiB free-tier safe)
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S resolvex && adduser -S resolvex -G resolvex
COPY --from=backend-build /app/backend/target/resolvex-1.0.0.jar app.jar
USER resolvex
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-Xms128m -Xmx288m -XX:+UseSerialGC -XX:MaxRAMPercentage=70.0"
ENTRYPOINT ["java", "-jar", "app.jar"]
