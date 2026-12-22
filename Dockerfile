# Stage 1: Build the JAR with Maven on the host build platform.
# Java bytecode is architecture-independent, so using $BUILDPLATFORM avoids
# slow QEMU emulation when building linux/arm64 images on amd64 runners.
FROM --platform=$BUILDPLATFORM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
# Tests run in dedicated CI/CD stages (GitHub Actions test job and Jenkins Test stage)
RUN mvn -B -DskipTests package

# Stage 2: Minimal multi-arch (linux/amd64 + linux/arm64) Java 17 runtime image
# Switched from 17-jre-alpine because it lacked a linux/arm64 manifest on Docker Hub.
FROM eclipse-temurin:17-jre-jammy

WORKDIR /app

# Run as a non-root user for least privilege
RUN groupadd -r appgroup && useradd -r -g appgroup appuser

COPY --from=build /app/target/shopcalc.jar /app/shopcalc.jar

# Default registration number (also passed explicitly via docker run -e REG_NO=...)
ENV REG_NO=SP23-BSE-151

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=3s --start-period=10s --retries=3 \
  CMD curl -sf http://localhost:8080/health || exit 1

USER appuser

ENTRYPOINT ["java", "-jar", "/app/shopcalc.jar"]
