package cz.tomasjanicek.investment_tracker.domain.repository

/**
 * Abstrakce nad čtením dokumentů vybraných uživatelem (Storage Access Framework).
 * Doména nezná Android `Uri` – pracuje s jeho textovou reprezentací.
 */
interface DocumentRepository {
    suspend fun readText(uri: String): String
}
