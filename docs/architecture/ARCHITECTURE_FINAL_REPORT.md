# Informe final de evolución arquitectónica — AgroCloud

Fecha: 2026-11-18  
Rama: `architecture-improvements`  
Criterio: un cambio por necesidad comprobada. No se reescribió el monolito ni se alteraron contratos HTTP, cálculos productivos ni migraciones históricas.

## Cambios realizados

### Fase 0

`docs/architecture/ARCHITECTURE_AUDIT.md`. Diagnóstico de solo lectura: tres estilos de capas, ciclos core–cultivos y core–porcinos, huecos de `empresaId` y la suite de 66 clases de test.

### Fase 1

`docs/architecture/ARCHITECTURE_BASELINE.md`. Compilación de 1074 fuentes en verde. Suite inicial: 185 tests, 181 aprobados y 4 fallos previos.

Esos cuatro fallos se corrigieron después, sin cambiar reglas de negocio:

- `AvicolaPonedorasCrudIntegracionTest` ahora crea razas y envía `razaIds`.
- Sobre la base de pruebas `agrocloud_test_integration` se aplicaron `V1_194` (columna `empresa_id` del libro) y `V1_196` (razas de ponedoras). No se editaron los scripts históricos.

Egreso, ingreso, venta porcina y galpones de ponedoras quedaron en verde en la repetición dirigida.

### Fase 2

Un solo cruce. Porcinos dejó de abrir `CultivoRepository`.

- Puerto `ConsultaCultivoParaPorcinos` en `core.application.port`.
- Implementación `AdaptadorConsultaCultivoParaPorcinos` en cultivos.
- Consumidores: `CalendarioAlimentacionService`, `DerramePerdidaService`, `DashboardPorcinosService`.
- Se quitó la inyección sin uso de `CultivoRepository` en `ConsumoDiarioAutomaticoService`.

El nombre del cultivo y la existencia para el precio del grano se resuelven igual que antes. El mapa local `cultivosUsados` del tablero se escribía y no se leía; se eliminó sin cambiar el mapa de impacto que devuelve el método.

### Fases 5 y 6

Única integración HTTP de negocio: clima. No se agregó Resilience4j.

- `ClienteHttpClima`: conexión 5 segundos, lectura 10 segundos, sin reintentos.
- `WeatherService` (OpenWeather) y `ControladorClimaSimple` (Open-Meteo, el que usa el frontend) dejan de construir un `RestTemplate` sin límite.
- Las URLs, el parseo y el JSON de respuesta no cambian.

### Fases 3, 4 y 7

No hubo código nuevo.

- Strategy ya está en la manga de feedlot (`EstrategiaConfirmacionManga`). Los condicionales de ícono y consejo del clima no se unificaron: OpenWeather y Open-Meteo usan códigos distintos y textos distintos. Unificarlos cambiaría el consejo que ve el usuario.
- No hay un efecto secundario que se pueda publicar como evento sin mover el límite de la transacción. No se introdujo `ApplicationEventPublisher`.
- No se partió `ReportesPorcinoService`. Las tareas, el costo, la anulación, la siembra, la cosecha, el alta, la edición, la baja, el listado detallado y los recursos de una labor ya creada salieron a clases propias. Sigue una sola base de datos.

### Seguridad multiempresa

`ServicioSeguridadContexto.resolverEmpresaPermitida` es la regla común:

- Sin `empresaId` en el query, se usa la empresa del contexto (`X-Company-Id` validada, o la empresa principal).
- Un `empresaId` igual al contexto se acepta.
- Otro `empresaId` solo lo acepta el superadmin, y solo si la empresa existe. El resto recibe `IllegalArgumentException`.
- `POST /api/estados-lotes/recalcular-todos` ya no recalcula todos los lotes del sistema. Recalcula la empresa permitida.
- El progreso de lote deja de usar `user.getEmpresa()` y usa la misma regla.
- La configuración de estados deja de confiar en el `empresaId` del cliente. `GET /estados/{id}` devuelve el estado si es de esa empresa o si es una plantilla global sin empresa.
- `GET /api/v1/porcinos/catalogos/lotes` y `GET /api/labores/tareas-disponibles/lote/{loteId}` dejan de usar `user.getEmpresa()`. Usan `obtenerEmpresaIdActual()`.
- Los listados de campos, lotes y labores, y el acceso a una labor por empresa, usan la cabecera `X-Company-Id` si viene. Sin cabecera conservan `user.getEmpresa()`.
- El alta de campo, insumo y maquinaria, y el consumo o la reposición de stock de una labor, toman la empresa del contexto. Sin sesión HTTP conservan `user.getEmpresa()`.

