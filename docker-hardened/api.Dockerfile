FROM maven:3.10.2-eclipse-temurin-21@sha256:3bce97b722c0337326c80e8ffa3661190fe4dfb9c66a44dd17b95ab1d7ce1712 AS builder
WORKDIR /build
COPY backend/.mvn/ .mvn/
COPY backend/pom.xml ./
RUN mvn --version
COPY backend/src/main/ src/main/
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp -Dmaven.test.skip=true package
RUN set -eu; set -- target/*.jar; test "$#" = 1 && test -f "$1" || { ls -l target; exit 1; }; cp "$1" /app.jar

FROM eclipse-temurin:21-jre-noble@sha256:db4cf61361c5cea7f09b6bbfecfc909f5be488e00f8fb03a17c4426df1e05a25
RUN apt-get -o Acquire::Retries=3 update && DEBIAN_FRONTEND=noninteractive apt-get -o Acquire::Retries=3 -y upgrade && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=builder /app.jar application.jar
USER 10001:10001
RUN java -version
EXPOSE 8080
ENTRYPOINT ["java","-jar","application.jar"]
