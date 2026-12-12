package me.edu.unab.sirelambulancias.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import me.edu.unab.sirelambulancias.ui.theme.CruePrimary
import me.edu.unab.sirelambulancias.ui.theme.CruePrimaryContainer
import me.edu.unab.sirelambulancias.ui.theme.CrueSuccess
import me.edu.unab.sirelambulancias.util.GeoPunto
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

/**
 * Mapa pequeño con el recorrido de la ambulancia del punto A al punto B.
 * Si el traslado está en curso, [posicionActual] muestra la ambulancia (AMB).
 */
@SuppressLint("ClickableViewAccessibility")
@Composable
fun RouteMap(
    ruta: List<GeoPunto>,
    puntoA: GeoPunto?,
    puntoB: GeoPunto?,
    modifier: Modifier = Modifier,
    posicionActual: GeoPunto? = null,
    etiquetaDestino: String = "Punto B (Destino)",
) {
    if (puntoA == null) {
        Box(
            modifier.background(MaterialTheme.colorScheme.surfaceContainer),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Filled.Map, contentDescription = null, tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(32.dp))
                Text("Sin recorrido registrado", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.SHOW_AND_FADEOUT)
            controller.setZoom(15.0)
            // Evita que el scroll de la pantalla "robe" los gestos del mapa.
            setOnTouchListener { v, _ ->
                v.parent?.requestDisallowInterceptTouchEvent(true)
                false
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) mapView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { map -> dibujarRecorrido(map, ruta, puntoA, puntoB, posicionActual, etiquetaDestino) },
    )
}

private fun dibujarRecorrido(
    map: MapView,
    ruta: List<GeoPunto>,
    puntoA: GeoPunto,
    puntoB: GeoPunto?,
    actual: GeoPunto?,
    etiquetaDestino: String,
) {
    map.overlays.clear()

    val puntos = buildList {
        addAll(ruta.ifEmpty { listOf(puntoA) })
        if (puntoB != null && lastOrNull() != puntoB) add(puntoB)
    }.map { GeoPoint(it.lat, it.lng) }

    if (puntos.size >= 2) {
        map.overlays.add(Polyline(map).apply {
            setPoints(puntos)
            outlinePaint.color = CruePrimaryContainer.toArgb()
            outlinePaint.strokeWidth = 10f
            outlinePaint.strokeCap = Paint.Cap.ROUND
        })
    }

    map.overlays.add(marcador(map, puntoA, "A", CruePrimary.toArgb(), "Punto A (Origen)"))
    when {
        puntoB != null -> map.overlays.add(marcador(map, puntoB, "B", CrueSuccess.toArgb(), etiquetaDestino))
        actual != null -> map.overlays.add(marcador(map, actual, "AMB", CruePrimaryContainer.toArgb(), "Ambulancia"))
    }

    val visibles = puntos + listOfNotNull(actual?.let { GeoPoint(it.lat, it.lng) })
    val ajustar = {
        if (visibles.distinct().size < 2) {
            map.controller.setZoom(16.0)
            map.controller.setCenter(visibles.first())
        } else {
            map.zoomToBoundingBox(BoundingBox.fromGeoPointsSafe(visibles), false, 64)
        }
    }
    if (map.width > 0 && map.height > 0) ajustar() else map.addOnFirstLayoutListener { _, _, _, _, _ -> ajustar() }
    map.invalidate()
}

private fun marcador(map: MapView, punto: GeoPunto, letra: String, color: Int, titulo: String): Marker =
    Marker(map).apply {
        position = GeoPoint(punto.lat, punto.lng)
        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
        icon = iconoCirculo(map.context, letra, color)
        title = titulo
        snippet = punto.texto()
    }

/** Círculo de color con una etiqueta blanca (A, B, AMB), igual al diseño. */
private fun iconoCirculo(context: Context, texto: String, color: Int): Drawable {
    val density = context.resources.displayMetrics.density
    val tam = ((if (texto.length > 1) 34 else 26) * density).toInt()
    val bitmap = Bitmap.createBitmap(tam, tam, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val radio = tam / 2f
    canvas.drawCircle(radio, radio, radio, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = android.graphics.Color.WHITE })
    canvas.drawCircle(radio, radio, radio - 2.5f * density, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = android.graphics.Color.WHITE
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
        textSize = (if (texto.length > 1) 10 else 13) * density
    }
    canvas.drawText(texto, radio, radio - (textPaint.descent() + textPaint.ascent()) / 2, textPaint)
    return BitmapDrawable(context.resources, bitmap)
}