`ConfiguracionEstadosCrudIntegracionTest` (3) y `ServicioSeguridadContextoTest` (4) pasaron.

### Lecturas de cultivos desde el core

Los servicios que solo necesitaban un dato dejaron de abrir el repositorio. El contrato HTTP y las cifras no cambian.

- `ConsultaConteosCultivos`: conteos del tablero del usuario y del tablero de administración.
- `VinculoLoteLibro`: el libro manual sigue exigiendo que el lote exista.
- `ConsultaCostosLabor`: el balance arma el mismo concepto, la misma categoría y el mismo monto. Una labor sin `costoTotal` sigue fuera de la suma.
- `VinculoCultivoComponente`: al guardar un grano propio, el insumo compuesto sustituye la referencia por el cultivo persistido si existe. Si no existe, conserva la referencia que llegó.
- El alta de egreso e ingreso ya no abre `PlotRepository`. El egreso asigna el lote solo si existe; si no, responde 400. El ingreso exige que el lote sea del usuario y no reemplaza la referencia. La actualización de egreso asigna el lote solo si existe y, si no existe, deja el anterior.
- El clima de un campo sale por `UbicacionCampoClima`: si no hay campo o no hay coordenadas, sigue respondiendo 404. Al habilitar porcinos por primera vez, el core llama `InicializacionModuloPorcinos` y ya no importa el servicio de porcinos.

Ningún servicio del core abre ya un repositorio de cultivos ni el de recetas por etapa. `RecetasPorEtapa` hace las mismas consultas y el mismo alta. Al descontar una receta, porcinos lee los ingredientes por `ConsultaComponentesReceta` con la misma consulta `findByInsumoCompuesto`. Reportes, consumo diario y el tablero de porcinos usan esa misma consulta y, para el precio por promedio ponderado, `ConsultaInventarioGrano.porCultivoMasReciente`, que delega en `findByCultivoIdOrderByFechaIngresoDesc`. Los filtros DISPONIBLE y cantidad mayor a cero siguen en el servicio. El derrame carga el insumo compuesto con `ConsultaInsumoCompuesto.porId` y el mismo mensaje si no existe. El wizard de recría busca el activo por empresa y nombre con `activoPorEmpresaYNombre`. El resumen económico usa `ConsultaInsumo.porId` y `ConsultaSalidasInventario.salidasPorOrigenYReferencias` (`listarSalidasPorOrigenYReferencias` con origen `PORCINOS`). El precio nulo sigue sin sumar y la sanidad vacía sigue en nulo. El closeout de feedlot y el nombre de insumo en huevos usan `ConsultaInsumo.porId`. El tablero cuenta con `contarPorUsuario` y `contarTodos`, y valúa el stock con `porUsuario` y `todos` sin cambiar el producto precio por stock. El chat lista activos con `activosPorEmpresa` y los movimientos recientes con `ConsultaMovimientosInventario.recientesPorEmpresa`, conservando `PageRequest.of(0, limite * 3)` y los filtros de nombre, tipo y vencimiento. La compra y la anulación del libro cargan el insumo con empresa mediante `porIdConEmpresa` y guardan el precio con `guardar` antes de reponer o consumir stock. `InsumoService` y el controlador público usan el mismo puerto para listar, guardar y borrar: el listado por empresa sigue saliendo de `filasPorEmpresa`, el stock bajo y el vencimiento siguen filtrándose en el servicio, y el controlador público conserva el 404, el 204 y el texto «InsumoRepository es null». `InventarioGranoService` crea y vende por `ConsultaInventarioGrano` y `RegistroMovimientoGrano`. Si la cosecha ya tiene inventario, lo devuelve. La venta sigue exigiendo empresa, descuenta por `consumirGranoPorInventarioId` y deja el valor y el porcentaje en el DTO. El chat lista campos, lotes y maquinaria activos por `ConsultaCatalogoCultivos` y filtra labores con la misma consulta `findActivasFiltradasByLoteIdIn`. El nombre, el estado, las fechas y el mantenimiento se siguen filtrando en el chat. El proveedor de cultivos usa el mismo catálogo para lotes accesibles, labores por lote y tipo, y cosechas. Si falta el nombre del lote responde «Debe indicar nombreLote» y, si no lo encuentra, «No se encontró lote agrícola con nombre: ». El resumen financiero usa `ConsultaLibroChat` y, sin campaña, toma los últimos tres meses. El resumen de empresa usa `ConsultaEmpresa.porId` y sigue lanzando «Empresa no encontrada». El chat de porcinos, feedlot, lechería, huevos, ponedoras y crianza lee por su puerto y conserva el límite, el orden por fecha y el filtro de nombre. Al guardar la clave de IA, el usuario se carga con `ConsultaUsuario.porId` y, si no existe, sigue lanzando «Usuario no encontrado». El alta de egreso de cultivo y la creación del lote de recría usan el mismo puerto; si falta el usuario, el egreso sigue lanzando `RuntimeException` y el lote `IllegalArgumentException`, ambos con «Usuario no encontrado». El lote de recría carga la empresa con `ConsultaEmpresa.porId` y, si no existe, sigue lanzando «Empresa no encontrada». La configuración de estados, el wizard de cultivo y el wizard de plan de recría usan el mismo puerto y el mismo mensaje. El job de consumo diario lista las empresas activas con `ConsultaEmpresa.activas`, que delega en `findByActivoTrue`. El wizard de recría guarda el recordatorio con `RegistroRecordatorio.guardar` y las alertas leen el rango con `porcinosPorRango`, la misma consulta `findRecordatoriosPorcinosPorRango`. El filtro de parto, completado y activo sigue en el servicio. La venta de grano registra el ingreso con `RegistroIngreso.guardar`, que delega en `save`, y sigue usando el id guardado para el movimiento y el log. El egreso de cultivos usa `LibroEgresoCultivo`: el alta delega en `save` y las lecturas conservan las mismas consultas. El rango del último año, el mensaje «Lote no encontrado» y el costo del insumo siguen en el servicio. Al registrar un movimiento de inventario, el usuario se asigna con `ConsultaUsuario.porId` solo si el id viene informado y el usuario existe; si no existe, el movimiento queda sin usuario. El expediente y la consulta de trazabilidad leen cultivos, porcinos, huevos, crianza, ponedoras y feedlot por sus puertos. Las consultas son las mismas, el closeout sigue calculándose en feedlot y los mensajes de entidad no encontrada siguen en el servicio. Labores, siembra, egreso de cultivo, aplicación y dosis buscan el insumo con `porId` y mantienen el mismo mensaje si no existe. La entidad de la receta sigue siendo la respuesta del servicio. Las entidades `Ingreso`, `Egreso`, `InventarioGrano`, `ComponenteInsumoCompuesto` e `Insumo` siguen apuntando a tipos de cultivos.

