rootProject.name = "achilles"

include(":common")

include("eventstore-api")
include("eventstore-postgres")
project(":eventstore-api").projectDir = File("eventstore/api")
project(":eventstore-postgres").projectDir = File("eventstore/postgres")

include("contract-domain")
include("contract-serialiser")
include("contract-ktor-http")
include("contract-app")
project(":contract-domain").projectDir = File("contract/domain")
project(":contract-serialiser").projectDir = File("contract/serialiser")
project(":contract-ktor-http").projectDir = File("contract/ktor-http")
project(":contract-app").projectDir = File("contract/app")

include("data-ingest-domain")
include("data-ingest-http")
include("data-ingest-postgres-repository")
include("data-ingest-serialiser")
include("data-ingest-app")
project(":data-ingest-domain").projectDir = File("data-ingest/domain")
project(":data-ingest-http").projectDir = File("data-ingest/http")
project(":data-ingest-postgres-repository").projectDir = File("data-ingest/postgres-repository")
project(":data-ingest-serialiser").projectDir = File("data-ingest/serialiser")
project(":data-ingest-app").projectDir = File("data-ingest/app")

include("segment-domain")
include("segment-ktor-http")
project(":segment-domain").projectDir = File("segment/domain")
project(":segment-ktor-http").projectDir = File("segment/ktor-http")
