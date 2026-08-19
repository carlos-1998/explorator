package com.juancarlos.inc.explorator.data.api

import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST

/**
 * Contrato REST para consultar la API de Overpass (OpenStreetMap).
 *
 * La API pública expone un endpoint de consulta por formulario, por lo que se usa una
 * solicitud POST con el payload en el campo `data`.
 */
interface OverpassApi {
    @FormUrlEncoded
    @POST("api/interpreter")
    suspend fun query(@Field("data") data: String): OverpassResponse
}

/**
 * Respuesta JSON genérica de Overpass.
 */
data class OverpassResponse(
    val elements: List<OverpassElement> = emptyList()
)

/**
 * Elemento individual devuelto por Overpass, normalmente un node con etiquetas.
 */
data class OverpassElement(
    val id: Long,
    val lat: Double? = null,
    val lon: Double? = null,
    val tags: Map<String, String> = emptyMap()
)
