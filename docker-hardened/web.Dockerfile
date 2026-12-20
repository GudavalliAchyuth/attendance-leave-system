FROM node:22-alpine@sha256:83d923b3c7447fd998cbada9d918d67f64efc7375a104f4ce681f0e8cd496400 AS builder
WORKDIR /build
COPY frontend/package.json frontend/package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci
COPY frontend/ ./
RUN npm run build

FROM alpine:3.25@sha256:deacde40308b959536d03736c06b3d40e090189155a25fe244ec5c606cf9dc2e
RUN apk upgrade --no-cache && apk add --no-cache nginx && nginx -v
COPY --from=builder /build/dist/ /usr/share/nginx/html/
COPY docker-hardened/nginx.conf /etc/nginx/nginx.conf
COPY docker-hardened/default.conf /etc/nginx/conf.d/default.conf
USER 101:101
RUN nginx -e stderr -t
EXPOSE 8080
STOPSIGNAL SIGQUIT
ENTRYPOINT ["nginx","-e","stderr","-g","daemon off;"]
