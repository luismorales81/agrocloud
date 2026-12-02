# Línea base de compilación y pruebas — AgroCloud (Fase 1)

Fecha: 2026-11-18  
Rama: `architecture-improvements`  
Alcance: compilar y ejecutar la suite existente. No se modificó lógica productiva, tests ni migraciones.

El único archivo nuevo de la fase anterior es `docs/architecture/ARCHITECTURE_AUDIT.md`. Los cuatro fallos de esta corrida son previos a cualquier cambio de arquitectura de esta rama.

## Entorno

- JDK 17.0.12 (Oracle), Maven 3.9.6.
- El servicio Windows `MySQL80` estaba detenido. `Start-Service` no pudo abrirlo (permiso insuficiente).
- Se usó el contenedor ya existente `agrogestion-mysql` (Docker 29.5.3), estado `healthy`, puerto del host `3307`.
- La configuración local `agrogestion-backend/src/test/resources/application-test.properties` apunta a `agrocloud_test_integration` en ese puerto. El archivo está en gitignore. Flyway queda desactivado en el perfil `test` (`spring.flyway.enabled=false`, `ddl-auto=none`): la suite no migra el esquema.
- No se aplicó `flyway:migrate` sobre esa base. El esquema del volumen es anterior a la columna `empresa_id` de `cultivo_ingresos` / `cultivo_egresos` (`V1_194__Libro_empresa_modulo.sql`).

## Comandos

Compilación, exitosa:

```text
mvn -f agrogestion-backend/pom.xml -DskipTests compile
```

Resultado: `BUILD SUCCESS` en 24 s. Javac compiló 1074 fuentes con release 17. Aviso previo, no bloqueante: `ServicioClienteGemini` usa operaciones no chequeadas (`-Xlint:unchecked`).

Un primer `mvn test -Dspring.profiles.active=test` falló en 0,5 s porque PowerShell partió el argumento y Maven recibió la fase `.profiles.active=test`. No llegó a ejecutar tests. El perfil ya lo fija Surefire en el `pom.xml`.

Suite completa, exit code 1:

```text
mvn -f agrogestion-backend/pom.xml test "-Dspring.profiles.active=test"
```

Duración: 2 min 47 s. Surefire 3.5.4.

## Resultado de la suite

| Medida | Valor |
| --- | ---: |
| Tests ejecutados | 185 |
| Fallos | 4 |
| Errores de infraestructura del runner | 0 |
| Omitidos | 0 |
| Aprobados | 181 |

No hay `@Disabled` en `src/test`. Los 181 aprobados incluyen los unitarios sin Spring (cálculos, feedlot, avícola, lechería, trazabilidad, cifrado) y la mayoría de los CRUD de integración.

## Fallos previos

Ninguno fue introducido en esta rama. No se cambió el código para hacerlos pasar.

### 1. `AvicolaPonedorasCrudIntegracionTest.cicloCrud_galpon_ok`

- Esperado: HTTP 201 al crear galpón.
- Obtenido: HTTP 400.
- Causa en log: `IllegalArgumentException: El galpón debe tener al menos una raza` en `ServicioAvicolaPonedorasGalpon`.
- El test envía el campo legado `raza` (`Hy-Line`). La regla actual exige composición de razas. El establecimiento asociado respondió 200. El otro método de la clase, `listarGalpones_conModulo_ok`, pasó.
- Es un desajuste entre el test y la regla ya implementada. No es un fallo de esquema.

### 2. `EgresoCrudIntegracionTest.cicloCrud_egreso_ok`

- Esperado: HTTP 201 en `POST /api/v1/egresos`.
- Obtenido: HTTP 500.
- Causa: `SQLSyntaxErrorException: Unknown column 'empresa_id' in 'field list'` al insertar el egreso.
- La columna la agrega `V1_194__Libro_empresa_modulo.sql`. El perfil de test no ejecuta Flyway y el volumen de `agrocloud_test_integration` no la tiene.

### 3. `IngresoCrudIntegracionTest.cicloCrud_ingreso_ok`

- Esperado: HTTP 200.
- Obtenido: HTTP 500.
- Causa: la misma columna ausente en `INSERT` de `cultivo_ingresos` (`empresa_id` y el resto de campos de libro que viajan en esa sentencia).

