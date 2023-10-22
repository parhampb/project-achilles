#!/bin/sh
set -eox pipefail

(cd ./services && ./gradlew build)
docker build -f ./docker/data-ingest.dockerfile \
  ./services/data-ingest/app/build/distributions
