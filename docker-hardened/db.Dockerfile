FROM golang:1.27-alpine@sha256:8a75a689dd0c842764e6df05ff6d8a06fd2c2824f3668352f747bef28e6b39fa AS builder
WORKDIR /src
ENV GOTOOLCHAIN=local CGO_ENABLED=0
# Upstream gosu 1.20 release commit. Resolve through the signed Go module checksum database.
RUN go mod init local.invalid/restore-check && \
    go get github.com/tianon/gosu@29b939aa5bd4dc588af765b8248f6e39150d2565 golang.org/x/sys@v0.44.0 && \
    go mod verify && go build -trimpath -o /gosu github.com/tianon/gosu && go version -m /gosu
FROM postgres:17-alpine@sha256:84962f84a57fd2e6333de040999ad81cb6497e10bbf428579955fec06c5db325
RUN apk upgrade --no-cache
COPY --from=builder /gosu /usr/local/bin/gosu
RUN gosu --version && test "$(gosu postgres id -un)" = postgres && postgres --version
