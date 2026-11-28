# Launcher iOS — Capa 2 del proyecto "iPhone 15 Pro Max en POCO X6 Pro"

Launcher Android estilo iOS en Kotlin + Jetpack Compose. Sala limpia:
solo se imita la forma visible; los iconos son REDIBUJADOS (squircle +
degradado propio + icono original de cada app dentro). Nada de recursos
de Apple, nada de código de Apple. Sin servidor, gratis, sin root.

## Qué hace

- Pantalla de inicio con cuadrícula iOS (4 columnas), fondo degradado propio.
- Dock estilo iOS (máx. 4 apps; mantener pulsada una app para añadirla).
- Biblioteca de apps agrupada por categoría del sistema.
- Búsqueda estilo Spotlight (deslizar abajo en el inicio, o píldora Buscar).
- Carpetas: mantener pulsada una app → "Crear carpeta con esta app".
- Gestos: deslizar abajo abre la búsqueda; el botón de inicio vuelve aquí.
- Se instala como launcher por defecto (categoría HOME en el manifiesto).

## Uso

1. Instala el APK release.
2. Al pulsar Inicio, Android pregunta qué launcher usar: elige
   "Launcher iOS" y "Siempre".
3. Mantén pulsada una app para añadirla al Dock, crear carpetas,
   ver su información o desinstalarla.

## Build

CI (GitHub Actions): `./gradlew testDebugUnitTest assembleDebug assembleRelease`.
Firma release con keystore fijo en GitHub Secrets (`IOS_KEYSTORE_B64`,
`IOS_KEYSTORE_PASSWORD`, `IOS_KEY_ALIAS`, `IOS_KEY_PASSWORD`): las
actualizaciones instalan encima. Sin secretos, el release usa la firma
debug de Gradle.

## Verificación

- Pruebas unitarias puras del modelo (búsqueda, biblioteca, dock,
  carpetas, iconos) en `app/src/test`.
- CI verifica el APK release: `apksigner verify`, `aapt2 dump badging`
  (paquete + MainActivity lanzable) y 0 fuentes empaquetadas.

## No verificado en este entorno

El comportamiento real en el teléfono (elegirlo como launcher por
defecto, gestos en HyperOS, aspecto real) solo lo puede probar Javier
al instalarlo en su POCO X6 Pro.
