package com.juancarlos.inc.explorator.data.model

/**
 * Modelo de dominio para un lugar cercano.
 *
 * Representa la entidad mínima necesaria para mostrar el punto en el mapa, listar la
 * información básica y calcular la distancia desde la ubicación actual del usuario.
 */
data class Place(
    val id: Long,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val category: String,
    val address: String? = null,
    val description: String? = null,
    val distanceKm: Double = 0.0
)

/**
 * Detalle ampliado del lugar consultado mediante una segunda llamada REST.
 */
data class PlaceDetail(
    val place: Place,
    val extraDescription: String
)

/**
 * Perfil básico del usuario autenticado con Google.
 */
data class GoogleUser(
    val id: String,
    val displayName: String,
    val photoUrl: String?
)
