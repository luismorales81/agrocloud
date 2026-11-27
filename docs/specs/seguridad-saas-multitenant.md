# SPEC — Aislamiento SaaS y revocación de sesión

**Versión:** 1.0
**Fecha:** 2026-11-27
**Metodología:** SDD
**Estado:** Aprobada para implementación (plan de auditoría de seguridad)

## 1. Objetivo

Cerrar el acceso cruzado entre empresas y permitir revocar sesiones, sin cambiar reglas de negocio ni el JSON de login que ya consume el frontend.

## 2. Alcance

- Denegar `/api/public/**`. Esos controladores listan y modifican datos de todas las empresas. El frontend no los llama. El código de los controladores se conserva.
- Los listados de ingresos por tipo y por lote, y el de egresos por lote, solo devuelven datos del usuario autenticado y de la empresa del contexto. Un lote de otra empresa responde 404.
- El PDF de trazabilidad de otra empresa responde 404.
- El access token lleva `jti`. Logout y el cambio o recupero de contraseña impiden seguir usando esa sesión.
- Refresh opaco en cookie `HttpOnly` distinta, con hash en base y rotación. Reutilizar un refresh ya rotado revoca la familia y responde 401.
- El login sigue devolviendo el mismo cuerpo y la cookie de acceso. El frontend no tiene que llamar a refresh para operar.
- Perfil `prod`: falla al arrancar si faltan credenciales obligatorias o si la URL es H2. No imprime valores.
- CORS solo en `SecurityConfig`. Sin `*` en perfiles de despliegue.
- Health sin detalles en la configuración base. Métricas siguen exigiendo superadmin.
- La publicación de imágenes Docker espera a que pasen las pruebas Maven del mismo workflow reutilizable.
- Pruebas de integración con filtros de seguridad activos y dos empresas.

## 3. Fuera de alcance

- No se renombran `DATABASE_URL`, `DATABASE_USERNAME` ni `DATABASE_PASSWORD`.
- No se activa Flyway por defecto en `prod`.
- No se ejecutan las pruebas dentro del Dockerfile.
- No se reescribe el historial Git ni se hace push.
- No se agrega Redis. El límite de tasa sigue en memoria y no es global entre instancias.
- No se acorta la vigencia de 24 horas del access token.
- No se elimina el campo `token` del JSON de login.

## 4. Criterios de aceptación

- Usuario de la empresa A no lee, modifica ni borra un ingreso de la empresa B.
- Usuario sin rol de administrador recibe 403 en `/api/admin/**` y en `/api/admin-global/**`.
- Token vencido o inválido recibe 401.
- Refresh reutilizado recibe 401.
- Solicitud anónima a un endpoint protegido recibe 401.
- Documento de trazabilidad de otra empresa recibe 404.
- `X-Company-Id` de una empresa ajena es rechazado.
- Un listado por lote no incluye filas de la otra empresa.
