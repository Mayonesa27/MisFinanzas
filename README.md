# MisFinanzas

Aplicación Android de finanzas personales.

## Qué hace

- Gestión de cuentas, movimientos, categorías y estadísticas.
- Selector de periodo: Semana, Mes, Año y Todo.
- Cartera de inversiones.
- Bloqueo con PIN y huella, tema claro/oscuro/sistema.
- Exportación e importación de datos.
- Sistema de actualizaciones integrado: la app consulta las releases del
  repositorio privado de GitHub, muestra la nueva versión y sus cambios y permite
  descargar e instalar el APK.

## Tecnologías

Kotlin, Jetpack Compose (Material 3), Android SDK 36 (minSdk 26), Gradle 9.4.1,
JDK 21.

## Compilar

```
export JAVA_HOME="C:/Users/Mario/tools/jdk-21.0.13.1+2"
GRADLE="C:/Users/Mario/.gradle/wrapper/dists/gradle-9.4.1-bin/arn2x92ynaizyzdaamcbpbhtj/gradle-9.4.1/bin/gradle.bat"
cd "D:\Documentos\Proyectos\Programas\MisFinanzas - Actualizandose\Codigo"
"$GRADLE" assembleRelease --console=plain
```

El APK queda en `app/build/outputs/apk/release/app-release.apk`.

## Repositorio

Privado: https://github.com/Mayonesa27/MisFinanzas

Las versiones se publican como GitHub Releases con el APK adjunto. El
actualizador de la app consulta `releases/latest`.

## Versiones

- v1.0.0 — primera versión.
- v1.1.0 — modo oscuro, bloqueo con PIN y huella.
- v1.2.0 — selector de periodo (semana, mes, año y todo).
- v1.3.0 — sistema de actualizaciones integrado.