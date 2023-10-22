#!/bin/sh
set -eox pipefail

(cd ./services && ./gradlew build)
docker build -f ./docker/webapi.dockerfile \
  -t data-ingest-webapi:latest \
  ./services/data-ingest/app/build/distributions

docker build -f ./docker/webapi.dockerfile \
  -t contract-webapi:latest \
  ./services/contract/app/build/distributions
