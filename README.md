# Explorator

Explorator es una aplicación Android para descubrir puntos de interés cercanos usando la ubicación del dispositivo y la API Overpass (OpenStreetMap). Incluye mapa/lista, detalle de lugar y favoritos locales.

## Características principales

- Login con Google Sign-In (opcional, requiere configurar OAuth).
- Permisos de ubicación (ACCESS_FINE_LOCATION / ACCESS_COARSE_LOCATION).
- Búsqueda bajo demanda: la consulta a Overpass se hace cuando el usuario pulsa el botón "Buscar".
- Mapas: integrado con Google Maps (requiere API key) y controles de zoom habilitados.
- Persistencia de favoritos con DataStore.

## Cómo ejecutar

1. Abre el proyecto en Android Studio.
2. Reemplaza la meta-data del API Key de Google Maps en `app/src/main/AndroidManifest.xml`:

   `<meta-data android:name="com.google.android.geo.API_KEY" android:value="YOUR_API_KEY_HERE" />`

   Por favor sustituye `YOUR_API_KEY_HERE` por tu key y habilita "Maps SDK for Android" en Google Cloud.

3. Sincroniza Gradle.
4. Ejecuta la app en un dispositivo o emulador con servicios de Google.
5. Concede permisos de ubicación. Pulsa el icono de ubicación para resolver la posición y pulsa el icono de búsqueda dentro del campo para solicitar lugares alrededor de tu dispositivo.

## Notas técnicas y cambios recientes

Estos cambios fueron aplicados para mejorar la experiencia y corregir bugs detectados durante la entrevista:

- Caja de búsqueda: se reemplazó el placeholder estático por un `OutlinedTextField` editable y con un botón de búsqueda (trailing icon) que lanza la consulta.
- Llamadas a Overpass: se agregó un interceptor de OkHttp para identificar el cliente (User-Agent) y evitar rechazos; por defecto se recomienda no establecer `Accept: application/json` si el mirror responde con text/plain en errores.
- Invocación a Overpass: la consulta se envía al pulsar el botón; antes la app podía llamar automáticamente. Si no hay permisos se solicita y entonces realiza la búsqueda.
- Ubicación: se usa `FusedLocationProviderClient.getCurrentLocation` y, como fallback, `lastLocation` si la primera devuelve null. Se validan coordenadas (no llamar si son 0.0,0.0).
- Mapas: se sustituyó osmdroid por Google Maps `MapView` integrado en Compose y conectado al ciclo de vida. Marcadores usan `marker.tag` con el id del lugar para abrir detalle al pulsar.
- Controles de mapa: habilitados zoom controls, gestos de zoom y brújula.
- Evitar resultados lejanos: la búsqueda ahora siempre pide una ubicación fresca del dispositivo antes de llamar al API; además se muestra un mensaje de error si la ubicación es inválida.

## Overpass API (advertencias y recomendaciones)

- Endpoint usado: `https://overpass-api.de/api/interpreter` con POST y campo form `data` que contiene la query (incluye `[out:json]`).
- Problemas comunes: algunos mirrors devuelven errores con `Content-Type: text/plain` y rechazan clientes que solo aceptan `application/json` (406). Si se obtiene 406, probar otro mirror (por ejemplo `https://overpass.kumi.systems/`) o permitir `Accept: */*`.
- Recomendación: incluye un `User-Agent` identificable en las peticiones (política de Overpass).

## Configuraciones recomendadas

- Radio de búsqueda: actualmente 2000 m por defecto. Para un comportamiento más cercano al dispositivo cambiar `radiusMeters` en `PlacesRepository.buildNearbyQuery` (p. ej. 500 m).
- Clustering: si hay muchos marcadores, habilitar clustering de Google Maps para agrupar pins (recomendado para escalabilidad). Este proyecto ahora incluye clustering usando `com.google.maps.android:android-maps-utils`. El mapa agrupa automáticamente los marcadores y permite hacer zoom en clusters para ver elementos individuales.

## Solución de problemas rápidos

- Si siempre ves los mismos lugares: revisa que la app tenga permisos de ubicación y que el botón Buscar obtenga la ubicación del dispositivo (se muestra un mensaje si la ubicación no es válida).
- Si recibes 406 de Overpass: revisa los headers o usa otro mirror.
- Errores de compilación relacionados con TextFieldDefaults: se han aplicado variantes compatibles con la versión de Material3 incluida en bom; sincroniza Gradle y limpia la build.

## Uso de IA

El proyecto incluye cambios realizados con asistencia de IA. A continuación se detalla con honestidad y precisión:

- Herramienta(s) de IA utilizadas:
  - GitHub Copilot CLI (agent) — asistente de línea de comandos para editar y aplicar parches en el repositorio.
  - Modelo subyacente: gpt-5-mini (proveedor interno del agente que respondió a las consultas de código).

- Tareas concretas realizadas con asistencia de IA:
  - Reemplazo de la caja de búsqueda por `OutlinedTextField` y manejo del botón de búsqueda.
  - Depuración y corrección de incompatibilidades de Material3 (TextFieldDefaults).
  - Integración de Google Maps `MapView` dentro de Compose y manejo del ciclo de vida del MapView.
  - Habilitación de controles de zoom, manejo de marcadores y navegación al detalle desde marcadores.
  - Mejora del flujo de ubicación: solicitud de `getCurrentLocation` + fallback a `lastLocation`, validación de coordenadas y control de permisos (`pendingSearch`).
  - Ajustes en Retrofit/OkHttp (User-Agent y logging) para depurar el 406 de Overpass.
  - Varias ediciones pequeñas en UI y comportamiento (sólo invocar API al pulsar Buscar, mostrar mensajes de error útiles).

- Partes desarrolladas sin asistencia de IA (por el candidato humano):
  - Modelos de datos originales y estructura del proyecto que ya estaban en el repo.
  - Decisiones de diseño sobre arquitectura general (ViewModel/Repository/Compose) y uso de DataStore para favoritos.
  - Pruebas en dispositivo y verificación manual del comportamiento interactivo.
  - Cambios que requirieron juicio de producto: elección de mantener búsqueda bajo demanda, mensajes de UX y estilos visuales.

- Transparencia y trazabilidad:
  - En el código hay marcas `// AI-ASSISTED` en bloques donde la IA propuso o realizó cambios relevantes. Revisa los commits/edits para trazar cada modificación.