## Archivos afectados en código

- `core/application/port/ConsultaCultivoParaPorcinos.java` (nuevo)
- `core/application/port/package-info.java`
- `cultivos/application/AdaptadorConsultaCultivoParaPorcinos.java` (nuevo)
- `porcinos/application/CalendarioAlimentacionService.java`
- `porcinos/application/DerramePerdidaService.java`
- `porcinos/application/DashboardPorcinosService.java`
- `porcinos/application/ConsumoDiarioAutomaticoService.java`
- `core/application/ClienteHttpClima.java` (nuevo)
- `core/application/WeatherService.java`
- `controller/ControladorClimaSimple.java`
- `test/.../AdaptadorConsultaCultivoParaPorcinosTest.java` (nuevo)
- `test/.../ClienteHttpClimaTest.java` (nuevo)
- `test/.../AvicolaPonedorasCrudIntegracionTest.java`

No hay migraciones Flyway nuevas ni cambios de frontend.

## Patrones

| Patrón | Decisión |
| --- | --- |
| Puerto / adapter entre módulos | Aplicado donde un módulo ya leía a otro: cultivo para porcinos, conteos, vínculo de lote, costos de labor y grano propio del insumo compuesto. |
| Adapter HTTP de clima | Aplicado como cliente con timeout. |
| Timeout | 5 s de conexión y 10 s de lectura. Sin reintento. |
| Strategy | Ya existía en feedlot. No se agregó otra. |
| Eventos, outbox, CQRS de dos bases, circuit breaker, microservicios, Kafka | Descartados. |

## Pruebas

