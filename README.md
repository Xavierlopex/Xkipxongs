# Xkipxongs

**Controla tu música sin tocar la pantalla.**

Xkipxongs es una app Android que te permite cambiar de canción, pausar y ajustar el volumen con gestos físicos: el lector de huellas, los botones de volumen, los botones de los auriculares o agitando el móvil. Funciona con cualquier reproductor (Spotify, YouTube Music, etc.) y también con la pantalla apagada.

Es útil para correr, ir en bici, llevar guantes o tener el móvil en el bolsillo.

## Funciones

| Gesto | Acción |
|---|---|
| 👆 Deslizar ↑ / ↓ en el lector de huellas | Siguiente / anterior canción |
| 👆 Deslizar ← / → en el lector de huellas | Subir / bajar volumen |
| 🔊 Doble clic en VOL ▲ | Siguiente canción |
| 🔉 Doble clic en VOL ▼ | Canción anterior |
| 📳 Agitar el móvil | Saltar de canción (con sensibilidad ajustable) |
| 🎧 Botones de los auriculares | Acción configurable por perfil |

Una pulsación simple de los botones de volumen sigue funcionando como siempre.

### Más funciones

- **Perfiles de auriculares**: crea perfiles para cada auricular y asigna qué hace cada botón (central, siguiente y anterior). Incluye un modo de prueba para detectar qué botón pulsas.
- **Ajustes por gesto**: activa solo las funciones que quieras y ajusta la sensibilidad del agitado y del doble clic.
- **Tutorial inicial** que guía paso a paso por los permisos necesarios.
- **Vibración** como confirmación de cada acción.
- **Dos idiomas**: español e inglés, que se pueden cambiar desde la app.

## Cómo funciona

| Componente | Función |
|---|---|
| `XkipxongsAccessibilityService` | Servicio de accesibilidad que lee los gestos del lector de huellas y las teclas físicas (volumen y auriculares). |
| `VolumeService` | Servicio en primer plano que ejecuta las acciones multimedia y mantiene activo el detector de agitado. |
| `ShakeDetector` | Detecta el agitado con el acelerómetro, con tiempos mínimos entre agitados para evitar falsos positivos. |
| `MainActivity` | Pantalla principal para activar o desactivar el servicio. |
| `SettingsActivity` | Configuración de gestos, perfiles de auriculares, sensibilidad e idioma. |
| `OnboardingActivity` | Tutorial de la primera vez (accesibilidad, batería y gestos). |

Las acciones se envían como teclas multimedia del sistema (`MEDIA_NEXT`, `MEDIA_PREVIOUS`, `MEDIA_PLAY_PAUSE`), por lo que funcionan con cualquier reproductor.

## Tecnologías

- **Kotlin**
- Android SDK: mínimo **API 26 (Android 8.0)**, objetivo **API 35**
- AndroidX (AppCompat, ConstraintLayout) y Material Components
- Accessibility Service API (gestos de huella y filtrado de teclas)
- SensorManager (acelerómetro)
- Gradle con Kotlin DSL y catálogo de versiones

## Instalación

### Desde la APK

1. Descarga la APK desde la sección [Releases](../../releases).
2. Abre el archivo en el móvil y permite la instalación de "orígenes desconocidos".

### Compilar desde el código

```bash
git clone https://github.com/Xavierlopex/Xkipxongs.git
cd Xkipxongs
./gradlew assembleDebug
```

La APK se genera en `app/build/outputs/apk/debug/`. También puedes abrir la carpeta con Android Studio y pulsar ▶ Run.

## Primeros pasos en el móvil

1. Abre la app y sigue el tutorial.
2. **Accesibilidad**: en *Ajustes → Accesibilidad*, busca **Xkipxongs** y actívalo. Es necesario para leer la huella y los botones.
3. **Batería**: pon Xkipxongs en *Sin restricciones* para que Android no cierre la app.
4. Pulsa **Activar** en la pantalla principal.

> Los gestos de huella necesitan un móvil con lector de huellas trasero o lateral que admita gestos. Algunos fabricantes no los permiten.

## Permisos

| Permiso | Para qué se usa |
|---|---|
| Servicio de accesibilidad | Detectar gestos de huella y teclas físicas |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Mantener el control activo en segundo plano |
| `USE_BIOMETRIC` / `USE_FINGERPRINT` | Leer gestos del lector de huellas (no guarda ni lee huellas) |
| `VIBRATE` | Confirmar cada acción con una vibración |

La app no se conecta a internet ni recoge datos.

## Estructura del proyecto

```
Xkipxongs/
├── app/
│   └── src/main/
│       ├── java/com/xaxuke/xkipxongs/   # Código Kotlin
│       ├── res/layout/                   # Pantallas (XML)
│       ├── res/values/ y values-en/      # Textos en español e inglés
│       ├── res/xml/accessibility_config.xml
│       └── AndroidManifest.xml
├── gradle/libs.versions.toml
└── build.gradle.kts
```

## Autor

**Xavier López González**: desarrollador web, Android y de IA, en Almería (España).

- GitHub: [@Xavierlopex](https://github.com/Xavierlopex)
- LinkedIn: [xavierlopezgonzalez](https://www.linkedin.com/in/xavierlopezgonzalez)
- Correo: gonzalezlopez.xavi@gmail.com
