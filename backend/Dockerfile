# ============================================================
# AgroPulso API — Dockerfile multi-stage
# Build: Maven Wrapper + JDK 21 | Runtime: JRE 21 enxuto, não-root
# ============================================================

# ---- Stage 1: build ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

# Copia o wrapper e o pom primeiro (cache de dependências do Docker)
COPY .mvn/ .mvn/
COPY mvnw mvnw.cmd pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY src/ src/
RUN ./mvnw -B -DskipTests package

# ---- Stage 2: runtime ----
FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app

# curl para o healthcheck do Docker
RUN apt-get update -qq && apt-get install -y -qq --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

# Usuário não-root por segurança
RUN groupadd -r agropulso && useradd -r -g agropulso agropulso

COPY --from=build /workspace/target/*.jar app.jar
RUN chown -R agropulso:agropulso /app

USER agropulso
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