- Compilación posterior al vínculo de cultivo: `BUILD SUCCESS` (1085 fuentes). Aviso previo, no bloqueante, en `ServicioClienteGemini`.
- `AdaptadorVinculoCultivoComponenteTest`: 2 aprobados.
- `AdaptadorConsultaCostosLaborTest`: 2 aprobados.
- `AdaptadorConsultaCultivoParaPorcinosTest`: 7 aprobados.
- `ServicioPrecioGranoPropioTest`: 10 aprobados.
- `ClienteHttpClimaTest`: 1 aprobado. Un destino inalcanzable corta en menos de 3 segundos.
- Suite completa posterior a los cortes de `LaborService` y a la baja de la copia de permisos que ya no se llamaba: 369 pruebas, 0 fallos. `BUILD SUCCESS` el 2026-11-25T23:34:18-03:00.

## Riesgos pendientes

- Las entidades `Ingreso`, `Egreso`, `InventarioGrano`, `ComponenteInsumoCompuesto` e `Insumo` siguen referenciando tipos de cultivos. Ningún servicio del core abre esos repositorios.
- `ConsumoDiarioAutomaticoService` y `ReportesPorcinoService` ya no nombran la entidad `Cultivo`. El precio del grano propio sale de `PrecioGranoPropio`: promedio del inventario convertido a kilo, o el precio por tonelada de ese cultivo. El precio manual único de datos económicos no se reparte entre cultivos. Al listar una ración sin costo manual, el costo calculado se vuelve a guardar. Si no hay precio, ese consumo no entra en el total.
- El listado de lotes porcinos, las tareas disponibles de una labor, el movimiento de stock de una labor y el alta de campo, insumo y maquinaria usan la empresa del contexto. Si no hay sesión HTTP, el alta y el stock vuelven a `user.getEmpresa()`.
- Los listados de campos, lotes y labores, y la anulación de una labor, usan la empresa de `X-Company-Id` si la cabecera es válida. El rol se evalúa en esa empresa. Sin cabecera siguen con `user.getEmpresa()`. El token, si trae la cabecera, lleva el rol de esa empresa; el superadmin conserva el suyo.
- `LaborService` sigue siendo el punto que usa el controlador. Las tareas por estado viven en `TareasDisponiblesLabor`, el costo en `CostoLabor`, la anulación en `AnulacionLabor`, la siembra en `SiembraLabor`, la cosecha en `CosechaLabor`, el alta en `AltaLabor`, la edición en `EdicionLabor`, la baja en `BajaLabor` y el listado detallado en `ListadoLabor`, y la maquinaria o mano de obra de una labor ya creada en `RecursosLabor`. El solapamiento de siembra y cosecha vive en `SolapamientoLabor`. El costo de alimentación del reporte económico porcino quedó caracterizado en `ReportesPorcinoServiceCaracterizacionTest`. El margen del tablero quedó caracterizado en `DashboardPorcinosServiceCaracterizacionTest`: el costo manual manda, una ración sin precio usa el costo de engorde por kilo y un grano sin precio no entra al margen ni al alimento propio. Al listar una ración, `InsumoCompuestoServiceCaracterizacionTest` fija que el costo manual no se recalcula, que un grano sin precio deja el costo calculado vacío y que un precio de cultivo reemplaza el costo guardado.
- La base de pruebas local tiene registradas `V1_194`, `V1_195` y `V1_196`. `V1_195` se aplicó en esta pasada porque la tabla `avicola_huevo_venta` no existía. El perfil `test` sigue sin migrar solo.
- Ningún controlador abre transacción. La actualización, el cierre con observaciones y la baja de una recría se guardan en `RecriaService`. El listado, la lectura y el alta públicos de insumos cargan el usuario en la misma consulta o, al guardar, leen el nombre antes de armar el DTO. El texto «InsumoRepository es null» se conserva. Las asociaciones JPA de `Ingreso`, `Egreso`, `InventarioGrano`, `ComponenteInsumoCompuesto` e `Insumo` siguen como están.

## Recomendaciones futuras

1. Las consultas de calendario, filtros, lote y conteo viven en `LaborQueryService`. La copia de permisos que había quedado en `LaborService` ya no se llama y se quitó. `ReportesPorcinoService` sigue entero.
2. No publicar eventos hasta elegir un efecto y definir si el oyente vive dentro de la misma transacción.
3. Las asociaciones JPA de `Ingreso`, `Egreso`, `InventarioGrano`, `ComponenteInsumoCompuesto` e `Insumo` quedan como están. No hay otro servicio del core que abra un repositorio de cultivos.
