# ---- Build stage ----
# Compiles the jar in a throwaway container with the full JDK + Maven —
# none of this ends up in the final image.
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# Copy pom.xml first and download dependencies in their own layer — this
# layer only gets invalidated (re-run) when pom.xml itself changes, not on
# every source-code edit, so rebuilds after a code-only change are much faster.
COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn clean package -DskipTests -B

# ---- Run stage ----
# Slim JRE only — no Maven, no JDK compiler, no build tools. Meaningfully
# smaller and a meaningfully smaller attack surface than shipping the build
# image itself.
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app

# Runs as a non-root user — if the app is ever compromised, the attacker
# doesn't get root inside the container for free.
RUN addgroup --system spring && adduser --system --ingroup spring spring
USER spring:spring

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

# Activate the prod profile by default in the container — override by
# passing SPRING_PROFILES_ACTIVE=dev (or anything else) at `docker run` time
# if you actually want dev behavior inside a container, though running dev
# mode in a container is unusual (it assumes MySQL on localhost, which a
# container doesn't have unless you link one up).
ENV SPRING_PROFILES_ACTIVE=prod

# exec form — app.jar receives signals (SIGTERM on `docker stop`) directly
# instead of through an intermediate shell, so Spring Boot's graceful
# shutdown actually gets a chance to run
ENTRYPOINT ["java", "-jar", "app.jar"]
