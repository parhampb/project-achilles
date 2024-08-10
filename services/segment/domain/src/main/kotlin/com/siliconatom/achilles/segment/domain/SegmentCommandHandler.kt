package com.siliconatom.achilles.segment.domain

import com.siliconatom.achilles.common.IdGeneratorService
import com.siliconatom.achilles.common.TimeService
import java.util.UUID

class SegmentCommandHandler<T>(
    private val repository: SegmentRepository<T>,
    private val idGenerationService: IdGeneratorService,
    private val timeService: TimeService,
) {

    fun handle(command: CreateSegmentCommand): UUID {
        val id = idGenerationService.generate()

        val segment = SegmentConfiguration(id.toString(), timeService)

        segment.create(command)

        repository.save(segment)

        return id
    }

    fun handle(command: SetSegmentGroupingKeysCommand) {
        val configuration = repository.load(command.segmentId.toString())

        configuration.setGroupingKey(command)

        repository.save(configuration)
    }

    fun handle(command: AddSegmentConstraintsCommand) {
        val configuration = repository.load(command.segmentId.toString())

        command.addedConstraints.forEach {
            configuration.addConstraint(it)
        }

        repository.save(configuration)
    }

    fun handle(command: SetConstraintRulesEngineCommand) {
        val configuration = repository.load(command.segmentId.toString())

        configuration.setConstraintRulesEngine(command)

        repository.save(configuration)
    }

    fun handle(command: ResetSegmentDataCommand) {
        val configuration = repository.load(command.segmentId.toString())

        configuration.requestDataReset()

        repository.save(configuration)
    }

}
