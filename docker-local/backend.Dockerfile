FROM maven:3.10.2-eclipse-temurin-21@sha256:3bce97b722c0337326c80e8ffa3661190fe4dfb9c66a44dd17b95ab1d7ce1712 AS builder
WORKDIR /build
COPY .mvn/ .mvn/
COPY pom.xml ./
RUN mvn --version
COPY src/main/ src/main/
RUN --mount=type=cache,target=/root/.m2 mvn -B -Dmaven.test.skip=true package && cp target/*.jar /app.jar

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=builder /app.jar application.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java","-jar","application.jar"]
