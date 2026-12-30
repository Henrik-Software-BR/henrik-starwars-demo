package software.henrik.starwarsdemo.domain.repository

import software.henrik.starwarsdemo.domain.model.RelatedEntity
import software.henrik.starwarsdemo.domain.model.ResourceId

interface DetailRelationRepository {
    suspend fun resolve(id: ResourceId): RelatedEntity
}