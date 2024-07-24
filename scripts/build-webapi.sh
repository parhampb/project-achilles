#!/usr/bin/env bash
set -eox pipefail

(cd ./services && ./gradlew build)

docker build -f ./docker/application.dockerfile \
  -t data-ingest-webapi:latest \
  ./services/data-ingest/app/build/distributions

docker build -f ./docker/application.dockerfile \
  -t contract-webapi:latest \
  ./services/contract/app/build/distributions

docker build -f ./docker/application.dockerfile \
  -t segment-webapi:latest \
  ./services/segment/app/build/distributions

docker build -f ./docker/application.dockerfile \
  -t fallow-groups-webapi:latest \
  ./services/fallow-groups/app/build/distributions

docker build -f ./docker/application.dockerfile \
  -t segment-processor-rmp:latest \
  ./services/segment-processor/app/build/distributions

docker build -f ./docker/application.dockerfile \
  -t contract-rmp-list:latest \
  ./services/contract-rmp/list/build/distributions

docker build -f ./docker/application.dockerfile \
  -t contract-rmp-list-contract-computed-field:latest \
  ./services/contract-rmp/list-contract-computed-field/build/distributions

docker build -f ./docker/application.dockerfile \
  -t contract-rmp-mapped-computed-field:latest \
  ./services/contract-rmp/mapped-computed-field/build/distributions

docker build -f ./docker/application.dockerfile \
  -t computed-contract-field-input-processor:latest \
  ./services/computed-contract-field-processor/app-input/build/distributions

docker build -f ./docker/application.dockerfile \
  -t computed-contract-field-output-processor:latest \
  ./services/computed-contract-field-processor/app-output/build/distributions

docker build -f ./docker/application.dockerfile \
  -t segment-rmp-list:latest \
  ./services/segment-rmp/list/build/distributions

docker build -f ./docker/application.dockerfile \
  -t sink-processor-segment-fallow-groups-pm:latest \
  ./services/sink-processor/segment-fallowgroups-pm/build/distributions

docker build -f ./docker/flyway.dockerfile \
  -t eventstore-migrator:latest \
  ./services/eventstore/postgres/src/main/resources/database-eventstore-postgres

docker build -f ./docker/flyway.dockerfile \
  -t data-ingest-migrator:latest \
  ./services/data-ingest/postgres-repository/src/main/resources/database-data-ingest-postgres-repository

docker build -f ./docker/flyway.dockerfile \
  -t contract-rmp-migrator:latest \
  ./services/contract-rmp/migrator

docker build -f ./docker/flyway.dockerfile \
  -t segment-rmp-migrator:latest \
  ./services/segment-rmp/migrator

docker build -f ./docker/flyway.dockerfile \
  -t segment-processor-migrator:latest \
  ./services/segment-processor/postgres-repository/src/main/resources/database-segment-processor-postgres-repository
