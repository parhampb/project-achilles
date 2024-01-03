package com.siliconatom.achilles.fallowgroups.domain

import com.siliconatom.achilles.common.IdGeneratorService
import com.siliconatom.achilles.common.serialiser.GroupingKeysSerialiser
import java.util.UUID

class FallowGroupCommandHandler<T>(
    private val repository: FallowGroupRepository<T>,
    private val idGeneratorService: IdGeneratorService,
) {

    fun handle(command: CreateFallowGroupCommand): UUID {
        val id = idGeneratorService.generate()
        val aggregate = repository.load(id.toString())

        aggregate.create(command)

        repository.save(aggregate, command.metadata)

        return id
    }

    fun handle(command: SetInclusionPercentageCommand) {
        val aggregate = repository.load(command.fallowGroupId.toString())

        aggregate.setRandomisedInclusionPercentage(command)

        repository.save(aggregate, command.metadata)
    }

    fun handle(command: AddToFallowGroupCommand) {
        val groupingKeysEncoded = GroupingKeysSerialiser.encode(command.groupingKeys)
        val aggregate = repository.loadFallowGroupAccount(command.fallowGroupId.toString(), command.segmentId.toString(), groupingKeysEncoded)

        aggregate.addToFallowGroup(command)

        repository.saveFallowGroupAccount(aggregate, command.metadata)
    }

}
