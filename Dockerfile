# ---- ビルド ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# 先に Gradle と依存ライブラリだけ取得しておく（ソース修正後の再ビルドを速くするため）
COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle
RUN chmod +x ./gradlew && ./gradlew --no-daemon dependencies > /dev/null

COPY src ./src
RUN ./gradlew --no-daemon bootJar

# ---- 実行 ----
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/build/libs/session-management-0.0.1-SNAPSHOT.jar ./session-management.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "session-management.jar"]
