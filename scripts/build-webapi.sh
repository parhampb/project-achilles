#!/usr/bin/env bash
set -eox pipefail

(cd ./services && ./gradlew build)

BUILDX_ADDER_PREFIX=''
BUILDX_ADDER_SUFFIX=''
if [[ -n "${APPLE_BUILD_FOR_LINUX:-}" ]]; then
    BUILDX_ADDER_PREFIX="buildx"
    BUILDX_ADDER_SUFFIX="--platform linux/amd64"
fi

VERSION="${VERSION:-latest}"

docker $BUILDX_ADDER_PREFIX build $BUILDX_ADDER_SUFFIX -f ./docker/application.dockerfile \
  -t data-ingest-webapi:$VERSION \
  ./services/data-ingest/app/build/distributions

docker $BUILDX_ADDER_PREFIX build $BUILDX_ADDER_SUFFIX -f ./docker/application.dockerfile \
  -t contract-webapi:$VERSION \
  ./services/contract/app/build/distributions

docker $BUILDX_ADDER_PREFIX build $BUILDX_ADDER_SUFFIX -f ./docker/application.dockerfile \
  -t segment-webapi:$VERSION \
  ./services/segment/app/build/distributions

docker $BUILDX_ADDER_PREFIX build $BUILDX_ADDER_SUFFIX -f ./docker/application.dockerfile \
  -t fallow-groups-webapi:$VERSION \
  ./services/fallow-groups/app/build/distributions

docker $BUILDX_ADDER_PREFIX build $BUILDX_ADDER_SUFFIX -f ./docker/application.dockerfile \
  -t segment-processor-rmp:$VERSION \
  ./services/segment-processor/app/build/distributions

docker $BUILDX_ADDER_PREFIX build $BUILDX_ADDER_SUFFIX -f ./docker/application.dockerfile \
  -t contract-rmp-list:$VERSION \
  ./services/contract-rmp/list/build/distributions

docker $BUILDX_ADDER_PREFIX build $BUILDX_ADDER_SUFFIX -f ./docker/application.dockerfile \
  -t contract-rmp-list-contract-computed-field:$VERSION \
  ./services/contract-rmp/list-contract-computed-field/build/distributions

docker $BUILDX_ADDER_PREFIX build $BUILDX_ADDER_SUFFIX -f ./docker/application.dockerfile \
  -t contract-rmp-mapped-computed-field:$VERSION \
  ./services/contract-rmp/mapped-computed-field/build/distributions

docker $BUILDX_ADDER_PREFIX build $BUILDX_ADDER_SUFFIX -f ./docker/application.dockerfile \
  -t computed-contract-field-input-processor:$VERSION \
  ./services/computed-contract-field-processor/app-input/build/distributions

docker $BUILDX_ADDER_PREFIX build $BUILDX_ADDER_SUFFIX -f ./docker/application.dockerfile \
  -t computed-contract-field-output-processor:$VERSION \
  ./services/computed-contract-field-processor/app-output/build/distributions

docker $BUILDX_ADDER_PREFIX build $BUILDX_ADDER_SUFFIX -f ./docker/application.dockerfile \
  -t segment-rmp-list:$VERSION \
  ./services/segment-rmp/list/build/distributions

docker $BUILDX_ADDER_PREFIX build $BUILDX_ADDER_SUFFIX -f ./docker/application.dockerfile \
  -t sink-processor-segment-fallow-groups-pm:$VERSION \
  ./services/sink-processor/segment-fallowgroups-pm/build/distributions

docker $BUILDX_ADDER_PREFIX build $BUILDX_ADDER_SUFFIX -f ./docker/flyway.dockerfile \
  -t eventstore-migrator:$VERSION \
  ./services/eventstore/postgres/src/main/resources/database-eventstore-postgres

docker $BUILDX_ADDER_PREFIX build $BUILDX_ADDER_SUFFIX -f ./docker/flyway.dockerfile \
  -t data-ingest-migrator:$VERSION \
  ./services/data-ingest/postgres-repository/src/main/resources/database-data-ingest-postgres-repository

docker $BUILDX_ADDER_PREFIX build $BUILDX_ADDER_SUFFIX -f ./docker/flyway.dockerfile \
  -t contract-rmp-migrator:$VERSION \
  ./services/contract-rmp/migrator

docker $BUILDX_ADDER_PREFIX build $BUILDX_ADDER_SUFFIX -f ./docker/flyway.dockerfile \
  -t segment-rmp-migrator:$VERSION \
  ./services/segment-rmp/migrator

docker $BUILDX_ADDER_PREFIX build $BUILDX_ADDER_SUFFIX -f ./docker/flyway.dockerfile \
  -t segment-processor-migrator:$VERSION \
  ./services/segment-processor/postgres-repository/src/main/resources/database-segment-processor-postgres-repository
