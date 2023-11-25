#!/bin/sh
set -eox pipefail

docker compose -f ./docker/docker-compose-applications.yml -f ./docker/docker-compose-database.yml up


