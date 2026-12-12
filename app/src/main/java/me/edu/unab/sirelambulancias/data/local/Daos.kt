package me.edu.unab.sirelambulancias.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RemisionDao {
    @Query("SELECT * FROM remisiones ORDER BY fecha_remi DESC, id DESC")
    fun observarTodas(): Flow<List<RemisionEntity>>

    @Query("SELECT * FROM remisiones WHERE id = :id")
    fun observar(id: Int): Flow<RemisionEntity?>

    @Query("SELECT * FROM remisiones WHERE id = :id")
    suspend fun obtener(id: Int): RemisionEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertar(remision: RemisionEntity)

    @Update
    suspend fun actualizar(remision: RemisionEntity)

    @Query("UPDATE remisiones SET estado = :estado WHERE id = :id")
    suspend fun actualizarEstado(id: Int, estado: String)

    /** Inserta o actualiza los datos de la API conservando el estado local del traslado. */
    @Transaction
    suspend fun guardarDesdeApi(remisiones: List<RemisionEntity>) {
        remisiones.forEach { nueva ->
            val existente = obtener(nueva.id)
            if (existente == null) insertar(nueva) else actualizar(nueva.copy(estado = existente.estado))
        }
    }
}

@Dao
interface TrasladoDao {
    @Query("SELECT * FROM traslados")
    fun observarTodos(): Flow<List<TrasladoEntity>>

    @Query("SELECT * FROM traslados WHERE remision_id = :remisionId")
    fun observarPorRemision(remisionId: Int): Flow<TrasladoEntity?>

    @Query("SELECT * FROM traslados WHERE remision_id = :remisionId")
    suspend fun obtenerPorRemision(remisionId: Int): TrasladoEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(traslado: TrasladoEntity): Long

    @Update
    suspend fun actualizar(traslado: TrasladoEntity)

    @Query("UPDATE traslados SET sincronizado_nube = 1 WHERE id = :id")
    suspend fun marcarSincronizado(id: Long)
}
