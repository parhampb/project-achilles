rootProject.name = "achilles"

include(":common")
include(":eventstore:api")
include(":eventstore:postgres")
include(":domain:contract")

include(":data-ingest:domain")
include(":data-ingest:http")
include(":data-ingest:postgres-repository")
include(":data-ingest:serialiser")
include(":data-ingest:app")
