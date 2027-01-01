# syntax=docker/dockerfile:1
FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /app
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B dependency:go-offline
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B package -Dmaven.test.skip=true

FROM eclipse-temurin:21-jre-alpine
ENV TZ=Europe/Istanbul
# curl yerine busybox wget kullanilir; postgresql-client pg_dump/psql, rclone bulut yedegi icindir.
RUN apk add --no-cache postgresql16-client tzdata rclone
WORKDIR /app
EXPOSE 8081
ENV RCLONE_CONFIG=/app/rclone/rclone.conf
# Kullanici ve dizinler JAR kopyalanmadan once olusturulur; sonradan chown -R
# yapmak 137 MB JAR'in ikinci bir imaj katmanina kopyalanmasina yol aciyordu.
RUN addgroup -S raspel && adduser -S raspel -G raspel && \
    mkdir -p /app/backups /app/rclone && chown -R raspel:raspel /app
COPY --chown=raspel:raspel --from=builder /app/target/*.jar /app/app.jar
COPY --chown=raspel:raspel --chmod=755 docker-entrypoint.sh /app/docker-entrypoint.sh
USER raspel
HEALTHCHECK --interval=30s --timeout=10s --start-period=90s --retries=3 \
  CMD wget -qO- http://localhost:8081/actuator/health >/dev/null || exit 1
# Heap, konteyner cgroup limitinden hesaplanir (bkz. docker-entrypoint.sh).
ENTRYPOINT ["/app/docker-entrypoint.sh"]
