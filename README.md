# Mis Finanzas

Aplicación Android de gestión financiera personal para administrar cuentas, movimientos, presupuestos, estadísticas e inversiones desde un único lugar.

Diseñada para funcionar sin conexión y sin necesidad de crear una cuenta. Los datos se almacenan localmente en el dispositivo y el usuario mantiene el control sobre su información.

## Características

### Gestión financiera

- **Cuentas:** creación, edición, modificación de saldo, archivado y restauración. Organización en las secciones Efectivo, Bancos e Inversiones.
- **Movimientos:** registro de gastos, ingresos y transferencias entre cuentas. Búsqueda, filtros por periodo, tipo y cuenta, y posibilidad de ocultar movimientos.
- **Categorías:** creación y personalización mediante colores e iconos. Catálogo de 212 iconos planos.
- **Estadísticas:** análisis por categoría y evolución temporal, con gráficos diferenciados para ingresos y gastos.
- **Periodos:** consulta por semana, mes, año o histórico completo, con navegación entre periodos.

### Automatización y presupuestos

- **Operaciones recurrentes:** programación de gastos e ingresos diarios, semanales, mensuales o anuales. Generación automática de movimientos y gestión de operaciones activas o pausadas.
- **Presupuestos:** establecimiento de límites mensuales generales y específicos por categoría.
- **Autocompletado de notas:** sugerencias basadas en notas utilizadas anteriormente, con acceso rápido a las cinco últimas cuando el campo está vacío.

### Inversiones

- Registro de compras, ventas, dividendos e intereses.
- Cálculo de operaciones mediante el método FIFO.
- Resumen global de cartera con selección de año o histórico completo.
- Consulta de intereses agrupados por año.

### Seguridad y personalización

- Bloqueo mediante PIN y autenticación biométrica.
- Temas claro, oscuro y automático según el sistema.
- Cuatro colores de la aplicación: Verde, Azul, Violeta y Naranja.
- Ajustes organizados en secciones plegables.
- Almacenamiento local, sin necesidad de servicios externos para gestionar las finanzas.

### Copias de seguridad y datos

- Exportación e importación de datos en formato JSON.
- Exportación de movimientos en formato CSV.
- Copias de seguridad automáticas cada siete días.
- Conservación de las ocho copias más recientes.
- Almacenamiento de copias en el directorio interno `copias` de la aplicación.
- Sincronización de datos con una carpeta externa seleccionada por el usuario.

El almacenamiento externo permite conservar los datos fuera del directorio privado de la aplicación. También guarda los ajustes (PIN, huella, tema, color y ajustes de copia) y los restaura al recuperar la carpeta. Tras una reinstalación, basta con seleccionar nuevamente la carpeta utilizada para recuperar la información.

### Sistema de actualizaciones

- Consulta de nuevas versiones mediante GitHub Releases.
- Detección de actualizaciones disponibles.
- Visualización de las novedades de cada versión.
- Descarga e instalación del APK desde la aplicación.

## Información técnica

| Propiedad | Valor |
|---|---|
| Aplicación | Mis Finanzas |
| Versión | 1.8.8 |
| Version Code | 32 |
| Plataforma | Android |
| Min SDK | 26 (Android 8.0) |
| Compile SDK | 36 |
| Lenguaje | Kotlin |
| Interfaz | Jetpack Compose |
| Diseño | Material 3 |
| Gradle | 9.4.1 |
| JDK | 21 |

## Compilación

### Requisitos

- JDK 21.
- Android SDK 36.
- Gradle 9.4.1.

### Generar APK

Desde el entorno de desarrollo, ejecutar:

```bash
export JAVA_HOME="C:/Users/Mario/tools/jdk-21.0.13.1+2"

GRADLE="C:/Users/Mario/.gradle/wrapper/dists/gradle-9.4.1-bin/arn2x92ynaizyzdaamcbpbhtj/gradle-9.4.1/bin/gradle.bat"

cd "D:\Documentos\Proyectos\Programas\Mis Finanzas - Actualizandose\Codigo"

"$GRADLE" assembleRelease --console=plain
```

El APK se genera en:

```text
app/build/outputs/apk/release/app-release.apk
```

## Firma

Las compilaciones de producción utilizan una clave de firma propia, almacenada fuera del repositorio:

```text
keystore/
├── misfinanzas-release.jks
└── keystore.properties
```

La configuración se encuentra en la carpeta superior a `Codigo` y es leída por `app/build.gradle.kts`.

Si los archivos de firma no están disponibles, el proceso de compilación utiliza la clave de depuración.

**Importante:** el keystore y sus contraseñas no deben publicarse en el repositorio. Es imprescindible conservar una copia de seguridad, ya que la clave original es necesaria para firmar actualizaciones compatibles con las instalaciones existentes.

