FROM eclipse-temurin:21-jdk@sha256:a23dfdaf46f0fed2a5332565fe504fc02cfe0149ca68f6a58722ab96020cf68d AS builder
WORKDIR /build
COPY backend/.mvn/ .mvn/
COPY backend/mvnw backend/pom.xml ./
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw
COPY backend/src/main/ src/main/
RUN --mount=type=cache,target=/root/.m2 \
    set -e; \
    for delay in 10 30 60 0; do \
        if ./mvnw --version; then break; fi; \
        if [ "$delay" -eq 0 ]; then echo "Maven setup failed after four attempts" >&2; exit 1; fi; \
        echo "Maven setup failed. Retrying in $delay seconds."; \
        sleep "$delay"; \
    done; \
    ./mvnw -B -ntp -Dmaven.test.skip=true package
RUN set -eu; set -- target/*.jar; test "$#" = 1 && test -f "$1" || { ls -l target; exit 1; }; cp "$1" /app.jar

FROM eclipse-temurin:21-jre-noble@sha256:db4cf61361c5cea7f09b6bbfecfc909f5be488e00f8fb03a17c4426df1e05a25
RUN apt-get -o Acquire::Retries=3 update && DEBIAN_FRONTEND=noninteractive apt-get -o Acquire::Retries=3 -y upgrade && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=builder /app.jar application.jar
USER 10001:10001
RUN java -version
EXPOSE 8080
ENTRYPOINT ["java","-jar","application.jar"]
