---
name: compose-implement
description: Procedimiento para implementar un cambio en una app Kotlin con Jetpack Compose o Compose Multiplatform/KMP (pantallas, componentes, ViewModels, navegación, repositorios, clientes de API) con arquitectura MVVM/UDF, con sus tests y su verificación. Úsalo al implementar un paso del plan o cualquier cambio de código en apps Kotlin/Compose. Lo usa también el agente android-compose-dev.
---

# Implementar en Kotlin/Compose

Resultado: el cambio implementado de la capa de datos a la UI, con flujo de datos unidireccional, previews y tests del ViewModel, y el build en verde.

## 1. Reconoce el proyecto
- Revisa `build.gradle.kts`, `libs.versions.toml` y la estructura de módulos (app, `shared`/`commonMain` si es KMP).
- Identifica las librerías ya en uso: inyección (Hilt/Koin), red (Retrofit/Ktor), persistencia (Room/SQLDelight/DataStore), navegación, imágenes (Coil).
- Busca una pantalla similar ya implementada y úsala de referencia.
- Si ya conoces el proyecto en esta sesión, salta lo que ya sepas.

## 2. Ciñete al plan
- Si hay plan (`plan/<slug>` en engram o `<handoff>/plan.md`), trabaja contra los resultados (`O1`, `O2`…) del paso: implementa lo necesario para cumplirlos, respeta las restricciones y no añadas nada fuera de alcance.
- Sigue las reglas de `.claude/rules/kotlin-compose/` (`stack`, `kotlin`, `jetpack-compose`).
- Usa solo las librerías de la regla `stack` o las que ya tenga el proyecto; si necesitas otra, no la añadas: plantéalo como decisión con `/tech-decision`.

## 3. Implementa de los datos a la UI
- Orden: modelo/dominio → repositorio → ViewModel con `UiState` → composables → navegación.
- En KMP, pon en `commonMain` todo lo que no dependa de la plataforma; usa `expect`/`actual` solo cuando sea imprescindible.
- Añade `@Preview` a los composables nuevos con estados representativos (cargando, error, con datos).

## 4. Escribe los tests junto al código
- Tests del ViewModel con `kotlinx-coroutines-test` (y Turbine si está disponible); `/tdd-cycle` si el proyecto sigue TDD.
- Cada resultado del paso cuya verificación sea un test queda cubierto por al menos uno.

## 5. Verifica
- `./gradlew assembleDebug` (o el target equivalente) y los tests del módulo (`./gradlew test`).
- Ejecuta ktlint/detekt si están configurados.

## Terminado cuando
- El paso está implementado sin nada fuera de alcance, los composables nuevos tienen previews, los ViewModels tocados tienen tests y el build, los tests y los linters del módulo pasan.
