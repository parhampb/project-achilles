#!/bin/sh
set -eox pipefail

docker compose \
  -f ./docker/docker-compose-applications.yml \
  -f ./docker/docker-compose-database.yml \
  -f ./docker/docker-compose-observability.yml \
  rm -s -f \
  reverse-proxy \
  contract-webapi \
  data-ingest-webapi \
  segment-webapi \
  fallow-groups-webapi \
  segment-processor-rmp \
  contract-rmp-list \
  contract-rmp-list-contract-computed-field \
  contract-rmp-mapped-computed-field \
  computed-contract-field-input-processor \
  computed-contract-field-output-processor \
  segment-rmp-list \
  sink-processor-segment-fallow-groups-pm

docker compose \
  -f ./docker/docker-compose-applications.yml \
  -f ./docker/docker-compose-database.yml \
  -f ./docker/docker-compose-observability.yml \
  up -d \
  reverse-proxy \
  contract-webapi \
  data-ingest-webapi \
  segment-webapi \
  fallow-groups-webapi \
  segment-processor-rmp \
  contract-rmp-list \
  contract-rmp-list-contract-computed-field \
  contract-rmp-mapped-computed-field \
  computed-contract-field-input-processor \
  computed-contract-field-output-processor \
  segment-rmp-list \
  sink-processor-segment-fallow-groups-pm


