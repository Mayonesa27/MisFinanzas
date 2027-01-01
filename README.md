# Mis Finanzas

Aplicación Android de finanzas personales. Funciona sin conexión y sin cuentas:
los datos se guardan solo en el teléfono.

## Qué hace

- **Cuentas**: crear y editar cuentas, cambiar su saldo, archivar y restaurar,
  y agruparlas en Efectivo, Bancos e Inversiones. Cada cuenta tiene su detalle
  con sus movimientos y filtros plegables.
- **Movimientos**: gastos, ingresos y transferencias, con filtros plegables por
  periodo, tipo y cuenta, búsqueda con lupa y posibilidad de ocultar
  movimientos.
- **Categorías** con iconos planos (212 iconos para elegir) y colores propios.
- **Estadísticas**: por categoría y evolución, con filtros plegables y
  gráficos circulares por tonos (cálidos en gastos, fríos en ingresos).
- **Selector de periodo**: Semana, Mes, Año y Todo, con flechas.
- **Gastos e ingresos fijos**: se repiten cada día, semana, mes o año y crean
  sus movimientos solos. Se pueden editar, pausar, reanudar y eliminar.
- **Presupuestos mensuales** totales y por categoría.
- **Autocompletado de notas**: al escribir una nota salen debajo del campo
  las notas ya usadas que coinciden, sin cerrar el teclado; al pulsarla vacía
  salen las 5 últimas.
- **Cartera de inversiones**: compras, ventas, dividendos e intereses (FIFO),
  resumen total con filtro por año (Siempre o un año) y pantalla de intereses
  agrupada por año.
- **Bloqueo con PIN y huella**, tema claro/oscuro/sistema.
- **Exportación e importación** de datos en JSON y exportación de movimientos
  en CSV.
- **Copia de seguridad automática semanal**: guarda una copia JSON cada 7 días
  en la carpeta `copias` de la app y conserva las 8 últimas.
- **Guardado fuera de la app**: opción en Ajustes para guardar también los datos
  en una carpeta elegida del teléfono (por ejemplo Documentos). Así siguen ahí
  aunque se borre la app; al reinstalar se elige la misma carpeta y vuelven.
- **Actualizaciones integradas**: la app consulta las releases de GitHub,
  muestra la versión nueva y sus cambios y descarga e instala el APK.

## Versión actual

- **1.8.7** (versionCode 31).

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

## Firma

El APK de release se firma con una clave propia guardada fuera del repositorio:
`keystore/misfinanzas-release.jks` y `keystore/keystore.properties`, en la
carpeta superior a `Codigo`. `app/build.gradle.kts` lee ese archivo. Si no
existe, el build usa la clave de depuración. El keystore y sus contraseñas no
se suben a GitHub. Guarda una copia de ambos archivos: sin ellos no se podrán
firmar actualizaciones que se instalen encima de la app.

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
- v1.5.0 — categoría oculta «Modificar Saldo», filtros en Estadísticas,
  flechas de periodo y edición de sección de cuentas.
- v1.5.1 — interruptor «Buscar al abrir la app» y sin campo de token.
- v1.5.2 — gráficos de gastos e ingresos separados en Estadísticas.
- v1.5.3 — ocultar movimientos con pulsación larga y botón de ojo.
- v1.5.4 — los ajustes de saldo no cuentan en ningún total.
- v1.6.0 — pantalla de detalle de cuenta y ajustes fuera de Movimientos.
- v1.6.1 — botones de cuenta centrados y lista más compacta.
- v1.7.0 — editores a pantalla completa y cuentas archivadas en pantalla nueva.
- v1.7.1 — desplegables iguales y con color por sección de cuenta.
- v1.7.2 — símbolos propios en lugar de emojis.
- v1.7.3 — iconos planos (Material) para categorías y cuentas.
- v1.7.4 — catálogo de iconos ampliado de 34 a 212.
- v1.7.5 — lupa plegable, filtros más compactos e intereses más compactos.
- v1.7.6 — Resumen total de Cartera por año y Estadísticas sin búsqueda.
- v1.8.0 — gastos e ingresos fijos, filtros plegables, autocompletado de
  notas, círculos por tipo en Estadísticas, intereses por año y copia de
  seguridad automática semanal.
- v1.8.1 — en Movimientos, el navegador de periodo y los totales de
  ingresos y gastos van dentro de una tarjeta, en dos cajas.
- v1.8.2 — en Movimientos, Ingresos y Gastos salen en filas compactas con el
  importe a la derecha. Mejoras de rendimiento y optimización.
- v1.8.3 — en Movimientos, resumen en tres columnas (Ingresos, Gastos y
  Balance). Botón «Hoy» en el navegador de periodo para volver al periodo
  actual.
- v1.8.3.1 — más margen a los lados y algo más centrado el resumen en tres
  columnas de Movimientos.
- v1.8.4 — ajustes de copia de seguridad configurables, clave de firma
  propia y SHA-256 en cada release.
- v1.8.5 — al escribir la nota en Nuevo movimiento la pantalla se sube con
  el teclado, y el autocompletado ya no cierra el teclado.
- v1.8.6 — detalle de cuenta con tarjeta de periodo y resumen Ingresos,
  Gastos y Balance, y «Modificar Saldo» cuenta en los totales de las cuentas
  de Inversiones.
- v1.8.7 — guardar los datos en una carpeta elegida fuera de la app para
  recuperarlos al reinstalar, y arreglos internos y mejoras de rendimiento.
