package com.juancarlos.inc.explorator.data.repository

import com.juancarlos.inc.explorator.data.api.OverpassApi
import com.juancarlos.inc.explorator.data.model.Place
import com.juancarlos.inc.explorator.data.model.PlaceDetail
import kotlinx.coroutines.runBlocking
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Repositorio encargado del consumo y transformación de datos de lugares cercanos.
 *
 * Este módulo centraliza la lógica del endpoint principal y del detalle asincrónico/síncrono,
 * proporcionando una capa de dominio limpia para la UI.
 */
class PlacesRepository(private val api: OverpassApi) {

    suspend fun fetchNearbyPlaces(latitude: Double, longitude: Double): List<Place> {
        val query = buildNearbyQuery(latitude, longitude)
        val response = api.query(query)

        return response.elements.mapNotNull { element ->
            val tags = element.tags
            val latitudeValue = element.lat ?: return@mapNotNull null
            val longitudeValue = element.lon ?: return@mapNotNull null

            val name = tags["name"]
                ?: tags["amenity"]
                ?: tags["tourism"]
                ?: tags["shop"]
                ?: "Lugar cercano"

            val category = tags["amenity"]
                ?: tags["tourism"]
                ?: tags["shop"]
                ?: "punto de interés"

            Place(
                id = element.id,
                name = name,
                latitude = latitudeValue,
                longitude = longitudeValue,
                category = category,
                address = tags["addr:street"] ?: tags["addr:city"],
                description = "Punto de interés catalogado por OpenStreetMap.",
                distanceKm = haversineKm(latitude, longitude, latitudeValue, longitudeValue)
            )
        }.sortedBy { it.distanceKm }
    }

    // AI-ASSISTED: la consulta de detalle se mantiene bloqueante intencionalmente para
    // demostrar la diferencia entre flujo asíncrono en la lista y acceso secuencial en detalle.
    fun fetchPlaceDetailBlocking(place: Place): PlaceDetail {
        val query = """
            [out:json];
            node(${place.id});
            out body;
        """.trimIndent()

        val element = runBlocking { api.query(query).elements.firstOrNull() }
        val tags = element?.tags.orEmpty()
        val detailText = buildString {
            append("Categoría: ${tags["amenity"] ?: tags["tourism"] ?: tags["shop"] ?: place.category}\n")
            append("Etiqueta: ${tags["name"] ?: place.name}\n")
            append("Dirección: ${tags["addr:street"] ?: tags["addr:city"] ?: place.address ?: "No disponible"}")
        }

        return PlaceDetail(
            place = place.copy(
                category = tags["amenity"] ?: tags["tourism"] ?: tags["shop"] ?: place.category,
                description = detailText
            ),
            extraDescription = detailText
        )
    }

    private fun buildNearbyQuery(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int = 2000
    ): String {
        return """
        [out:json][timeout:25];
        (
          nwr["amenity"](around:$radiusMeters,$latitude,$longitude);
          nwr["tourism"](around:$radiusMeters,$latitude,$longitude);
          nwr["shop"](around:$radiusMeters,$latitude,$longitude);
        );
        out center tags;
    """.trimIndent()
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadius = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadius * c
    }
}
