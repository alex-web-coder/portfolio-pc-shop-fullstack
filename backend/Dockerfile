# Build context is the repository root (see compose.yaml), because the image
# contains both applications: the Angular site is served by Spring Boot, so one
# container serves the site and the API from the same origin.

FROM node:26.7.0-slim AS frontend
WORKDIR /workspace
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

FROM eclipse-temurin:25-jdk AS backend
WORKDIR /workspace
COPY backend/gradlew backend/settings.gradle.kts backend/build.gradle.kts ./
COPY backend/gradle gradle
# Resolve dependencies in their own layer, so a code change doesn't download them again.
RUN ./gradlew --no-daemon dependencies > /dev/null
COPY backend/src src
COPY --from=frontend /workspace/dist/pc-shop/browser src/main/resources/static
RUN ./gradlew --no-daemon bootJar

FROM eclipse-temurin:25-jre
RUN groupadd --system app && useradd --system --gid app app
WORKDIR /app
COPY --from=backend /workspace/build/libs/pc-shop-backend.jar pc-shop-backend.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "pc-shop-backend.jar"]
