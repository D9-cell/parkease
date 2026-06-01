FROM golang:1.22-alpine AS builder

RUN apk add --no-cache git make
RUN go install github.com/pressly/goose/v3/cmd/goose@v3.22.1

FROM alpine:3.20

RUN apk add --no-cache bash make postgresql-client

COPY --from=builder /go/bin/goose /usr/local/bin/goose

WORKDIR /workspace

COPY migrations ./migrations
COPY goose.env.local ./goose.env.local
COPY Makefile ./Makefile

CMD ["make", "migrate-up-all"]
