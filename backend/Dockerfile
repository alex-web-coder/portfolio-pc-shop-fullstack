FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle gradle
# Resolve dependencies in their own layer, so a code change doesn't download them again.
RUN ./gradlew --no-daemon dependencies > /dev/null
COPY src src
RUN ./gradlew --no-daemon bootJar

FROM eclipse-temurin:25-jre
RUN groupadd --system app && useradd --system --gid app app
WORKDIR /app
COPY --from=build /workspace/build/libs/pc-shop-backend.jar pc-shop-backend.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "pc-shop-backend.jar"]
