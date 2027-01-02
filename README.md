<div align="center">

# Fast Trade

**Calculadora de riesgo y terminal móvil para operar futuros de Bitget y Bitunix desde Android.**

Dimensiona posiciones a partir del riesgo y el Stop Loss, consulta el mercado y administra órdenes y posiciones conectando tus propias credenciales de exchange.

[![Android](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-Android-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)

</div>

---

## Acerca del proyecto

Fast Trade es una aplicación Android nativa orientada a la preparación y gestión de operaciones de futuros. Actualmente integra **Bitget** y **Bitunix** mediante sus API. La app permite revisar contratos y cotizaciones, calcular tamaño y apalancamiento a partir de un presupuesto de riesgo, preparar órdenes y consultar operaciones abiertas y pendientes.

La aplicación puede enviar órdenes reales a las cuentas que el usuario conecte. No es una cuenta demo por sí misma ni una recomendación de inversión: verifica cada operación y la configuración de tu cuenta antes de confirmar.

## Funcionalidades

### Cálculo de operaciones y riesgo

- Cálculo de tamaño de posición a partir del balance disponible, porcentaje de riesgo, precio de entrada y Stop Loss.
- Estimación de apalancamiento, margen requerido, valor nocional, pérdida estimada al Stop Loss y precio de liquidación.
- Validaciones estrictas contra límites del contrato, tamaño mínimo, nocional mínimo, riesgo máximo, margen disponible y relación del Stop Loss con la liquidación.
- Redondeo de precio y tamaño según las reglas del contrato y su precisión.
- Aviso cuando el precio límite propuesto cruzaría el libro y podría ejecutarse como una orden a mercado.
- Opciones rápidas de porcentaje de riesgo configurables.

> Los resultados son estimaciones derivadas de la información disponible de los exchanges. Comisiones, financiación, deslizamiento, latencia, cambios en el margen y reglas del exchange pueden modificar los resultados reales.

### Datos de mercado y exchanges

- Conectores para **Bitget USDT Futures** y **Bitunix**.
- Consulta de contratos, ticker, balance disponible y configuración relevante de la cuenta.
- Muestra de precio y mejores bid/ask cuando la API los proporciona.
- Selector de exchange y pares favoritos.

### Órdenes y posiciones

- Preparación de órdenes limit y de mercado, con Stop Loss cuando el exchange y el tipo de orden lo admiten.
- Confirmación explícita de los detalles calculados antes de enviar una orden.
- Configuración y comprobación del modo de margen y apalancamiento antes de operar, con validaciones específicas para cada exchange.
- Seguimiento de órdenes pendientes y posiciones abiertas, con datos de PnL, margen, apalancamiento y liquidación cuando están disponibles.
- Cancelación de órdenes pendientes y cierre de posiciones.
- Resumen de operaciones cerradas para el historial de capital y la curva de equity.

Las operaciones disponibles y los campos mostrados dependen de la API, los permisos de las claves y las capacidades del exchange seleccionado.

### Alertas y seguimiento

- Notificaciones locales de eventos de operación y Stop Loss.
- Sincronización de snapshots de balance en segundo plano, configurable desde ajustes, para mantener el historial de equity.
- Curva de equity con rangos de sesión, 24 horas y 7 días.

Las tareas en segundo plano están sujetas a las políticas de ahorro de batería y ejecución de Android.

### Personalización

- Temas de terminal y estilos de icono de aplicación seleccionables.
- Ajustes y preferencias persistidos localmente.
- Interfaz diseñada con Jetpack Compose y Material 3, con controles y estados de confirmación para las acciones de trading.

## Seguridad de credenciales

La aplicación usa credenciales API introducidas por el usuario para consultar la cuenta y, si se confirma, enviar acciones de trading. Usa claves con **permisos mínimos** y desactiva permisos de retiro. Si solo necesitas consultar datos, prefiere credenciales de solo lectura y no habilites permisos de trading. No compartas claves, secretos, passphrases, tokens, logs ni capturas que los contengan.

Antes de instalar o compilar una versión, revisa el código, el flujo de firma y los ajustes de credenciales. Configurar una clave en una app móvil implica riesgos propios de operar desde un dispositivo conectado.

## Descargar e instalar

Consulta [Releases](https://github.com/nanowrg/Fast-trade-/releases) para ver si hay paquetes publicados. Si no hay una versión disponible, puedes compilar el proyecto localmente.

## Requisitos de desarrollo

- Android Studio compatible con Android Gradle Plugin **9.1.1**.
- **JDK 21** y Android SDK con API 36.
- Android **7.0 (API 24)** o posterior para ejecutar la aplicación.

## Compilar y probar

```bash
git clone https://github.com/nanowrg/Fast-trade-.git
cd Fast-trade-
./gradlew assembleDebug
```

En Windows, usa `gradlew.bat assembleDebug`. El APK de depuración se genera en `app/build/outputs/apk/debug/`.

Para ejecutar las pruebas unitarias:

```bash
./gradlew test
```

El proyecto incluye pruebas unitarias para cálculos de riesgo, estrategias, firma de solicitudes y estados de interfaz.

## Estructura del proyecto

```text
app/src/main/java/com/example/
├── data/
│   ├── network/      # APIs, modelos, firma y módulos de red para exchanges
│   ├── preferences/  # Persistencia de preferencias
│   ├── repository/   # Acceso a datos y gateway de exchanges
│   └── sync/         # Sincronización en segundo plano
├── domain/
│   ├── math/         # Cálculos de tamaño, riesgo e historial de equity
│   └── model/        # Modelos de trading
├── notifications/    # Notificaciones de alertas
└── ui/
    ├── screens/      # Trading rápido, operaciones y ajustes
    ├── components/   # Componentes de terminal y gráficos
    ├── theme/        # Temas
    └── viewmodel/    # Estado y lógica de interfaz
```

## Tecnologías

- Kotlin y Jetpack Compose / Material 3
- Kotlin Coroutines y Flow
- Retrofit, OkHttp y Moshi
- AndroidX DataStore, Lifecycle y WorkManager
- Gradle Kotlin DSL y GitHub Actions

## Contribuciones

Los reportes de errores y sugerencias pueden compartirse mediante [Issues](https://github.com/nanowrg/Fast-trade-/issues). Antes de publicar logs o capturas, elimina cualquier credencial, dato de cuenta o información personal.

## Aviso de riesgo

El trading de futuros y el apalancamiento implican un alto riesgo de pérdida, incluida la pérdida total del capital. Fast Trade es una herramienta técnica, no ofrece asesoramiento financiero y no garantiza resultados. El usuario es responsable de revisar las órdenes, sus permisos API, límites de riesgo y condiciones del exchange antes de operar.

---

<!-- AUTO-UPDATE:START -->
## Novedades y última compilación

| Campo | Detalle |
| --- | --- |
| **Última versión** | `v1.0.11` |
| **Última actualización** | 2027-01-02 07:43 UTC |
| **Origen de compilación** | Automática (`push` a `main`) |
| **Descargas** | [Releases de nanowrg/Fast-trade-](https://github.com/nanowrg/Fast-trade-/releases/latest) |

### Cambios recientes

- `2027-01-02` · refactor(ui): optimize glass effects and telemetry styling (`0f9a342`)
- `2026-12-28` · feat(updater): add in-app update mechanism with UI components and preferences (`bb8d69e`)
- `2026-12-24` · feat(settings): remove rigid bounds on safety buffer offset and enhance preview (`4e3d22c`)
- `2026-12-24` · refactor(ui): update liquid glass surfaces and theme presets (`1b47de4`)
- `2026-12-23` · feat(ui): enhance terminal visual effects and liquid glass surfaces (`0ac5323`)
- `2026-12-22` · feat(trading): add adjustable safety buffer offset configuration and controls (`2e58f59`)
- `2026-12-20` · refactor: optimize network clients and chart rendering performance (`da66b3a`)
- `2026-12-20` · feat: add market kline endpoints and credential sanitization (`2e02919`)

<!-- AUTO-UPDATE:END -->
