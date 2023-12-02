#!/bin/sh
set -eox pipefail

docker compose \
  -f ./docker/docker-compose-applications.yml \
  -f ./docker/docker-compose-database.yml \
  -f ./docker/docker-compose-observability.yml \
  up


