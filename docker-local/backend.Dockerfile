FROM eclipse-temurin:21-jdk AS builder
WORKDIR /build
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw
COPY src/main/ src/main/
RUN --mount=type=cache,target=/root/.m2 \
    set -e; \
    for delay in 10 30 60 0; do \
        if ./mvnw --version; then break; fi; \
        if [ "$delay" -eq 0 ]; then echo "Maven setup failed after four attempts" >&2; exit 1; fi; \
        echo "Maven setup failed. Retrying in $delay seconds."; \
        sleep "$delay"; \
    done; \
    ./mvnw -B -Dmaven.test.skip=true package && cp target/*.jar /app.jar

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=builder /app.jar application.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java","-jar","application.jar"]
