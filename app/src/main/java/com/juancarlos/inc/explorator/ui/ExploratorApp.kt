package com.juancarlos.inc.explorator.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresPermission
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import kotlinx.coroutines.launch
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import coil.compose.AsyncImage
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.juancarlos.inc.explorator.data.model.GoogleUser
import com.juancarlos.inc.explorator.data.model.Place
import com.juancarlos.inc.explorator.viewmodel.ExploratorViewModel
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions

@Composable
fun ExploratorApp() {
    val navController = rememberNavController()
    val viewModel: ExploratorViewModel = viewModel()

    NavHost(navController = navController, startDestination = "login") {
        composable("login") {
            LoginScreen(
                viewModel = viewModel,
                onLoginSuccess = {
                    navController.navigate("nearby") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }

        composable("nearby") {
            NearbyPlacesScreen(
                viewModel = viewModel,
                onOpenPlace = { place ->
                    viewModel.selectPlace(place)
                    navController.navigate("detail/${place.id}")
                }
            )
        }

        composable(
            route = "detail/{placeId}",
            arguments = listOf(navArgument("placeId") { type = NavType.LongType })
        ) { backStackEntry ->
            val placeId = backStackEntry.arguments?.getLong("placeId") ?: return@composable
            val selected = viewModel.nearbyPlaces.firstOrNull { it.id == placeId } ?: viewModel.selectedPlace
            if (selected != null) {
                PlaceDetailScreen(
                    viewModel = viewModel,
                    place = selected,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
fun LoginScreen(viewModel: ExploratorViewModel, onLoginSuccess: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var loginError by remember { mutableStateOf<String?>(null) }

    val credentialManager = remember { CredentialManager.create(context) }
    val googleIdRequest = remember {
        GetCredentialRequest.Builder()
            .addCredentialOption(
                GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId("392186991677-kjip4a3j06vcitrdpalpn4qs2pime285.apps.googleusercontent.com")
                    .build()
            )
            .build()
    }

    val handleGoogleLogin: () -> Unit = {
        scope.launch {
            try {
                val result = credentialManager.getCredential(
                    context = context,
                    request = googleIdRequest
                )
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(result.credential.data)
                val user = GoogleUser(
                    id = googleIdTokenCredential.id,
                    displayName = googleIdTokenCredential.displayName ?: "Usuario",
                    photoUrl = googleIdTokenCredential.profilePictureUri?.toString()
                )
                viewModel.onLoginSuccess(user)
                loginError = null
                onLoginSuccess()
            } catch (exception: GetCredentialException) {
                Log.e("ExploratorLogin", "Credential Manager falló o canceló la autenticación", exception)
                loginError = "La autenticación de Google falló o fue cancelada."
            } catch (exception: GoogleIdTokenParsingException) {
                Log.e("ExploratorLogin", "No se pudo parsear el token de Google", exception)
                loginError = "La autenticación de Google falló al procesar el token."
            } catch (exception: Exception) {
                Log.e("ExploratorLogin", "Error inesperado en Google Sign-In", exception)
                loginError = "La autenticación de Google falló o fue cancelada."
            }
        }
    }

    LaunchedEffect(viewModel.signedInUser) {
        if (viewModel.signedInUser != null) {
            onLoginSuccess()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F4F2)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.72f)
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (viewModel.signedInUser != null) {
                AsyncImage(
                    model = viewModel.signedInUser?.photoUrl ?: "https://via.placeholder.com/80",
                    contentDescription = "Foto del usuario",
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Bienvenido, ${viewModel.signedInUser?.displayName ?: "Usuario"}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1F2125)
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            Box(
                modifier = Modifier
                    .size(86.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFCDE8FF)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    modifier = Modifier.size(38.dp),
                    tint = Color(0xFF4084E6)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Explorar de\nlugares",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1F2125),
                textAlign = TextAlign.Center,
                lineHeight = 36.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Descubre puntos de interés\ncerca de ti",
                fontSize = 16.sp,
                color = Color(0xFF6B6F74),
                textAlign = TextAlign.Center,
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            OutlinedButton(
                onClick = handleGoogleLogin,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Search, contentDescription = null)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Continuar con Google")
                }
            }

            if (loginError != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(text = loginError!!, color = Color(0xFFB00020), fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Al continuar aceptas los términos\ny el uso de tu ubicación",
                fontSize = 11.sp,
                color = Color(0xFF7A7D82),
                textAlign = TextAlign.Center,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
fun NearbyPlacesScreen(viewModel: ExploratorViewModel, onOpenPlace: (Place) -> Unit) {
    val context = LocalContext.current
    val favorites by viewModel.favoriteIds.collectAsState()
    var currentLocation by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var listMode by remember { mutableStateOf(false) }

    var pendingSearch by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (granted) {
            // Resolve and store location; if a search was pending, execute it.
            fetchCurrentLocation(context) { latitude, longitude ->
                currentLocation = latitude to longitude
                if (pendingSearch) {
                    pendingSearch = false
                    viewModel.fetchNearbyPlaces(latitude, longitude)
                }
            }
        } else {
            // reset pending if permissions denied
            pendingSearch = false
        }
    }

    LaunchedEffect(Unit) {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted || coarseGranted) {
            fetchCurrentLocation(context) { latitude, longitude ->
                currentLocation = latitude to longitude
            }
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    Scaffold { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF5F4F2))
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Hola, ${viewModel.signedInUser?.displayName ?: "Usuario"}",
                    color = Color(0xFF1F2125),
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
                IconButton(onClick = {
                    // Refresh only the stored current location; do not trigger API fetch automatically.
                    fetchCurrentLocation(context) { latitude, longitude ->
                        currentLocation = latitude to longitude
                    }
                }) {
                    Icon(Icons.Filled.LocationOn, contentDescription = "Actualizar ubicación")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            var searchQuery by remember { mutableStateOf("") }
            var locationError by remember { mutableStateOf<String?>(null) }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { new -> searchQuery = new },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFEAE7E3)),
                placeholder = { Text("Buscar lugares", color = Color(0xFF6A6E72), fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFF6A6E72)) },
                trailingIcon = {
                    IconButton(onClick = {
                        // Always attempt to request a fresh location before searching.
                        val fineGranted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        val coarseGranted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED

                        val callWith = { lat: Double, lon: Double ->
                            if (kotlin.math.abs(lat) < 0.0001 && kotlin.math.abs(lon) < 0.0001) {
                                locationError = "No se pudo determinar una ubicación válida. Activa ubicación y reintenta."
                            } else {
                                locationError = null
                                currentLocation = lat to lon
                                viewModel.fetchNearbyPlaces(lat, lon)
                            }
                        }

                        if (fineGranted || coarseGranted) {
                            // Request a fresh location and search.
                            fetchCurrentLocation(context) { latitude, longitude ->
                                callWith(latitude, longitude)
                            }
                        } else {
                            // Request permissions first and mark pendingSearch
                            pendingSearch = true
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    }) {
                        Icon(Icons.Filled.Search, contentDescription = "Buscar")
                    }
                },

                singleLine = true,
                shape = RoundedCornerShape(18.dp)
            )

            // show location error if present
            if (locationError != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = locationError!!, color = Color(0xFFB00020), fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (viewModel.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (viewModel.errorMessage != null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = viewModel.errorMessage.orEmpty(), color = Color(0xFFB00020))
                }
            } else if (viewModel.nearbyPlaces.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Sin resultados cercanos.")
                }
            } else if (!listMode) {
                    val userLocation = currentLocation ?: run { 0.0 to 0.0 }

                // Use Google MapView inside Compose and hook lifecycle events so the map behaves correctly.
                val mapContext = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current
                val mapView = remember { MapView(mapContext) }
                DisposableEffect(lifecycleOwner, mapView) {
                    val lifecycle = lifecycleOwner.lifecycle
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_CREATE -> mapView.onCreate(null)
                            Lifecycle.Event.ON_START -> mapView.onStart()
                            Lifecycle.Event.ON_RESUME -> mapView.onResume()
                            Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                            Lifecycle.Event.ON_STOP -> mapView.onStop()
                            Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                            else -> {}
                        }
                    }
                    lifecycle.addObserver(observer)
                    onDispose { lifecycle.removeObserver(observer) }
                }

                AndroidView(
                    { mapView },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                ) { mv ->
                    mv.getMapAsync { gmap ->
                        // Enable useful UI controls
                        gmap.uiSettings.isMapToolbarEnabled = false
                        gmap.uiSettings.isZoomControlsEnabled = true
                        gmap.uiSettings.isZoomGesturesEnabled = true
                        gmap.uiSettings.isCompassEnabled = true
                        gmap.clear()

                        val userLatLng = LatLng(userLocation.first, userLocation.second)
                        if (userLocation.first != 0.0 || userLocation.second != 0.0) {
                            gmap.addMarker(MarkerOptions().position(userLatLng).title("Tu ubicación"))
                            gmap.moveCamera(CameraUpdateFactory.newLatLngZoom(userLatLng, 15f))
                        }

                        // Setup ClusterManager to avoid massive pin overlap
                        val clusterManager = com.google.maps.android.clustering.ClusterManager<MapClusterItem>(mv.context, gmap)
                        // let the map delegate camera idle and marker clicks to the cluster manager
                        gmap.setOnCameraIdleListener(clusterManager)
                        gmap.setOnMarkerClickListener(clusterManager)

                        // add items
                        viewModel.nearbyPlaces.forEach { place ->
                            val item = MapClusterItem(place)
                            clusterManager.addItem(item)
                        }

                        // cluster and render
                        clusterManager.cluster()

                        // handle clicks on individual cluster items
                        clusterManager.setOnClusterItemClickListener { item ->
                            val place = viewModel.nearbyPlaces.firstOrNull { it.id == item.placeId }
                            if (place != null) {
                                onOpenPlace(place)
                                true
                            } else false
                        }

                        // handle cluster clicks (zoom into cluster)
                        clusterManager.setOnClusterClickListener { cluster ->
                            // Zoom in on cluster area
                            val boundsBuilder = com.google.android.gms.maps.model.LatLngBounds.builder()
                            cluster.items.forEach { boundsBuilder.include(it.position) }
                            val bounds = boundsBuilder.build()
                            gmap.animateCamera(com.google.android.gms.maps.CameraUpdateFactory.newLatLngBounds(bounds, 100))
                            true
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                TabRow(selectedTabIndex = 0) {
                    Tab(selected = !listMode, onClick = { listMode = false }, text = { Text("Mapa") }, icon = { Icon(Icons.Filled.Map, contentDescription = null) })
                    Tab(selected = listMode, onClick = { listMode = true }, text = { Text("Lista") }, icon = { Icon(Icons.Filled.ViewList, contentDescription = null) })
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(viewModel.nearbyPlaces) { place ->
                        PlaceListRow(place, favorites.contains(place.id), onClick = { onOpenPlace(place) }, onFavoriteClick = { viewModel.toggleFavorite(place) })
                    }
                }
            } else {
                TabRow(selectedTabIndex = 1) {
                    Tab(selected = !listMode, onClick = { listMode = false }, text = { Text("Mapa") }, icon = { Icon(Icons.Filled.Map, contentDescription = null) })
                    Tab(selected = listMode, onClick = { listMode = true }, text = { Text("Lista") }, icon = { Icon(Icons.Filled.ViewList, contentDescription = null) })
                }
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(viewModel.nearbyPlaces) { place ->
                        PlaceListRow(place, favorites.contains(place.id), onClick = { onOpenPlace(place) }, onFavoriteClick = { viewModel.toggleFavorite(place) })
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaceListRow(
    place: Place,
    isFavorite: Boolean,
    onFavoriteClick: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEDE4D8)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFFDE785D))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(place.name, fontWeight = FontWeight.Bold, color = Color(0xFF1F2125))
                    Text("${"%.2f".format(place.distanceKm)} km • abierto", fontSize = 11.sp, color = Color(0xFF6A6E72))
                }
            }

            IconButton(onClick = onFavoriteClick) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = "Favorito",
                    tint = if (isFavorite) Color(0xFFEB6A5A) else Color(0xFF2F3034)
                )
            }
        }
    }
}

@Composable
fun PlaceDetailScreen(viewModel: ExploratorViewModel, place: Place, onBack: () -> Unit) {
    val favorites by viewModel.favoriteIds.collectAsState()
    val isFavorite = favorites.contains(place.id)

    LaunchedEffect(place.id) {
        viewModel.loadPlaceDetail(place)
    }

    Scaffold { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF5F4F2))
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás")
                }
                IconButton(onClick = { viewModel.toggleFavorite(place) }) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Favorito",
                        tint = if (isFavorite) Color(0xFFEB6A5A) else Color(0xFF2F3034)
                    )
                }
            }

            if (viewModel.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFFBDE7D7)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(46.dp), tint = Color(0xFF2F7F62))
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(place.name, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1F2125))
                Text("${"%.2f".format(place.distanceKm)} km desde tu ubicación", color = Color(0xFF6A6E72), fontSize = 12.sp)

                Spacer(modifier = Modifier.height(18.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("4.6", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1F2125))
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFFF3C950))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Abierto", fontWeight = FontWeight.Bold, color = Color(0xFF1F2125), fontSize = 12.sp)
                        Text("hasta 20:00", color = Color(0xFF6A6E72), fontSize = 11.sp)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                DetailInfoChip("Plaza pública con áreas verdes")
                DetailInfoChip("Lunes a domingo, 7:00 - 20:00")

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = { viewModel.toggleFavorite(place) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isFavorite) "Quitar de favoritos" else "Marcar como favorito")
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = viewModel.placeDetail?.extraDescription ?: place.description.orEmpty(),
                    color = Color(0xFF454A50),
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
            }
        }
    }
}

@Composable
private fun DetailInfoChip(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFF0EFEF))
            .border(1.dp, Color(0xFFE0DBD7), RoundedCornerShape(14.dp))
            .padding(start = 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(text, color = Color(0xFF4C5055), fontSize = 12.sp)
    }
}

@RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
private fun fetchCurrentLocation(
    context: Context,
    onLocationResolved: (Double, Double) -> Unit
) {
    val client = LocationServices.getFusedLocationProviderClient(context)
    // First try current high-accuracy request
    client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
        .addOnSuccessListener { loc ->
            if (loc != null) {
                onLocationResolved(loc.latitude, loc.longitude)
            } else {
                // Fallback to last known location
                client.lastLocation.addOnSuccessListener { last ->
                    if (last != null) onLocationResolved(last.latitude, last.longitude)
                }
            }
        }
}
