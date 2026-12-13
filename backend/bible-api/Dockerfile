# syntax=docker/dockerfile:1
# 멀티모듈 Gradle 빌드라 build context = backend/ (docker-compose 에서 지정).

# ---- build stage ----
FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace

# 1) 의존성 레이어 캐시: 빌드 스크립트/래퍼만 먼저 복사 후 의존성 워밍업
COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle
COPY bible-common/build.gradle ./bible-common/
COPY bible-api/build.gradle ./bible-api/
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew \
    && ./gradlew :bible-api:dependencies --no-daemon || true

# 2) 소스 복사 후 bootJar.
#    본문 JSON(4.9MB)이 bible-api/src/main/resources/bible 에 있어 jar 안에 함께 들어간다.
COPY bible-common ./bible-common
COPY bible-api ./bible-api
RUN ./gradlew :bible-api:bootJar --no-daemon -x test

# ---- runtime stage ----
FROM eclipse-temurin:25-jre
WORKDIR /app

RUN useradd -r -u 1001 spring && chown -R spring:spring /app
USER spring

COPY --chown=spring:spring --from=build /workspace/bible-api/build/libs/bible-api-*.jar app.jar
EXPOSE 8089
# 본문 전권을 힙에 상주시킨다(약 40MB). 기본 힙이 작은 저사양 호스트에서 OOM 나지 않게 하한을 준다.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-jar", "/app/app.jar"]
