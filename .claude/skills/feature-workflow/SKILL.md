---
name: feature-workflow
description: Flujo completo para implementar una funcionalidad o cambio no trivial, de principio a fin y guiado por resultados (ODD) - resultados acordados, plan, implementación con tests, verificación de resultados, revisión y commit. El agente principal hace el trabajo y delega en subagentes solo la exploración pesada, la verificación, la revisión y los pasos paralelos. Úsalo cuando el usuario pida una nueva funcionalidad, un endpoint, una pantalla o un cambio que afecte a varios ficheros.
---

# Flujo de implementación de funcionalidades

El flujo sigue Outcome-Driven Development (skill `/odd-cycle`): los resultados acordados en el paso 1 son el contrato del cambio y todos los pasos siguientes se refieren a ellos por su identificador (`O1`, `O2`…).

Tú (el agente principal) haces todo lo que necesita el contexto de la conversación. Los subagentes arrancan en frío y vuelven a leer reglas, plan y código, así que solo se usan donde compensa (regla `agent-workflow`): `architect` para diseños que exigen mucha exploración, `outcome-verifier` y `code-reviewer` siempre, por independencia, y los especialistas para pasos que van en paralelo.

## 1. Resultados
- Define con el usuario los resultados esperados, las restricciones y lo que queda fuera de alcance (`/odd-cycle`, pasos 1 y 2). Si necesitas contexto del código para proponerlos, léelo tú; si es mucho, usa un agente de exploración de solo lectura.
- Confirma que, si se cumplen esos resultados, el trabajo está hecho, y resuelve las preguntas abiertas que cambien el diseño antes de seguir.

## 2. Plan
- Guarda el plan en `plan/<slug>` o `<handoff>/plan.md` con el formato de `/odd-cycle` (paso 3).
- Escríbelo tú si el diseño es evidente. Delega en `architect` solo si hay que explorar muchos módulos o código desconocido, o comparar alternativas; pásale los resultados acordados y el requisito. Su respuesta trae la referencia al plan y un resumen del diseño.
- Si el diseño cambia algo que el usuario debería saber (alternativas, riesgos), resúmeselo antes de seguir.

## 3. Rama
- Crea una rama nueva desde la rama principal actualizada, según la regla `git-workflow`, con un nombre que diga qué se va a implementar: `<tipo>/<que-se-implementa>` (`feat/odd-architecture`, `fix/null-price-on-checkout`). Usa la rama propuesta en el plan; su `<slug>` identifica el plan y los ficheros de handoff.

## 4. Implementación y tests
- Implementa tú cada paso del plan con la skill de implementación del pack de la tecnología (`/spring-implement`, `/compose-implement`, `/frontend-implement`…) o, si no la hay, siguiendo las reglas del proyecto.
- Escribe los tests junto al código (`/tdd-cycle` si el proyecto sigue TDD): cada resultado cuya verificación sea un test queda cubierto por al menos uno. La suite del módulo debe pasar antes de seguir.
- Si hay pasos independientes entre sí (p. ej. backend y frontend), puedes delegarlos en paralelo en los agentes especialistas (`spring-backend-dev`, `android-compose-dev`, `frontend-dev`…), pasando el `<slug>`, la referencia al plan, el paso concreto y los IDs de los resultados que persigue (regla `agent-handoff`). No copies el plan.
- Para reproducir un bug con un test que falle, o si te faltan tests de un resultado y prefieres no hacerlo tú, delega en `test-engineer`.
- Si aparece un resultado nuevo o alguno deja de tener sentido, acuérdalo con el usuario y actualiza el plan.

## 5. Verificación y revisión
- Delega en paralelo en `outcome-verifier` y `code-reviewer`, ambos con la referencia al plan. La verificación queda en `verification/<slug>` (o en `<handoff>/outcome-verifier.md`) y los hallazgos en `<handoff>/code-reviewer.md`.
- Corrige tú los resultados `NO CUMPLIDO` y los hallazgos CRÍTICOS e IMPORTANTES: ya tienes el contexto, no vuelvas a delegar en el especialista. Lee el fichero de handoff solo para los puntos que vayas a corregir.
- Por cada `NO VERIFICABLE`, añade una verificación ejecutable o acuerda con el usuario cómo verificarlo.
- Tras corregir, repite solo lo necesario: `outcome-verifier` si cambió el comportamiento, `code-reviewer` si los cambios son significativos.
- Comenta los hallazgos MENORES al usuario sin bloquear.
- No sigas hasta que todos los resultados estén `CUMPLIDO` (o el usuario acepte explícitamente los pendientes) y no queden hallazgos críticos ni importantes abiertos.

## 6. Commit y PR
- Haz commits atómicos en inglés con Conventional Commits.
- Sube la rama (`git push -u origin <rama>`).
- Si el remoto es GitHub, abre la PR hacia la rama principal siguiendo la regla `git-workflow` (título, descripción, plantilla). La descripción incluye una sección "Outcomes" con la tabla de resultados y la evidencia de cada uno, tomada de `verification/<slug>` (o de `<handoff>/outcome-verifier.md`). No hagas merge.

## 7. Cierre
- Resume al usuario: tabla de resultados con su estado y evidencia, ficheros principales, resultado de tests y revisión, decisiones tomadas, pendientes y enlace a la PR.

## Terminado cuando
- Todos los resultados acordados están `CUMPLIDO` con evidencia (o el usuario ha aceptado los pendientes), los tests pasan, la revisión no tiene hallazgos críticos ni importantes abiertos, la PR está abierta con la sección "Outcomes" (o la rama subida si no es GitHub) y el usuario tiene el resumen con el enlace.
