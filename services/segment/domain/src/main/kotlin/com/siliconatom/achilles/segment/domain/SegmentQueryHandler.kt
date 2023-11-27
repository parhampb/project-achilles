package com.siliconatom.achilles.segment.domain

class SegmentQueryHandler(
    private val readModel: SegmentRMRepository,
) {

    fun handle(query: GetSegmentQuery): Segment {
        return readModel.getSegment(query.segmentId)
    }

}
