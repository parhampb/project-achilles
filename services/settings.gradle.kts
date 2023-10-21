rootProject.name = "achilles"

include(":common")
include(":eventstore:api")
include(":eventstore:postgres")
include(":domain:contract")

include(":data-ingest:domain")
include(":data-ingest:http")
include(":data-ingest:serialiser")
