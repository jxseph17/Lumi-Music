# Lumi Music

Reproductor musical Android real (Kotlin · Jetpack Compose · Media3/ExoPlayer) con tema oscuro, acentos rosa y superficies tipo *liquid glass*.

- **Paquete:** `com.lumi.music`
- **APK listo:** `artifacts/LumiMusic-1.0.0-debug.apk` (firmado con clave debug, instalable)
- **Android:** 8.0 (API 26) en adelante · compila contra API 35
- **Idioma de la interfaz:** español

## Qué funciona de verdad

**Reproductor (Media3/ExoPlayer, `MediaSessionService`)**
- Reproducción real de audio local (MediaStore + archivos importados) y de catálogos online autorizados.
- Play/pausa, anterior/siguiente, barra de progreso interactiva, ±10 s, cola editable (mover/quitar), aleatorio, repetir canción/lista.
- Reproducción en segundo plano mediante servicio en primer plano, notificación multimedia, controles de pantalla de bloqueo y botones de auriculares/Bluetooth (MediaSession).
- Recuperación tras cerrar la actividad: el servicio y la sesión siguen vivos; "Continuar escuchando" usa el historial persistido.
- Volumen del sistema real (`AudioManager`), temporizador de apagado, fundido de entrada/salida (crossfade sin mezcla superpuesta), gapless cuando el formato lo permite.
- Historial y estadísticas reales: se registran al superar 5 s de escucha.
- Android Auto: árbol de navegación real (recientes, favoritos, listas, descargas, música local).
- Widget de pantalla de inicio: título/artista y botones que envían acciones al servicio.

**Catálogo online (legal, sin extraer audio de YouTube/Spotify)**
- **Audius** (activo por defecto, sin clave): `api.audius.co` v1 — tendencias, búsqueda de canciones/artistas/listas, playlists, artistas. Streaming desde el `stream` público del propio catálogo.
- **Jamendo** (opcional): música Creative Commons; requiere un `client_id` gratuito de <https://devportal.jamendo.com/> pegada en Ajustes.
- **LRCLIB** (sin clave): letras sincronizadas cuando existe coincidencia.
- Descubrimiento, radios por canción/artista, mezclas, estados de ánimo y géneros construidos con resultados reales del catálogo, no con pistas inventadas.

**Biblioteca y offline**
- Favoritos, listas (crear/renombrar/portada/ordenar/añadir/quitar/eliminar), artistas seguidos, historial, orden por nombre/artista/álbum/fecha.
- Importación SAF de MP3, FLAC, WAV, M4A, etc.; lectura de metadatos y portada incrustada con `MediaMetadataRetriever`.
- Escaneo de música del teléfono vía MediaStore.
- Descargas con WorkManager: progreso persistido, reanudación por `Range` cuando el servidor lo permite, tamaño por canción, borrado individual o total, reintento, restricción Wi-Fi.
- Exportar/restaurar biblioteca (listas + favoritos) a JSON con el selector de archivos.

**Audio**
- Ecualizador real con las bandas del dispositivo (`android.media.audiofx.Equalizer`), presets del sistema, niveles guardados.
- Amplificador de graves y virtualizador con detección de soporte (`strengthSupported`).
- Normalización con `LoudnessEnhancer` (ganancia ajustable).

**Ajustes**
- AMOLED, color de acento, animaciones, portada animada.
- Calidad de streaming (afecta a Jamendo; Audius publica un único flujo), crossfade, gapless, autoplay, normalización.
- Almacenamiento/caché, descargas, escaneo local, estadísticas.
- Portada en la notificación (real: se omite del `MediaItem`), controles multimedia.
- Privacidad: borrar historial/búsquedas, exportar/restaurar, gestionar descargas.
- Proveedores y estado de Jamendo.

## Compilar e instalar

Requisitos: JDK 17, Android SDK Platform 35 + Build-Tools 35.

