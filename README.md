# MICROVERSE

**Un planeta. Infinitas posibilidades.**

Juego casual de exploracion, crecimiento y supervivencia para Android. Controlas
un planeta pequeno perdido en el universo: absorbes lo que es mas pequeno que tu,
esquivas lo que es mas grande y evolucionas hasta convertirte en un mundo cosmico.

## Como se juega

- **Arrastra el dedo** en cualquier parte de la pantalla para mover el planeta. Al
  soltar sigue avanzando por inercia.
- **Absorbe** objetos menores que tu planeta. Tu campo gravitacional crece con la
  masa: al principio persigues los recursos, despues ellos vienen hacia ti.
- **Esquiva** meteoritos, agujeros negros y cuerpos mas grandes. Cada impacto te
  reduce; si encoges demasiado, la partida termina.
- **IMPULSO** gasta energia por una aceleracion breve. **ESCUDO** gasta energia y
  absorbe un impacto.

## Recursos

| Recurso | Color | Para que sirve |
| --- | --- | --- |
| Agua | Azul | Oceanos y ecosistemas acuaticos |
| Energia | Amarillo | Impulso, escudo y tecnologia |
| Vida | Verde | Vegetacion, fauna y ecosistemas |
| Cristal cosmico | Violeta | Desbloqueos especiales |

## Etapas de evolucion

1. **Asteroide** (Nv 1–5) — cuerpo rocoso con crateres.
2. **Protoplaneta** (Nv 6–15) — aparecen oceanos y atmosfera.
3. **Planeta vivo** (Nv 16–30) — vegetacion y nubes.
4. **Planeta evolucionado** (Nv 31–50) — ciudades iluminadas y lunas.
5. **Mundo cosmico** (Nv 51+) — anillos y satelites.

## Regiones

Cinturon de asteroides, Nebulosa azul, Zona volcanica, Jardin cosmico y Vacio
infinito. Cada una cambia el fondo, los objetos que aparecen, las amenazas y las
corrientes espaciales que empujan al planeta.

## Tripulacion y musica

- **LIRA**, la oficial de navegacion, te llama *capitan*, avisa de turbulencias,
  lluvias de meteoritos, supernovas y orbitas, y explica con datos reales de
  astronomia la parte del universo en la que estas. Toca su retrato (abajo a la
  izquierda) para hablarle. Todo lo que dice aparece tambien como subtitulo.
- La voz usa el motor de voz del telefono y elige la voz en espanol de mas
  calidad instalada. Con "Servicios de voz de Google" y la voz de alta calidad
  descargada suena mucho mas natural.
- **Musica**: jazz espacial tranquilo (piano electrico, contrabajo, escobillas,
  vibrafono y sintetizador) que el juego compone en tiempo real en
  `SpaceJazz.kt`. Cada region tiene su propio tema. Al ser generada por el
  propio codigo no hay grabaciones de terceros ni derechos de autor ajenos.

## Compilar

El proyecto se compila solo en GitHub Actions: cada push a `main` genera un APK
de prueba y un AAB para Google Play, disponibles como artefactos del workflow
**Compilar MICROVERSE**.

Para compilar en local hace falta Android Studio o el SDK de Android:

```
./gradlew assembleDebug     # APK instalable
./gradlew bundleRelease     # AAB para Play Store
```

### Firma para Play Store

El AAB se firma solo si existen estos secretos en el repositorio
(Settings → Secrets and variables → Actions):

- `KEYSTORE_B64` — el keystore en base64
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`

Sin ellos el AAB se genera sin firmar, util para revisar el build.

### Capturas automaticas

`./gradlew testDebugUnitTest --tests '*ScreenshotTest*'` dibuja cada pantalla en
horizontal y deja las imagenes en `app/build/screenshots`. El workflow
**Capturas de pantalla** hace lo mismo en cada pull request.

## Ficha tecnica

- Lenguaje: Kotlin, renderizado con Canvas sobre `SurfaceView`
- `minSdk` 24 · `targetSdk` 36 (Android 16, requisito vigente de Google Play)
- Sin dependencias de motor: el audio se sintetiza en tiempo de ejecucion
- Orientacion horizontal (gira con el sensor) · funciona sin conexion
