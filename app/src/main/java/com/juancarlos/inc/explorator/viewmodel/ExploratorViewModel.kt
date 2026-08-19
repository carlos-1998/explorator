package com.juancarlos.inc.explorator.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.juancarlos.inc.explorator.data.api.OverpassApi
import com.juancarlos.inc.explorator.data.model.GoogleUser
import com.juancarlos.inc.explorator.data.model.Place
import com.juancarlos.inc.explorator.data.model.PlaceDetail
import com.juancarlos.inc.explorator.data.repository.FavoritesRepository
import com.juancarlos.inc.explorator.data.repository.PlacesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * ViewModel principal de la app.
 *
 * Centraliza la autenticación, la carga de lugares, la consulta de detalle y la gestión de
 * favoritos, manteniendo la UI desacoplada de la capa REST y del almacenamiento local.
 */
class ExploratorViewModel(application: Application) : AndroidViewModel(application) {

    private val api: OverpassApi = Retrofit.Builder()
        .baseUrl("https://overpass-api.de/")
        .client(
            OkHttpClient.Builder()
                // Add identifying User-Agent and explicit Accept header required by some Overpass instances
                .addInterceptor { chain ->
                    val request = chain.request()
                        .newBuilder()
                        .header(
                            "User-Agent",
                            "Explorator/1.0 (contact: tu-correo@ejemplo.com)"
                        )
                        .build()

                    chain.proceed(request)
                }
                .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY })
                .build()
        )
        .addConverterFactory(GsonConverterFactory.create(Gson()))
        .build()
        .create(OverpassApi::class.java)

    private val placesRepository = PlacesRepository(api)
    private val favoritesRepository = FavoritesRepository(application.applicationContext)

    var signedInUser by mutableStateOf<GoogleUser?>(null)
        private set

    var nearbyPlaces by mutableStateOf<List<Place>>(emptyList())
        private set

    var selectedPlace by mutableStateOf<Place?>(null)
        private set

    var placeDetail by mutableStateOf<PlaceDetail?>(null)
        private set

    var isLoading by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    val favoriteIds: StateFlow<Set<Long>> = favoritesRepository.observeFavorites()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptySet())

    fun onLoginSuccess(user: GoogleUser) {
        signedInUser = user
    }

    fun selectPlace(place: Place) {
        selectedPlace = place
    }

    fun fetchNearbyPlaces(latitude: Double, longitude: Double) {
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            try {
                nearbyPlaces = placesRepository.fetchNearbyPlaces(latitude, longitude)
            } catch (exception: Exception) {
                errorMessage = "No se pudieron cargar los lugares cercanos. Revisa tu conexión."
                nearbyPlaces = emptyList()
            } finally {
                isLoading = false
            }
        }
    }

    fun loadPlaceDetail(place: Place) {
        selectedPlace = place
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            try {
                placeDetail = placesRepository.fetchPlaceDetailBlocking(place)
            } catch (exception: Exception) {
                errorMessage = "No se pudo recuperar el detalle del lugar."
                placeDetail = null
            } finally {
                isLoading = false
            }
        }
    }

    fun toggleFavorite(place: Place) {
        viewModelScope.launch {
            favoritesRepository.toggleFavorite(place.id)
        }
    }
}
