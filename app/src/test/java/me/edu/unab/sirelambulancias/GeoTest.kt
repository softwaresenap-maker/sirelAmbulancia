package me.edu.unab.sirelambulancias

import me.edu.unab.sirelambulancias.util.Geo
import me.edu.unab.sirelambulancias.util.GeoPunto
import org.junit.Assert.assertEquals
import org.junit.Test

class GeoTest {

    @Test
    fun haversine_entrePuntosConocidosDeMonteria() {
        val a = GeoPunto(8.7479, -75.8814)
        val b = GeoPunto(8.7582, -75.8691)
        // ~1.77 km en línea recta
        assertEquals(1.77, Geo.haversineKm(a, b), 0.05)
    }

    @Test
    fun distanciaRuta_sumaTramos() {
        val ruta = listOf(GeoPunto(0.0, 0.0), GeoPunto(0.0, 1.0), GeoPunto(0.0, 2.0))
        assertEquals(2 * Geo.haversineKm(ruta[0], ruta[1]), Geo.distanciaRutaKm(ruta), 1e-9)
    }

    @Test
    fun codificarYDecodificarRuta_esReversible() {
        val ruta = listOf(GeoPunto(8.747900, -75.881400), GeoPunto(8.758200, -75.869100))
        assertEquals(ruta, Geo.decodificarRuta(Geo.codificarRuta(ruta)))
    }

    @Test
    fun decodificarRutaVacia_noFalla() {
        assertEquals(emptyList<GeoPunto>(), Geo.decodificarRuta(""))
    }
}