## Repositorio y distribución

**Repositorio:** https://github.com/Mayonesa27/MisFinanzas

Las versiones se distribuyen mediante GitHub Releases. Cada publicación incluye el APK y sus correspondientes notas de versión.

La aplicación consulta el endpoint `releases/latest` para comprobar si existe una actualización disponible.

El proyecto conserva también una copia de cada versión en el directorio `Versiones/`, incluyendo el APK, el código fuente y el README correspondiente.

```text
Versiones/
├── v1.0.0/
├── v1.1.0/
├── v1.2.0/
├── ...
└── v1.8.8/
```

## Historial de versiones

### v1.8.x

| Versión | Cambios |
|---|---|
| **1.8.8** | La copia externa guarda y restaura también los ajustes (PIN, huella, tema, color y ajustes de copia). Ajustes en secciones plegables, con tema y cuatro colores de aplicación. |
| **1.8.7** | Almacenamiento externo de datos para recuperarlos tras reinstalar la aplicación. Correcciones internas y mejoras de rendimiento. |
| **1.8.6** | Detalle de cuenta con selector de periodo y resumen de ingresos, gastos y balance. Modificar Saldo pasa a contabilizarse en los totales de las cuentas de Inversiones. |
| **1.8.5** | Mejoras de desplazamiento al abrir el teclado en Nuevo movimiento y corrección del autocompletado de notas. |
| **1.8.4** | Configuración de copias de seguridad, clave de firma propia y SHA-256 en las publicaciones. |
| **1.8.3.1** | Ajustes de márgenes y centrado del resumen de Movimientos. |
| **1.8.3** | Resumen de Movimientos en tres columnas: Ingresos, Gastos y Balance. Botón Hoy para volver al periodo actual. |
| **1.8.2** | Filas compactas para ingresos y gastos, importes alineados a la derecha y optimizaciones de rendimiento. |
| **1.8.1** | Nuevo diseño de la tarjeta de Movimientos, con navegador de periodo y totales distribuidos en dos cajas. |
| **1.8.0** | Operaciones recurrentes, filtros desplegables, autocompletado de notas, gráficos diferenciados, intereses agrupados por año y copias de seguridad automáticas. |

### v1.7.x

| Versión | Cambios |
|---|---|
| **1.7.6** | Resumen total de Cartera filtrable por año y eliminación del buscador en Estadísticas. |
| **1.7.5** | Buscador plegable, filtros más compactos y optimización de la pantalla de intereses. |
| **1.7.4** | Ampliación del catálogo de iconos de 34 a 212. |
| **1.7.3** | Incorporación de iconos planos Material para categorías y cuentas. |
| **1.7.2** | Sustitución de emojis por símbolos propios. |
| **1.7.1** | Unificación de desplegables y colores diferenciados por sección de cuenta. |
| **1.7.0** | Editores a pantalla completa y nueva pantalla para cuentas archivadas. |

### v1.6.x

| Versión | Cambios |
|---|---|
| **1.6.1** | Botones de cuenta centrados y listas más compactas. |
| **1.6.0** | Nueva pantalla de detalle de cuenta y reorganización de los ajustes fuera de Movimientos. |

### v1.5.x

| Versión | Cambios |
|---|---|
| **1.5.4** | Los ajustes de saldo dejan de contabilizarse en los totales. |
| **1.5.3** | Posibilidad de ocultar movimientos mediante pulsación larga y botón de ojo. |
| **1.5.2** | Separación de los gráficos de gastos e ingresos en Estadísticas. |
| **1.5.1** | Incorporación del interruptor Buscar al abrir la app y eliminación del campo de token. |
| **1.5.0** | Categoría Modificar Saldo, filtros en Estadísticas, navegación entre periodos y edición de secciones de cuentas. |

### v1.4.x

| Versión | Cambios |
|---|---|
| **1.4.2** | Edición de saldos, archivado de cuentas, organización por secciones, filtros en Movimientos y nuevo resumen total de Cartera. |

### v1.3.x

| Versión | Cambios |
|---|---|
| **1.3.2** | Correcciones del actualizador durante la descarga y la instalación. |
| **1.3.1** | Compatibilidad con la descarga de actualizaciones desde repositorios privados mediante API. |
| **1.3.0** | Incorporación del sistema de actualizaciones integrado con GitHub. |

### v1.2.x

| Versión | Cambios |
|---|---|
| **1.2.0** | Incorporación del selector de periodo: semana, mes, año e histórico completo. |

### v1.1.x

| Versión | Cambios |
|---|---|
| **1.1.0** | Incorporación del tema oscuro y bloqueo mediante PIN y huella. |

### v1.0.x

| Versión | Cambios |
|---|---|
| **1.0.0** | Primera versión de Mis Finanzas. |
