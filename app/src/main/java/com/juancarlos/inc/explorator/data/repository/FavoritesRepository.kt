package com.juancarlos.inc.explorator.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.favoriteStore: DataStore<Preferences> by preferencesDataStore("explorator_favorites")

/**
 * Repositorio local para persistir los lugares marcados como favoritos.
 *
 * La preferencia del usuario se almacena en DataStore para que sobreviva al cierre de la app y
 * permita rehidratar el estado de favorito en la siguiente ejecución.
 */
class FavoritesRepository(private val context: Context) {

    // AI-ASSISTED: el storage local fue preparado con ayuda del agente, pero la lógica de
    // sincronización y toggle de favoritos se ajustó manualmente a la estructura del dominio.
    fun observeFavorites(): Flow<Set<Long>> = context.favoriteStore.data.map { preferences ->
        preferences.asMap().keys
            .filter { it.name.startsWith("favorite_") }
            .mapNotNull { key -> key.name.removePrefix("favorite_").toLongOrNull() }
            .toSet()
    }

    suspend fun toggleFavorite(placeId: Long) {
        val key = stringPreferencesKey("favorite_$placeId")
        context.favoriteStore.edit { preferences ->
            if (preferences.contains(key)) {
                preferences.remove(key)
            } else {
                preferences[key] = placeId.toString()
            }
        }
    }
}
