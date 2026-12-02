# 1. Frontend Build Stage (Node.js)
FROM node:20-slim AS frontend-build
WORKDIR /app/manhwa
COPY manhwa/package*.json ./
RUN npm install --ignore-scripts
COPY manhwa/ ./
RUN npm run build

# 2. Backend Build Stage (Maven)
FROM maven:3.9.6-eclipse-temurin-17 AS backend-build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B || true
COPY src ./src
# Copy built frontend from stage 1 to Spring Boot static resources
# Quasar configured to build into ../src/main/resources/static
COPY --from=frontend-build /app/src/main/resources/static ./src/main/resources/static
RUN mvn clean package -DskipTests

# 3. Final Runtime Stage (JRE)
FROM eclipse-temurin:17-jre-jammy
ARG BUILD_DATE=unknown
LABEL build_date=$BUILD_DATE
WORKDIR /app
# Copy the built JAR from the backend stage
COPY --from=backend-build /app/target/*.jar app.jar

# Application execution
ENTRYPOINT ["java", "-jar", "/app/app.jar"]