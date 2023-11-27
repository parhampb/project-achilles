#!/bin/sh
set -eox pipefail

docker compose -f ./docker/docker-compose-applications.yml -f ./docker/docker-compose-database.yml rm -f -s \
  contract-webapi \
  data-ingest-webapi \
  segment-webapi \
  segment-processor-rmp \
  contract-rmp-list \
  segment-rmp-list

docker compose -f ./docker/docker-compose-applications.yml -f ./docker/docker-compose-database.yml up -d \
  contract-webapi \
  data-ingest-webapi \
  segment-webapi \
  segment-processor-rmp \
  contract-rmp-list \
  segment-rmp-list


