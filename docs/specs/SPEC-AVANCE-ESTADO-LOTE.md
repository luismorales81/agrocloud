# SPEC: Avance del estado del lote

**Estado:** Aprobada con el plan de implementación  
**Módulo:** Cultivos  
**Fecha:** 2026-12-02  
**Reemplaza:** la regla de tareas de `SPEC-ESTADOS-TRANSICIONES-TAREAS.md` que hacía avanzar el lote al completar tareas obligatorias (o todas, si no había obligatorias).

## Objetivo

El estado del lote describe la fenología o la ocupación del suelo. Una labor cultural repetida (riego, fertilización, monitoreo, pulverización) no cambia ese estado. El usuario no escribe en observaciones una orden de avance.

## Disparadores

El recálculo los evalúa en este orden.

1. **Estado fijado a mano.** Si el lote quedó en un estado confirmado por el usuario y no hubo un evento posterior, se conserva. Un evento posterior es una siembra `COMPLETADA` o una cosecha vigente con fecha estrictamente posterior al día en que se fijó el estado.
2. **Cosecha vigente del ciclo.** Pasa al estado de postcosecha configurado (rebrote, cosechado, levantado o dormancia).
3. **Sin siembra `COMPLETADA`.** Vuelve al estado inicial. Una siembra `PLANIFICADA` o `EN_PROGRESO` no cuenta.
4. **Con siembra `COMPLETADA`.** El modo del estado actual decide el paso siguiente:
   - `TIEMPO` o `MIXTO`: si los días desde la siembra alcanzan `diasMinimos` de un estado de orden mayor o igual, ese es el estado.
   - `TAREAS` o `MIXTO`: si todas las tareas marcadas como hito de ese estado tienen una labor `COMPLETADA` del ciclo, se toma la transición de salida de menor orden de destino que avance.
   - `EVENTO`: no usa días ni hitos. Solo siembra completada, cosecha o cambio manual.
   - Sin estado actual persistido, el modo se trata como `MIXTO`.

No se usan grados-día. El tiempo es `diasMinimos` desde la fecha de siembra.

## Tareas

| Marca | Efecto |
|---|---|
| Hito | Puede abrir la transición si el modo es `TAREAS` o `MIXTO`. Tiene que estar `COMPLETADA` y con fecha de realización igual o posterior a la siembra del ciclo. |
| Obligatoria | Solo aviso en el panel. No cambia el estado. |
| Sin marcas | Labor permitida en el estado. Se puede repetir creando otra labor. |

Si el modo es `TAREAS` y el estado no tiene hitos, no hay salto automático.

La misma fila de labor `COMPLETADA` no se reabre. Repetir el trabajo es otra labor. En un mismo estado puede haber más de una tarea del mismo tipo de labor si el nombre es distinto (fertilización de base y de cobertura).

Las tareas ya cargadas no se convierten en hitos. Quien quiera que una tarea mueva el lote tiene que marcarla.

## Cambio manual

Enfermo, abandono y cosecha anticipada se confirman en el flujo de cambio de estado, con motivo. No se detecta la palabra «ABANDONO» en la descripción ni en las observaciones.

El cambio manual deja el lote fijado. El recálculo automático no lo pisa hasta una siembra completada o una cosecha con fecha posterior.

## Lote sin esquema de cultivo

Sigue el calendario fijo de respaldo (15, 45 y 100 días) solo si hay siembra `COMPLETADA`. Un riego o una fertilización no adelantan ese calendario. El abandono por texto deja de existir: sin esquema, el abandono es un cambio manual del estado.
