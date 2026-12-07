# Órbita Games — Autenticación y seguridad

> **Versión:** 2.1 · **Fecha:** 1 de diciembre de 2026 · **Origen:** documentación maestra Órbita Games V2.1.
> Amazon Cognito, JWT, RBAC, sesiones y controles de acceso.
> Se conserva la numeración de los capítulos originales para facilitar su trazabilidad.

[Índice general](../README.md)

---

# 11. Seguridad, Cognito y sesiones

## 11.1 Autenticación

Para `ROLE_MEMBER` y `ROLE_ADMIN` se utilizará **Amazon Cognito User Pool**, con **Authorization Code + PKCE** y cliente web sin secreto embebido. El User Pool de la tienda es independiente y su denominación se ajustará a Órbita Games.

```text
React → Cognito Hosted UI → redirección OAuth2
      → sesión de usuario autenticado
      → solicitud Axios con identidad válida
      → BFF / Spring Security
      → regla RBAC + pertenencia del recurso
      → ClientImpl / microservicio privado
```

La variante exacta de sesión del navegador (gestión en memoria, renovación, almacenamiento o sesión mediada por BFF) deberá implementarse y validarse con criterios de seguridad web. **No se trasladará literalmente un mecanismo de tokens de una aplicación móvil al navegador**, ni se declarará cerrada una elección de almacenamiento aún no implementada.

## 11.2 Responsabilidades de seguridad

**Cognito:** identidad y emisión de tokens.  
**React:** inicio/cierre de sesión y presentación del estado de usuario.  
**BFF:** validación de firma JWT, `issuer`, expiración, uso del token, cliente autorizado; mapeo de grupos a roles y autorización por endpoints/propiedad.  
**Microservicios:** validación de reglas comerciales y acceso exclusivamente a través de una red/canal interno de confianza.  
**Infraestructura:** TLS público, aislamiento de puertos y protección de datos persistentes.

**Nota crítica:** la red privada por sí sola no equivale a autenticación entre servicios. Antes de desplegar, se implementarán restricciones de acceso interno y un mecanismo apropiado para confiar en la identidad/operación transmitida por el BFF; no basta con aceptar una cabecera `userId` falsificable. La validación completa de Cognito no necesita duplicarse en cada microservicio, pero el canal interno sí debe ser defendido.

## 11.3 Sesiones y autorización en React

- Una ruta visual `Admin` puede ocultarse si no corresponde el rol, pero **el BFF debe rechazar** la misma operación sin permiso.
- Un cliente no puede enviar un `memberSub` de otra persona para consultar pedidos ajenos.
- El checkout invitado no requiere JWT; sí validación de datos y medidas antiabuso razonables.
- `401` significa no autenticado/credencial inválida; `403`, autenticado sin permiso.
- Logout invalida el estado de interfaz y sigue el flujo de cierre de sesión compatible con Cognito.
