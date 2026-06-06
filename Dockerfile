# =============================================================================
#  STAGE 1 — BUILD
#  Image Maven + JDK 21 pour compiler le projet
# =============================================================================
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /workspace

# Copier uniquement le pom.xml d'abord (optimise le cache Docker des dépendances)
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 \
    mvn dependency:go-offline -B --no-transfer-progress 2>/dev/null || true

# Copier les sources et builder
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 \
    mvn package -DskipTests -B --no-transfer-progress

# Extraire les layers Spring Boot (optimise l'image finale)
RUN java -Djarmode=layertools \
    -jar target/crypto-alert-service-*.jar extract --destination extracted

# =============================================================================
#  STAGE 2 — RUNTIME
#  Image JRE minimale (sans Maven, sans sources)
# =============================================================================
FROM eclipse-temurin:21-jre-alpine AS runtime

# Sécurité : utilisateur non-root
RUN addgroup -S appgroup && adduser -S appuser -G appgroup
USER appuser

WORKDIR /app

# Copier les layers dans l'ordre Spring Boot (du moins volatile au plus volatile)
COPY --from=builder /workspace/extracted/dependencies/          ./
COPY --from=builder /workspace/extracted/spring-boot-loader/    ./
COPY --from=builder /workspace/extracted/snapshot-dependencies/ ./
COPY --from=builder /workspace/extracted/application/           ./

# Port applicatif
EXPOSE 8080

# Health check
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health || exit 1

# Point d'entrée
ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "org.springframework.boot.loader.launch.JarLauncher"]
