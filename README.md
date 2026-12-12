# Mi Barrio

App Android para reportar problemas del barrio (huecos, luminarias dañadas, basuras, fugas de agua) con foto y ubicación, y seguir cada reporte hasta que se resuelva. El repositorio tiene la app y su API.

```
android/   App en Kotlin con Jetpack Compose
backend/   API en Spring Boot
```

## Qué hace

- Crear un reporte con categoría, descripción, foto (cámara o galería) y ubicación GPS, o marcando el punto en el mapa.
- Antes de enviar, muestra reportes parecidos a menos de 150 m para votarlos en vez de duplicarlos.
- Mapa con los reportes cercanos, filtros por categoría y estado y un color por estado.
- Votar un reporte ("a mí también me afecta").
- Historial de estados con el comentario de cada cambio.
- Notificación cuando cambia el estado de un reporte propio.
- El moderador cambia estados y marca duplicados.

## Reglas

- Un usuario vota una sola vez por reporte y no puede votar el suyo.
- Solo el moderador cambia estados, y siempre con un comentario.
- No se envía un reporte sin foto o sin ubicación.
- Un reporte resuelto no se edita. Solo se puede reabrir con un comentario nuevo.
- La API valida que la foto sea una imagen real (JPEG, PNG o WebP) leyendo sus primeros bytes.

```mermaid
flowchart LR
    App[App Android<br/>Compose + MVVM] -->|Retrofit + JWT| API[Spring Boot]
    API --> DB[(MySQL)]
    API --> F[(Fotos)]
    W[WorkManager] -->|cada 15 min| API
```

## Stack

**App:** Kotlin, Jetpack Compose, MVVM con StateFlow, Navigation, CameraX, Google Maps (Maps Compose), Fused Location, Retrofit, kotlinx.serialization, DataStore, Coil y WorkManager.

**API:** Java 21, Spring Boot 3.5, MySQL con Flyway y JWT.

Para las notificaciones, la app consulta la API cada 15 minutos con WorkManager en lugar de usar Firebase.

## Cómo correrlo

### API

```bash
cp .env.example .env
docker compose up --build
```

Queda en http://localhost:8080. El moderador se crea con `MODERADOR_EMAIL` y `MODERADOR_PASSWORD`.

### App

1. Abre la carpeta `android/` en Android Studio.
2. Copia `local.properties.example` como `local.properties` y completa:
   - `MAPS_API_KEY`: clave de Google Cloud con Maps SDK for Android habilitado. Sin ella, el mapa sale en blanco.
   - `API_URL`: `http://10.0.2.2:8080/` en el emulador, o la IP de tu computador si pruebas en un teléfono.
3. Ejecuta la app.

Desde la terminal:

```bash
cd android
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Pruebas

**App**
- ViewModels con kotlinx-coroutines-test: creación de reportes, mapa, detalle, acceso y mis reportes.
- Repositorio contra MockWebServer: envío multipart, filtros, errores y falta de conexión.
- Pantalla de crear reporte con Compose UI Testing.

**API**
- Reglas de estados, votos, distancia y validación de fotos.
- Servicio con Mockito.
- Flujo completo con MockMvc y H2.

## Publicar el APK

Al crear un tag (por ejemplo `v1.0.0`), el workflow `release.yml` compila el APK y lo sube a Releases. Antes hay que configurar en el repositorio la variable `API_URL` y el secreto `MAPS_API_KEY`. El APK se firma con la clave de depuración, que sirve para una demo pero no para publicarlo en Play Store.

## Pendiente

- Panel web para el moderador.
- Detección automática de duplicados.
- Guardar reportes sin conexión y enviarlos después.
- Notificaciones instantáneas con Firebase.