```bash
# SDK local
echo "sdk.dir=/ruta/a/Android/Sdk" > local.properties

./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk

adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Con Android Studio: abrir la carpeta del proyecto, sincronizar Gradle y ejecutar en el dispositivo.

> El APK incluido en `artifacts/` se compiló con `assembleDebug` (clave debug). Para distribuirlo con clave propia: crea un keystore, añade `signingConfigs` en `app/build.gradle.kts` y ejecuta `assembleRelease`.

## Arquitectura

```
app/src/main/java/com/lumi/music/
├── MainActivity.kt · LumiApplication.kt        # entrada + contenedor de dependencias
├── domain/Models.kt                           # Track, Playlist, Artist, Lyrics
├── data/
│   ├── db/                                    # Room: tracks, playlists, historial, descargas…
│   ├── CatalogRepository.kt                   # Retrofit/OkHttp: Audius, Jamendo, LRCLIB
│   ├── MusicRepository.kt                     # fachada de biblioteca + catálogo
│   ├── LocalMusicScanner.kt                   # MediaStore + importación SAF
│   ├── BackupManager.kt                       # export/import JSON
│   └── SettingsStore.kt                       # DataStore
├── playback/
│   ├── LumiPlaybackService.kt                 # MediaLibrarySessionService + notificación + Auto
│   ├── PlayerConnection.kt                    # MediaController y estado para Compose
│   ├── AudioEffects.kt                        # ecualizador/efectos reales
│   ├── MediaItemMapping.kt · SleepTimer.kt
│   └── LumiWidget.kt                          # widget
├── downloads/                                 # WorkManager + descarga reanudable
└── ui/                                        # tema glass, componentes y pantallas
```

Capas separadas por paquetes (interfaz, reproducción, catálogo, biblioteca, descargas, ajustes, base de datos, red). El proyecto es un único módulo Gradle `:app` para mantener el build reproducible en este entorno; las fronteras están en los paquetes y en `AppContainer`.

## Limitaciones honestas

- **No se extrae audio de YouTube ni de Spotify.** Solo se reproducen URLs que el catálogo publica para streaming (Audius, Jamendo). No hay vídeo porque ninguna de las fuentes integradas ofrece vídeo autorizado.
- **Crossfade**: fundido de salida/entrada entre pistas, no mezcla simultánea de dos pistas (ExoPlayer no ofrece mezclador nativo).
- **Balance estéreo L/R**: el framework `audiofx` de Android no expone panorámica; no se muestra un control que no haría nada.
- **Calidad de audio**: Audius entrega un único transcode; la selección solo cambia el formato en Jamendo.
- **Letras**: dependen de LRCLIB; si no hay coincidencia se indica en pantalla (no se inventan letras).
- **Recomendaciones**: se basan en tendencias del catálogo + tu historial local; no hay un backend propio de recomendaciones.
- **Notificaciones**: la visibilidad en pantalla de bloqueo la controla el sistema; el interruptor de controles multimedia documenta el comportamiento pero no puede ocultarlos sin romper la sesión.
- **Pruebas en dispositivo**: el proyecto compila y genera APK en este entorno, pero aquí no hay emulador ni dispositivo Android; no se ha podido ejecutar la app ni escuchar audio desde ella. La API de Audius, las URLs de streaming, las portadas y LRCLIB se verificaron por separado con peticiones reales.
- La reproducción tras reiniciar el teléfono no se reanuda automáticamente; sí sobrevive a cerrar la app mientras el servicio está activo.

## Permisos

- `INTERNET`, `ACCESS_NETWORK_STATE`: catálogo y streaming.
- `READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE` (≤ Android 12): escaneo local.
- `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `WAKE_LOCK`, `POST_NOTIFICATIONS`: reproducción en segundo plano y notificación.
- `MODIFY_AUDIO_SETTINGS`: efectos de audio.

## Claves y configuración

| Proveedor | Clave | Dónde |
|---|---|---|
| Audius | no requiere | activo por defecto |
| Jamendo | `client_id` gratuito | Ajustes → Proveedores de música |
| LRCLIB | no requiere | automático |

Las preferencias y la biblioteca se guardan localmente (Room + DataStore); no hay cuentas ni servidores propios.
