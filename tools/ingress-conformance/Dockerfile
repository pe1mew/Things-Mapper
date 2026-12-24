# SPDX-License-Identifier: GPL-3.0-only
# Additional permission: see license.md (GPLv3 section 7)
# The ingress API of TTN Mapper from its own source, for conformance.py (TC-UP-15).
# Go 1.24 as in go.mod of ttnmapper-services at the commit pinned in document 09 §11.
FROM golang:1.24-alpine AS builder
WORKDIR /src
COPY . ./
RUN CGO_ENABLED=0 go build -mod=vendor -o /ingress-api \
    -ldflags "-X google.golang.org/protobuf/reflect/protoregistry.conflictPolicy=warn"
# Without this file the server does not read its settings from the environment
RUN echo "{}" > /conf.json

FROM scratch
COPY --from=builder /ingress-api /conf.json /
CMD ["/ingress-api"]
