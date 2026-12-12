package me.edu.unab.sirelambulancias.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Coordenada geográfica (latitud, longitud) en grados decimales. */
data class GeoPunto(val lat: Double, val lng: Double) {
    fun texto(): String = String.format(Locale.US, "%.5f, %.5f", lat, lng)
}

object Geo {
    private const val RADIO_TIERRA_KM = 6371.0088

    /** Distancia en línea recta (fórmula de Haversine) entre dos puntos, en kilómetros. */
    fun haversineKm(a: GeoPunto, b: GeoPunto): Double {
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLng = Math.toRadians(b.lng - a.lng)
        val h = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(a.lat)) * cos(Math.toRadians(b.lat)) * sin(dLng / 2) * sin(dLng / 2)
        return 2 * RADIO_TIERRA_KM * atan2(sqrt(h), sqrt(1 - h))
    }

    /** Suma de los tramos del recorrido capturado por GPS, en kilómetros. */
    fun distanciaRutaKm(ruta: List<GeoPunto>): Double =
        ruta.zipWithNext { a, b -> haversineKm(a, b) }.sum()

    /** Serializa la ruta como "lat,lng;lat,lng;..." para guardarla en una columna ROOM. */
    fun codificarRuta(ruta: List<GeoPunto>): String =
        ruta.joinToString(";") { String.format(Locale.US, "%.6f,%.6f", it.lat, it.lng) }

    fun decodificarRuta(texto: String): List<GeoPunto> =
        texto.split(";").mapNotNull { par ->
            val partes = par.split(",")
            if (partes.size != 2) return@mapNotNull null
            val lat = partes[0].trim().toDoubleOrNull()
            val lng = partes[1].trim().toDoubleOrNull()
            if (lat != null && lng != null) GeoPunto(lat, lng) else null
        }
}

object Formatos {
    private val FECHA_HORA: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault())

    fun fechaHora(epochMillis: Long): String = FECHA_HORA.format(Instant.ofEpochMilli(epochMillis))

    fun minutos(min: Long): String = "$min min"

    fun km(km: Double): String = String.format(Locale.US, "%.1f km", km)
}
