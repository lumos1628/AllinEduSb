FROM golang:1.26-alpine AS build
WORKDIR /src
COPY go.mod ./
COPY *.go ./
RUN CGO_ENABLED=0 go build -trimpath -ldflags="-s -w" -o /mascota .

FROM alpine:3.22
RUN adduser -D -u 1001 mascota
COPY --from=build /mascota /mascota
USER mascota
EXPOSE 8082
HEALTHCHECK --interval=30s --timeout=3s --start-period=5s --retries=3 \
  CMD wget -qO- http://127.0.0.1:8082/health || exit 1
ENTRYPOINT ["/mascota"]
