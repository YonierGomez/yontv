# YonTV

![GitHub stars](https://img.shields.io/github/stars/YonierGomez/yontv?style=flat-square)
![GitHub forks](https://img.shields.io/github/forks/YonierGomez/yontv?style=flat-square)
![GitHub issues](https://img.shields.io/github/issues/YonierGomez/yontv?style=flat-square)
![License](https://img.shields.io/github/license/YonierGomez/yontv?style=flat-square)
![Last commit](https://img.shields.io/github/last-commit/YonierGomez/yontv?style=flat-square)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![React](https://img.shields.io/badge/PWA-React%20%2B%20Vite-61DAFB?style=flat-square&logo=react&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-nginx-2496ED?style=flat-square&logo=docker&logoColor=white)

Reproductor de TV en vivo, películas y series con una interfaz inspirada en Apple TV. Reproduce listas M3U y servidores Xtream Codes que el usuario configura. Existe en dos versiones que comparten diseño y funciones:

- **App Android** (`app/`): teléfono Android y dispositivos con Google TV / Android TV (Kotlin, Jetpack Compose, Media3).
- **PWA** (`web/`): se instala desde Safari o Chrome en iPhone, Android y escritorio (React, Vite, hls.js).

YonTV **no incluye contenido propio ni listas de canales**. Trae solo un catálogo de demostración con streams públicos y legales (DW, NHK World, RTVE, películas abiertas de Blender). El usuario es responsable de que las listas que agregue sean legales en su país.

## Funciones

- Inicio con bloque destacado, "Continuar viendo" y filas por categoría.
- TV en vivo, películas y series con detalle, temporadas y episodios.
- Búsqueda, favoritos y progreso de reproducción guardado.
- Fuentes M3U (URL) y Xtream Codes (servidor, usuario y contraseña).
- Android: navegación con control remoto en Google TV y banner de TV.
- PWA: reproductor con controles nativos del sistema y barra superior fuera del video, para no tapar los botones de iOS.

## Requisitos

**App Android**

- JDK 21
- Android SDK (compileSdk 37, minSdk 26)
- Un dispositivo o emulador Android (teléfono o Android TV)

**PWA**

- Node.js 24 y npm, o Docker
- `rsvg-convert` solo si regeneras los iconos (`brew install librsvg`)

## Instalación y uso

### App Android

```bash
git clone https://github.com/YonierGomez/yontv.git
cd yontv

# Indica dónde está tu Android SDK (este archivo no se sube al repo)
echo "sdk.dir=$HOME/Library/Android/sdk" > local.properties
```

`gradle.properties` fija `org.gradle.java.home` a una ruta de Homebrew en macOS. Si tu JDK 21 está en otra ruta, cambia esa línea o bórrala y usa `JAVA_HOME`.

```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

El build `release` está firmado con la clave de debug, solo para pruebas. Para publicarlo en una tienda debes configurar tu propia firma.

### PWA

Desarrollo:

```bash
cd web
npm ci
npm run dev
```

Con Docker (nginx en el puerto 8080, ruta `/yontv/`):

```bash
cd web
docker build -t yontv .
docker run -d --name yontv -p 8080:80 yontv
# Abrir http://localhost:8080/yontv/
```

La PWA se compila con `base: "/yontv/"` (ver `web/vite.config.ts`). Si la sirves en otra ruta, cambia ese valor. Para instalarla en iPhone usa Safari: Compartir → Añadir a pantalla de inicio. Safari exige HTTPS para el service worker, salvo en `localhost`.

### Servidor Xtream de prueba

`tools/xtream-mock.py` implementa lo mínimo de `player_api.php` para probar sin un proveedor real:

```bash
python3 tools/xtream-mock.py 8081
```

Después, en Ajustes de la app, agrega una fuente Xtream con servidor `localhost:8081`, usuario `demo` y contraseña `yontv2026`. En el emulador de Android usa `10.0.2.2:8081` como servidor.

## Logo

El logo es una pantalla de TV con una "Y" en degradado azul, con los colores del sistema de Apple. Se dibuja con trazos propios en `tools/gen_logo.py`, sin depender de ninguna fuente. Ese script genera el ícono adaptativo de Android (con su capa para íconos con tema), el banner de Google TV con el nombre y los SVG de la PWA. Si cambias el diseño, regenera todo desde la raíz del repo:

```bash
python3 tools/gen_logo.py       # Android + SVG de la PWA
sh web/scripts/icons.sh         # PNG de la PWA (requiere rsvg-convert)
```

Con `YONTV_MARK=y python3 tools/gen_logo.py` se genera la variante con solo la "Y", sin la pantalla.

## Configuración

No hay variables de entorno. Las fuentes se agregan desde Ajustes dentro de la app.

| Dato | Dónde se guarda |
|---|---|
| Android: listas, favoritos y progreso | `SharedPreferences` de la app, **cifrado** con AES-256-GCM. La clave está en el Android Keystore |
| PWA: listas, favoritos y progreso | `localStorage` del navegador, **cifrado** con AES-256-GCM (WebCrypto). La clave no extraíble está en IndexedDB |

En disco no queda ninguna URL, usuario ni contraseña legible. Si tenías datos de una versión anterior, se migran cifrados la primera vez que abres la app.

Límites del cifrado:

- **PWA y HTTPS:** WebCrypto solo existe en `https://` o `localhost`. Si abres la PWA por `http://` en otro host, el navegador no puede cifrar y YonTV no guarda nada: tus listas viven en memoria y se pierden al cerrar. Ajustes muestra un aviso en ese caso. Sirve la PWA por HTTPS para conservarlas.
- **Datos viejos en `http://`:** si ya tenías datos sin cifrar de una versión anterior y abres la PWA por `http://`, esos datos siguen sin cifrar en el navegador hasta que la abras una vez por HTTPS.
- **Script malicioso:** el cifrado protege los datos en disco, no frente a código que corra dentro de la misma página. Por eso la app no carga scripts de terceros.
- **Android:** al cifrar con una clave del dispositivo, los datos no se pueden restaurar en otro equipo. Por eso se desactivó la copia de seguridad automática (`allowBackup="false"`).
- **HTTP hacia el proveedor:** la app Android permite tráfico HTTP sin cifrar (`usesCleartextTraffic`) porque muchos servidores IPTV no usan HTTPS. Las peticiones Xtream llevan usuario y contraseña en la URL, como exige ese protocolo, así que viajan en claro si el servidor es `http://`. Úsala con credenciales que puedas revocar.

## Estructura

```
app/      App Android (Kotlin + Jetpack Compose + Media3)
web/      PWA (React + Vite + hls.js), Dockerfile y nginx.conf
tools/    Servidor Xtream de prueba y generador del logo (gen_logo.py)
```

## Licencia

[MIT](LICENSE)
