# Образ песочницы для заданий CODE:
#   docker build -t java-trainer-runner:1 runner

FROM eclipse-temurin:21-jdk

WORKDIR /src
COPY Check.java RunnerMain.java ./
RUN mkdir -p /opt/sandbox \
    && javac -encoding UTF-8 -d /opt/sandbox Check.java RunnerMain.java \
    && rm -rf /src

ENV HOME=/tmp
USER 65534
WORKDIR /tmp
ENTRYPOINT ["java", "-Dfile.encoding=UTF-8", "-cp", "/opt/sandbox", "jt.RunnerMain"]
