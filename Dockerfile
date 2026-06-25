# ===================== BUILD STAGE =====================
FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /app

# Copy dependency files first (Docker cache optimization)
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy source and build
COPY src ./src
RUN mvn package -DskipTests -B

# ===================== RUNTIME STAGE =====================
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Security: create non-root user
RUN addgroup -S taskboard && adduser -S taskboard -G taskboard

# Copy the built JAR
COPY --from=build /app/target/*.jar app.jar

# Switch to non-root user
USER taskboard

# Expose port
EXPOSE 3000

# Health check
HEALTHCHECK --interval=30s --timeout=5s --retries=3 \
    CMD wget -qO- http://localhost:3000/health || exit 1

# Start application
ENTRYPOINT ["java", "-jar", "app.jar"]
