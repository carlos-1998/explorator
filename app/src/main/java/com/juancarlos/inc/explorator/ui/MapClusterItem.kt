package com.juancarlos.inc.explorator.ui

import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.clustering.ClusterItem
import com.juancarlos.inc.explorator.data.model.Place

/**
 * Small adapter class that wraps a Place into a ClusterItem for Google Maps Utils clustering.
 */
class MapClusterItem(private val place: Place) : ClusterItem {
    val placeId: Long = place.id
    override fun getPosition(): LatLng = LatLng(place.latitude, place.longitude)
    override fun getTitle(): String? = place.name
    override fun getSnippet(): String? = place.address
    override fun getZIndex(): Float? {
        return null
    }
}
