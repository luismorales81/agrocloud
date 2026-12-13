# SPEC — Registro gratuito desde el ingreso

**Versión:** 1.1  
**Fecha:** 12 de diciembre de 2026  
**Metodología:** SDD  
**Estado:** Aprobada con el plan de implementación  
**Relacionada con:** `docs/SECURITY_AUDIT.md`, `docs/REPORTE-TECNICO-DEPLOY.md`

## 1. Objetivo

Quien no tiene cuenta puede crearla desde el ingreso de AgroCloud, confirmar el correo y entrar. El acceso es gratuito. La gestión comercial de esas cuentas queda para después.

## 2. Reglas de negocio

1. El formulario pide nombre, correo, contraseña, confirmación y nombre del establecimiento. Si el establecimiento queda vacío, se usa «Establecimiento de {nombre}».
2. La contraseña tiene al menos 8 caracteres, una letra y un número, y no supera 72 caracteres.
3. El alta no inicia sesión. La respuesta no dice si el correo ya existía.
4. El enlace de confirmación vence a las 24 horas.
5. El formulario pide elegir los módulos de acceso. Por ser gratuito, el mínimo es uno y el máximo es dos. Las opciones son cultivos, porcinos, avícola crianza, avícola postura, engorde a corral y lechería. Ponedoras no se ofrece.
6. Al confirmar el correo, si esa persona no tiene empresa, se crea la suya en estado activo, con ella como administradora y la campaña por defecto. Solo se habilitan los módulos que eligió. El resto queda apagado para esa empresa.
7. El primer ingreso sigue pidiendo el EULA que ya existe.
8. No hay pago ni aprobación manual. Cambiar los módulos después del alta queda para la gestión posterior de cuentas.

## 3. Diseño técnico

- `POST /api/auth/register` sigue siendo público. El rol global es `USUARIO_REGISTRADO` y se persiste en `user_roles`.
- El nombre del establecimiento pedido se guarda en el usuario hasta la confirmación.
- La migración `V1_199` agrega el vencimiento del token y el nombre del establecimiento. `V1_200` guarda los códigos de módulos elegidos hasta la confirmación. En producción Flyway sigue apagado: los scripts se aplican a mano.
- El establecimiento se crea en `AuthService` al confirmar, no al registrarse. Si el correo de contacto ya pertenece a otra empresa, la nueva se crea sin ese correo.
- Los correos de verificación y de recupero usan la plantilla visual de AgroCloud. El remitente es AgroCloud y la dirección `agrocloud.info@gmail.com`, tomada de `MAIL_FROM`.
- SMTP: `smtp.gmail.com`, puerto 587. `MAIL_PASSWORD` es una contraseña de aplicación y vive solo en el entorno. No se versiona.

## 4. Fuera de alcance

Cobro, cupos, aprobación manual de cuentas y buzón del dominio `agrocloud.com.ar`.
