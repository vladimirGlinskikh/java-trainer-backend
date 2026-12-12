# Контекст сборки — корень репозитория:
#   docker build -f backend/Dockerfile -t java-trainer .
#
# При старте контейнера фронтенд собирается и запускается отдельно от API.

FROM maven:3.9-eclipse-temurin-21 AS backend
WORKDIR /src
COPY backend/pom.xml .
COPY backend/src ./src
RUN mvn -B -DskipTests package

FROM node:20-alpine AS frontend-deps
WORKDIR /opt/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci

FROM node:20-alpine

RUN sed -i 's#https://dl-cdn.alpinelinux.org/alpine#https://mirror.yandex.ru/mirrors/alpine#g' /etc/apk/repositories \
    && apk add --no-cache openjdk21-jre-headless bash ca-certificates curl tini \
    && arch="$(uname -m)" \
    && curl -fsSL "https://download.docker.com/linux/static/stable/${arch}/docker-27.5.1.tgz" \
        | tar -xz -C /usr/local/bin --strip-components=1 docker/docker \
    && docker --version \
    && java -version

WORKDIR /opt/frontend
COPY frontend /opt/frontend
COPY --from=frontend-deps /opt/frontend/node_modules /opt/frontend/node_modules

COPY --from=backend /src/target/trainer-backend-0.1.0.jar /opt/backend/app.jar
COPY backend/docker-entrypoint.sh /opt/backend/docker-entrypoint.sh
RUN chmod +x /opt/backend/docker-entrypoint.sh \
    && mkdir -p /var/lib/java-trainer/tmp /var/lib/java-trainer/data

ENV SPRING_DATASOURCE_URL="jdbc:h2:file:/var/lib/java-trainer/data/trainer;DB_CLOSE_ON_EXIT=FALSE" \
    TRAINER_WORK_ROOT=/var/lib/java-trainer/tmp

EXPOSE 8080 5173
WORKDIR /opt/backend
ENTRYPOINT ["tini", "--", "/opt/backend/docker-entrypoint.sh"]