### 4. `PorcinosControllerIntegracionTest.cicloCompleto_reproduccionLoteVenta`

- Esperado: HTTP 201 al registrar la venta.
- Obtenido: HTTP 500.
- Causa: `SELECT` sobre `cultivo_ingresos` incluyendo `empresa_id`. Mismo desfase de esquema que los puntos 2 y 3. El resto de esa clase no está en la lista de fallos; falló solo este método (3 tests en la clase, 1 fallo).

En CI (`.github/workflows/maven-tests.yml`) Flyway migra una base vacía `agrocloud_test_integration` antes de `mvn test`. Esos tres fallos de columna pueden no reproducirse allí. Esta corrida local no equivale a esa base recién migrada.

Avisos que no rompieron assertions: `ModuleAccessInterceptor` registró empresas de test sin el módulo FEEDLOT, LECHERIA o PORCINOS habilitado. Esas clases igual terminaron en verde, salvo el método de venta porcina citado arriba.

## Cobertura que esta corrida ejercitó

- Cultivos: campo, lote, cultivo, labor, insumo, maquinaria, configuración de estados, transición de estado y estado derivado. Ingreso y egreso fallaron por esquema.
- Feedlot: operaciones, dietas, lotes, closeout, reportes, manga (enrolamiento, pesada, sanidad, recuento, baja, normalización EID, importación de ejemplos) y CRUD de corral, dieta, consumo, pesada, establecimiento y sesión.
- Avícola: composición de razas, cierre y operaciones de crianza, venta de huevos, CRUD de crianza y huevos. Ponedoras: listado ok, alta de galpón fallida por la regla de razas.
- Lechería: ordeñe, panel, establecimiento y controlador.
- Porcinos: catálogos, madre y padrillo en verde. El ciclo reproducción–lote–venta falló al persistir el ingreso.
- Core puntual: costo de insumo, conversión de tipo, campaña (Mockito).
- Trazabilidad comercial, validación de trazabilidad, wizard, roles, recordatorios, calendario y cifrado de claves del chat.

Los tests de integración HTTP arrancan con `addFilters = false` en la base común. Esta corrida no demuestra autenticación JWT ni el aislamiento por `X-Company-Id`.

## Procesos críticos sin cobertura

Siguen sin clase de test propia, igual que en la auditoría:

- Autenticación y sesión: `AuthService`, `JwtService`, `AuthController`.
- Tenant: `ServicioSeguridadContexto`, `EmpresaService`, `EmpresaContextService`, recálculo global de `EstadoLoteController`.
- Inventario central: `InventoryServiceImpl`, `PreparacionRecetaService`, `InventarioGranoService`, `InsumoCompuestoService`.
- Economía: `BalanceService`.
- Cultivos de alto riesgo: `LaborService` (solo hay test de transición de estado), `SiembraService`, `CicloCultivoService`, reportes.
- Porcinos operativos: parto, gestación, destete, recría, faena, consumo diario automático, reportes.
- Administración global y tablero principal.

No se agregaron tests en esta fase. Hacerlos pasar no justifica cambiar la regla del galpón ni el mapeo de `empresa_id`.

## Separación respecto de cambios futuros

Cualquier fallo nuevo deberá compararse con esta lista. Hoy los únicos rojos son:

1. `AvicolaPonedorasCrudIntegracionTest.cicloCrud_galpon_ok`
2. `EgresoCrudIntegracionTest.cicloCrud_egreso_ok`
3. `IngresoCrudIntegracionTest.cicloCrud_ingreso_ok`
4. `PorcinosControllerIntegracionTest.cicloCompleto_reproduccionLoteVenta`

Antes de atribuir un rojo de ingreso, egreso o venta porcina a un refactor, hay que repetir la suite contra un esquema con `V1_194` aplicada. El fallo del galpón se reproduce con el esquema actual y el payload del test.

## Qué no se hizo

- No se modificó código de producción ni tests.
- No se ejecutó Flyway ni se alteraron datos para forzar el verde.
- No se inició la Fase 2.
- No hay commit.
