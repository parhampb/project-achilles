package com.siliconatom.achilles.segment.domain

import java.util.*

class InMemorySegmentRMRepository: SegmentRMRepository {

    private val segments = mutableMapOf<UUID, Segment>()

    override fun getAll(): Collection<Segment> {
        return segments.values
    }

    override fun getSegment(segmentId: UUID): Segment {
        return segments[segmentId] ?: throw IllegalArgumentException()
    }

    fun injectSegment(segment: Segment) {
        segments[segment.id] = segment
    }

}