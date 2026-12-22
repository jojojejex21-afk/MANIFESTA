package com.manifesta.app.data.affirmation

import com.manifesta.app.data.db.AffirmationFavoriteDao
import com.manifesta.app.data.db.AffirmationFavoriteEntity
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class AffirmationRepository(
    private val dao: AffirmationFavoriteDao,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    /** Id favorit, yang terbaru ditambahkan di awal. */
    val favorites: Flow<List<String>> =
        dao.observeAll().map { list -> list.map { it.affirmationId } }.flowOn(dispatcher)

    suspend fun toggle(id: String, now: Long = System.currentTimeMillis()) = withContext(dispatcher) {
        if (dao.count(id) > 0) dao.delete(id) else dao.insert(AffirmationFavoriteEntity(id, now))
    }
}
