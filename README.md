# MisFinanzas

Aplicación Android de finanzas personales. Funciona sin conexión y sin cuentas:
los datos se guardan solo en el teléfono.

## Qué hace

- **Cuentas**: crear y editar cuentas, cambiar su saldo, archivar y restaurar,
  y agruparlas en Efectivo, Bancos e Inversiones.
- **Movimientos**: gastos, ingresos y transferencias, con filtros por periodo,
  tipo y cuenta, y búsqueda.
- **Categorías** y **estadísticas** por categoría y evolución.
- **Selector de periodo**: Semana, Mes, Año y Todo.
- **Cartera de inversiones**: compras, ventas, dividendos e intereses (FIFO) y
  resumen total con impuestos y comisiones informativos.
- **Bloqueo con PIN y huella**, tema claro/oscuro/sistema.
- **Exportación e importación** de datos.
- **Actualizaciones integradas**: la app consulta las releases de GitHub,
  muestra la versión nueva y sus cambios y descarga e instala el APK.

## Versión actual

- **1.4.2** (versionCode 8).

## Tecnologías

Kotlin, Jetpack Compose (Material 3), Android SDK 36 (minSdk 26), Gradle 9.4.1,
JDK 21. El actualizador usa `HttpURLConnection` y `org.json`.

## Compilar

```
export JAVA_HOME="C:/Users/Mario/tools/jdk-21.0.13.1+2"
GRADLE="C:/Users/Mario/.gradle/wrapper/dists/gradle-9.4.1-bin/arn2x92ynaizyzdaamcbpbhtj/gradle-9.4.1/bin/gradle.bat"
cd "D:\Documentos\Proyectos\Programas\MisFinanzas - Actualizandose\Codigo"
"$GRADLE" assembleRelease --console=plain
```

El APK queda en `app/build/outputs/apk/release/app-release.apk`.

## Repositorio y versiones

Repositorio público: https://github.com/Mayonesa27/MisFinanzas

Cada versión se publica como GitHub Release con su APK y sus notas. El
actualizador de la app consulta `releases/latest`. En el proyecto, cada versión
también está en `Versiones/vX.Y.Z/` con el APK, el código y el README.

- v1.0.0 — primera versión.
- v1.1.0 — modo oscuro y bloqueo con PIN y huella.
- v1.2.0 — selector de periodo (semana, mes, año y todo).
- v1.3.0 — sistema de actualizaciones integrado.
- v1.3.1 — descarga de la actualización en repos privados por la API.
- v1.3.2 — actualizador corregido (cierre al descargar e instalación).
- v1.4.2 — edición de saldo, archivar cuentas, secciones, filtros de
  Movimientos y nuevo Resumen total de Cartera.
