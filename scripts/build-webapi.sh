#!/bin/sh
set -eox pipefail

(cd ./services && ./gradlew build)
docker build -f ./docker/webapi.dockerfile \
  ./services/data-ingest/app/build/distributions

docker build -f ./docker/webapi.dockerfile \
  ./services/contract/app/build/distributions
