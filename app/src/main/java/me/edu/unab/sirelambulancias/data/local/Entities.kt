package me.edu.unab.sirelambulancias.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import me.edu.unab.sirelambulancias.util.Geo
import me.edu.unab.sirelambulancias.util.GeoPunto

object EstadoRemision {
    const val POR_INICIAR = "Por Iniciar"
    const val EN_CURSO = "En Curso"
    const val TERMINADA = "Terminada"
}

/** Tabla temporal con las remisiones consumidas de la API externa del CRUE. */
@Entity(tableName = "remisiones")
data class RemisionEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: Int,
    @ColumnInfo(name = "fecha_remi") val fechaRemi: String,
    @ColumnInfo(name = "nombres_completos") val nombresCompletos: String,
    @ColumnInfo(name = "apellidos_completos") val apellidosCompletos: String,
    @ColumnInfo(name = "institucion_solicitante") val institucionSolicitante: String,
    @ColumnInfo(name = "institucion_acepta") val institucionAcepta: String,
    @ColumnInfo(name = "estado") val estado: String = EstadoRemision.POR_INICIAR,
) {
    val paciente: String get() = "$nombresCompletos $apellidosCompletos".trim()
}

/** Datos capturados del traslado del paciente en la ambulancia. */
@Entity(
    tableName = "traslados",
    indices = [Index(value = ["remision_id"], unique = true)],
)
data class TrasladoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "remision_id") val remisionId: Int,
    /** Fecha/Hora en que sale la ambulancia (inicia el recorrido), epoch millis. */
    @ColumnInfo(name = "fecha_hora_salida") val fechaHoraSalida: Long,
    /** Fecha/Hora en que llega la ambulancia (finaliza el recorrido), epoch millis. */
    @ColumnInfo(name = "fecha_hora_llegada") val fechaHoraLlegada: Long? = null,
    /** Minutos empleados del punto A al punto B. */
    @ColumnInfo(name = "tiempo_recorrido_min") val tiempoRecorridoMin: Long? = null,
    /** Kilómetros recorridos del punto A al punto B. */
    @ColumnInfo(name = "distancia_recorrida_km") val distanciaRecorridaKm: Double? = null,
    @ColumnInfo(name = "punto_a_lat") val puntoALat: Double,
    @ColumnInfo(name = "punto_a_lng") val puntoALng: Double,
    @ColumnInfo(name = "punto_b_lat") val puntoBLat: Double? = null,
    @ColumnInfo(name = "punto_b_lng") val puntoBLng: Double? = null,
    /** Puntos GPS intermedios, codificados con [Geo.codificarRuta]. */
    @ColumnInfo(name = "ruta") val ruta: String = "",
    @ColumnInfo(name = "sincronizado_nube") val sincronizadoNube: Boolean = false,
) {
    val terminado: Boolean get() = fechaHoraLlegada != null
    val puntoA: GeoPunto get() = GeoPunto(puntoALat, puntoALng)
    val puntoB: GeoPunto?
        get() = if (puntoBLat != null && puntoBLng != null) GeoPunto(puntoBLat, puntoBLng) else null
    val puntosRuta: List<GeoPunto> get() = Geo.decodificarRuta(ruta)
}
