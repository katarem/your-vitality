# Flujo de trabajo con agentes

- Trabaja guiado por resultados (Outcome-Driven Development, skill `/odd-cycle`): todo cambio no trivial empieza con una lista de resultados observables y verificables (`O1`, `O2`…), acordada con el usuario, y termina cuando cada uno está demostrado con evidencia.
- No escribas código de un cambio no trivial (más de un fichero, decisiones de diseño o requisitos ambiguos) antes de tener los resultados acordados y el plan guardado (regla `agent-handoff`).
- Haz tú el trabajo que necesita el contexto de la conversación: acordar resultados, planificar, implementar, escribir los tests junto al código y corregir lo que señalen la verificación o la revisión. Usa la skill de implementación del pack de la tecnología (`/spring-implement`, `/compose-implement`, `/frontend-implement`…) y las reglas de `.claude/rules/`.
- Delega en un subagente solo cuando aislar el contexto compense el arranque en frío:
  - **Lectura masiva con salida corta**: diseño que exige explorar muchos módulos o código desconocido (`architect`).
  - **Independencia**: verificar resultados (`outcome-verifier`) y revisar el cambio (`code-reviewer`). Son siempre subagentes: quien implementa no se verifica ni se revisa a sí mismo.
  - **Paralelismo**: pasos independientes entre sí, como backend y frontend a la vez (agentes especialistas: `spring-backend-dev`, `android-compose-dev`, `frontend-dev`…).
- No delegues lo que vas a tener que releer entero ni tareas cortas: el subagente vuelve a cargar reglas, plan y ficheros antes de empezar.
- Tras implementar, usa `outcome-verifier` para demostrar cada resultado contra la realidad y `code-reviewer` antes de abrir la PR; pueden ir en paralelo.
- No des un cambio por terminado ni abras la PR con resultados `NO CUMPLIDO` o `NO VERIFICABLE`, salvo que el usuario lo acepte explícitamente.
- Los subagentes no ven la conversación: al delegar, pásales el objetivo, la tarea concreta, los IDs de los resultados que cubre y la referencia al plan (`plan/<slug>` en engram o la ruta de `plan.md`), no el plan copiado. Delegación y respuestas siguen la regla `agent-handoff`.
- Si un subagente devuelve un resultado incompleto o dudoso, verifícalo antes de presentarlo como hecho.
