package com.siliconatom.achilles.segment.domain

import java.util.UUID

interface SegmentRMRepository {
    fun getSegment(segmentId: UUID): Segment
    fun getAll(): Collection<Segment>
}
