package software.henrik.starwarsdemo.domain.usecase

import software.henrik.starwarsdemo.domain.model.RelatedEntity
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.repository.DetailRelationRepository

class ResolveRelatedEntities(
    private val repository: DetailRelationRepository,
) {
    suspend operator fun invoke(ids: List<ResourceId>): List<RelatedEntity> =
        ids.map { id -> repository.resolve(id) }
}