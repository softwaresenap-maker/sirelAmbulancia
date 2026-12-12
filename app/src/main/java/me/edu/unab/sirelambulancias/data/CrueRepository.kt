package me.edu.unab.sirelambulancias.data

import android.util.Log
import androidx.room.withTransaction
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.GeoPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import me.edu.unab.sirelambulancias.data.local.AppDatabase
import me.edu.unab.sirelambulancias.data.local.EstadoRemision
import me.edu.unab.sirelambulancias.data.local.RemisionEntity
import me.edu.unab.sirelambulancias.data.local.TrasladoEntity
import me.edu.unab.sirelambulancias.data.remote.CrueApi
import me.edu.unab.sirelambulancias.util.Formatos
import me.edu.unab.sirelambulancias.util.Geo
import me.edu.unab.sirelambulancias.util.GeoPunto

class CrueRepository(
    private val api: CrueApi,
    private val db: AppDatabase,
    private val firestore: FirebaseFirestore,
    private val applicationScope: CoroutineScope,
) {
    private val remisionDao = db.remisionDao()
    private val trasladoDao = db.trasladoDao()

    val remisiones: Flow<List<RemisionEntity>> = remisionDao.observarTodas()
    val traslados: Flow<List<TrasladoEntity>> = trasladoDao.observarTodos()

    fun observarRemision(id: Int): Flow<RemisionEntity?> = remisionDao.observar(id)
    fun observarTraslado(remisionId: Int): Flow<TrasladoEntity?> = trasladoDao.observarPorRemision(remisionId)
    suspend fun obtenerTraslado(remisionId: Int): TrasladoEntity? = trasladoDao.obtenerPorRemision(remisionId)

    /** Consume la API externa y guarda los registros en la tabla temporal ROOM. Retorna el total recibido. */
    suspend fun sincronizarRemisiones(): Int {
        val respuesta = api.remisionesAceptadas(limit = 100)
        check(respuesta.success) { "La API externa respondió success=false" }
        val entidades = respuesta.datos.orEmpty().map { dto ->
            RemisionEntity(
                id = dto.id,
                fechaRemi = dto.fechaRemi.orEmpty(),
                nombresCompletos = dto.nombresCompletos.orEmpty(),
                apellidosCompletos = dto.apellidosCompletos.orEmpty(),
                institucionSolicitante = dto.institucionSolicitante.orEmpty(),
                institucionAcepta = dto.institucionAcepta.orEmpty(),
                estado = EstadoRemision.POR_INICIAR,
            )
        }
        remisionDao.guardarDesdeApi(entidades)
        return entidades.size
    }

    /** Registra la salida de la ambulancia (fecha/hora + punto A). Idempotente si ya existe. */
    suspend fun iniciarTraslado(remisionId: Int, puntoA: GeoPunto): TrasladoEntity = db.withTransaction {
        trasladoDao.obtenerPorRemision(remisionId)?.let { return@withTransaction it }
        val nuevo = TrasladoEntity(
            remisionId = remisionId,
            fechaHoraSalida = System.currentTimeMillis(),
            puntoALat = puntoA.lat,
            puntoALng = puntoA.lng,
            ruta = Geo.codificarRuta(listOf(puntoA)),
        )
        val id = trasladoDao.insertar(nuevo)
        remisionDao.actualizarEstado(remisionId, EstadoRemision.EN_CURSO)
        nuevo.copy(id = id)
    }

    /** Agrega un punto GPS al recorrido (ignora movimientos menores a 15 m para filtrar ruido). */
    suspend fun registrarPunto(remisionId: Int, punto: GeoPunto) = db.withTransaction {
        val traslado = trasladoDao.obtenerPorRemision(remisionId) ?: return@withTransaction
        if (traslado.terminado) return@withTransaction
        val ruta = traslado.puntosRuta
        val ultimo = ruta.lastOrNull()
        if (ultimo != null && Geo.haversineKm(ultimo, punto) * 1000 < MIN_METROS_ENTRE_PUNTOS) {
            return@withTransaction
        }
        trasladoDao.actualizar(traslado.copy(ruta = Geo.codificarRuta(ruta + punto)))
    }

    /**
     * Completa el registro: fecha/hora de llegada, punto B, minutos y kilómetros recorridos.
     * Cambia el estado de la remisión a "Terminada" y envía una copia a Firebase.
     */
    suspend fun terminarTraslado(remisionId: Int, puntoB: GeoPunto?): TrasladoEntity {
        val terminado = db.withTransaction {
            val traslado = checkNotNull(trasladoDao.obtenerPorRemision(remisionId)) {
                "No existe un traslado iniciado para la remisión #$remisionId"
            }
            if (traslado.terminado) return@withTransaction traslado

            val ruta = traslado.puntosRuta.ifEmpty { listOf(traslado.puntoA) }
            val destino = puntoB ?: ruta.last()
            val rutaFinal = if (ruta.last() == destino) ruta else ruta + destino
            val llegada = System.currentTimeMillis()

            val actualizado = traslado.copy(
                fechaHoraLlegada = llegada,
                puntoBLat = destino.lat,
                puntoBLng = destino.lng,
                tiempoRecorridoMin = (llegada - traslado.fechaHoraSalida) / 60_000,
                distanciaRecorridaKm = Geo.distanciaRutaKm(rutaFinal),
                ruta = Geo.codificarRuta(rutaFinal),
            )
            trasladoDao.actualizar(actualizado)
            remisionDao.actualizarEstado(remisionId, EstadoRemision.TERMINADA)
            actualizado
        }
        respaldarEnLaNube(remisionId, terminado)
        return terminado
    }

    /**
     * Copia la remisión y su traslado a Firestore. Se ejecuta en el scope de la aplicación para que
     * no se cancele al cerrar la pantalla; Firestore encola la escritura si no hay conexión.
     */
    private fun respaldarEnLaNube(remisionId: Int, traslado: TrasladoEntity) {
        applicationScope.launch {
            try {
                val remision = remisionDao.obtener(remisionId)
                val documento = hashMapOf<String, Any?>(
                    "remision_id" to remisionId,
                    "fecha_remi" to remision?.fechaRemi,
                    "nombres_completos" to remision?.nombresCompletos,
                    "apellidos_completos" to remision?.apellidosCompletos,
                    "institucion_solicitante" to remision?.institucionSolicitante,
                    "institucion_acepta" to remision?.institucionAcepta,
                    "estado" to EstadoRemision.TERMINADA,
                    "fecha_hora_salida" to Formatos.fechaHora(traslado.fechaHoraSalida),
                    "fecha_hora_salida_ms" to traslado.fechaHoraSalida,
                    "fecha_hora_llegada" to traslado.fechaHoraLlegada?.let(Formatos::fechaHora),
                    "fecha_hora_llegada_ms" to traslado.fechaHoraLlegada,
                    "tiempo_recorrido_min" to traslado.tiempoRecorridoMin,
                    "distancia_recorrida_km" to traslado.distanciaRecorridaKm,
                    "punto_a" to GeoPoint(traslado.puntoALat, traslado.puntoALng),
                    "punto_b" to traslado.puntoB?.let { GeoPoint(it.lat, it.lng) },
                    "ruta" to traslado.puntosRuta.map { GeoPoint(it.lat, it.lng) },
                    "sincronizado_en" to FieldValue.serverTimestamp(),
                )
                firestore.collection(COLECCION_FIREBASE)
                    .document(remisionId.toString())
                    .set(documento)
                    .await()
                trasladoDao.marcarSincronizado(traslado.id)
            } catch (e: Exception) {
                Log.e(TAG, "No se pudo respaldar el traslado #$remisionId en Firebase", e)
            }
        }
    }

    companion object {
        private const val TAG = "CrueRepository"
        private const val MIN_METROS_ENTRE_PUNTOS = 15.0
        const val COLECCION_FIREBASE = "traslados_ambulancia"
    }
}
