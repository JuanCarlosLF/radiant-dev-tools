package com.jclopez.radiant.devtools.application.items

/**
 * Item display names only. There is no demonstrated need for a general PBS
 * repository, additional item fields, or other PBS files. Adapt this boundary
 * when a concrete consumer needs more, rather than predicting that architecture.
 */
interface ItemNamesRepository {
    suspend fun loadNames(): Map<String, String>
}
