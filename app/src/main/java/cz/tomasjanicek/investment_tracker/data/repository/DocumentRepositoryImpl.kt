package cz.tomasjanicek.investment_tracker.data.repository

import android.content.Context
import android.net.Uri
import cz.tomasjanicek.investment_tracker.domain.repository.DocumentRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class DocumentRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : DocumentRepository {

    override suspend fun readText(uri: String): String = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(Uri.parse(uri))
            ?.bufferedReader(Charsets.UTF_8)
            ?.use { it.readText() }
            ?: error("Soubor se nepodařilo otevřít.")
    }
}
