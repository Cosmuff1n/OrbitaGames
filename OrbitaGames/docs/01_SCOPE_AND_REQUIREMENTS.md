# Órbita Games — Alcance y requerimientos


# 1. Resumen ejecutivo y objetivos

Órbita Games es una tienda web de videojuegos. Su interfaz emplea React para navegar, consultar productos, filtrar el catálogo, operar un carrito, completar un checkout simulado y administrar recursos mediante un panel protegido. La integración fullstack añadirá un backend de microservicios Spring Boot, un **Backend for Frontend (BFF)** como única puerta pública de acceso a las APIs del negocio y tres bases de datos SQLite aisladas.

El sistema representa cada videojuego por un producto y mantiene el inventario mediante una **cantidad de stock disponible**. No existe una entidad por copia física. Las reservas y reclamaciones transaccionales operan sobre cantidades para evitar sobreventa y priorizar temporalmente a miembros registrados. El precio de cada videojuego estará vinculado a un nivel configurable, sin importes fijados en componentes React ni condiciones numéricas dispersas en Java.

## 1.1 Objetivo general

Implementar una plataforma web fullstack de venta simulada de videojuegos, con catálogo y administración persistentes, autenticación y autorización basadas en roles, control de inventario por cantidades, compras coherentes ante fallos, y una integración React–BFF–microservicios explicable de extremo a extremo.

## 1.2 Objetivos específicos

- Mantener la identidad visual y los componentes React establecidos.
- Conectar la interfaz al BFF exclusivamente mediante Axios y HTTPS en producción.
- Desarrollar `catalog-service`, `orders-service` y `users-service` con responsabilidades y bases propias.
- Implementar CRUD con Spring Data JPA y persistencia SQLite.
- Autenticar miembros y administradores con Amazon Cognito mediante Authorization Code + PKCE.
- Autorizar las acciones en el BFF según el perfil de acceso y la propiedad de los recursos.
- Permitir compras de invitados sin reservar existencias ni consultar historiales.
- Ofrecer reservas de **30 segundos, configurables**, a miembros y administradores.
- Coordinar ventas y compensaciones entre servicios sin asumir transacciones SQL distribuidas automáticas.
- Conservar errores coherentes y rastreables en todas las capas.
- Desplegar en una instancia EC2 y aislada, mediante Docker Compose y Caddy.
- Documentar el **flujo funcional** de cada operación relevante para la implementación y la defensa.

---

# 2. Alcance y principios de diseño

## 2.1 Alcance funcional

**Incluido:** tienda pública, productos, categorías, ofertas y descuentos, carrito, compras simuladas, resultados de checkout, cuentas de miembro, perfiles, historial de pedidos para miembros, administración de productos, existencias, precios, usuarios y pedidos, reservas con vencimiento y control de acceso.

**Conservado en la interfaz:** Home, catálogo, detalle, carrito, checkout, páginas de resultado, login/registro, páginas informativas y panel administrativo. Los nombres exactos de componentes deberán cotejarse con el código React antes de modificarlos.

**Fuera del alcance inicial:** procesamiento de pagos bancarios reales, integración con pasarelas de cobro, emisión de boletas tributarias, logística de despacho real, infraestructura de mensajería distribuida, escalado horizontal de escritores SQLite y reconstrucción estética de la aplicación.

## 2.2 Principios obligatorios

1. **Frontend sin rediseño:** conservar la estética, tipografías, componentes, layout y navegación; sustituir únicamente las dependencias de datos y las funciones necesarias.
2. **BFF como punto único:** React desconoce las direcciones internas de los tres microservicios.
3. **Propiedad de datos:** cada microservicio administra su propia base; no existen consultas SQL cruzadas.
4. **Capas con responsabilidad específica:** Controller recibe HTTP; Service define contrato; ServiceImpl contiene reglas; Repository persiste; Client/ClientImpl encapsula llamadas remotas.
5. **Configuración central:** precio, duración de reserva, endpoints, puertos, credenciales y parámetros operativos no se dispersan como literales de negocio.
6. **DTO distintos de Entity:** transportar datos no equivale a exponer directamente tablas JPA.
7. **Seguridad real en el servidor:** ocultar botones no constituye autorización.
8. **Concurrencia controlada:** la última unidad nunca puede quedar vendida dos veces.
9. **Claridad antes que complejidad:** introducir una clase o dependencia solo cuando tiene una responsabilidad verificable.
10. **Explicación por bloques y flujos:** no se exige memorizar cada línea; se exige comprender decisiones, rutas, validaciones, estados y errores.

---

# 3. Actores y RBAC

Se utilizarán **tres niveles lógicos de acceso**:

| Acceso | Identidad | Capacidades principales |
|---|---|---|
| `ROLE_CUSTOMER` | Visitante anónimo, sin JWT | Consultar catálogo, agregar al carrito y comprar como invitado; sin reserva ni historial consultable. |
| `ROLE_MEMBER` | Usuario autenticado en Cognito | Consultar, comprar, reservar unidades por 30 segundos y consultar únicamente pedidos propios. |
| `ROLE_ADMIN` | Usuario autenticado con permisos administrativos | Todas las capacidades de miembro y administración integral de catálogo, unidades, precios, pedidos y perfiles. |

**Precisión de implementación:** `ROLE_CUSTOMER` es una etiqueta lógica para el acceso público. No debe fabricarse un JWT ni afirmarse que Cognito asignó un grupo a alguien que no inició sesión. Los endpoints para invitados se permitirán expresamente mediante reglas públicas; los grupos autenticados serán `MEMBER` y `ADMIN` y se mapearán a autoridades Spring `ROLE_MEMBER` y `ROLE_ADMIN`.

## 3.1 Matriz de permisos

| Operación | CUSTOMER | MEMBER | ADMIN |
|---|:---:|:---:|:---:|
| Consultar productos, categorías, descuentos y disponibilidad | Sí | Sí | Sí |
| Agregar productos al carrito visual | Sí | Sí | Sí |
| Crear compra simulada | Sí | Sí | Sí |
| Crear y liberar reservas temporales | No | Sí | Sí |
| Consultar pedidos propios | No | Sí | Sí |
| Consultar todos los pedidos | No | No | Sí |
| CRUD de productos y categorías | No | No | Sí |
| Administrar cantidades de stock | No | No | Sí |
| Modificar niveles de precios | No | No | Sí |
| Administrar usuarios y perfiles ajenos | No | No | Sí |

**Propiedad:** un miembro no puede consultar ni cancelar reservas o pedidos de otra persona. La autorización usará el identificador estable `sub` del token validado, no un `userId` arbitrario recibido desde React.

---

# 4. Requisitos funcionales y reglas del negocio

## 4.1 Requisitos funcionales

| Código | Requisito |
|---|---|
| RF-01 | Consultar catálogo, productos, categorías, descuentos e imágenes sin autenticación. |
| RF-02 | Buscar y filtrar conservando la experiencia React existente. |
| RF-03 | Administrar catálogo mediante CRUD protegido. |
| RF-04 | Administrar categorías sin referencias huérfanas. |
| RF-05 | Modificar existencias mediante ajustes controlados y transaccionales. |
| RF-06 | Informar `stock` desde `ProductEntity.availableStock`; no crear entidades por copia física. |
| RF-07 | Asociar cada producto a un nivel de precio global editable. |
| RF-08 | Validar descuentos y calcular importes finales en el servidor. |
| RF-09 | Mantener carrito y subtotales orientativos en React. |
| RF-10 | Permitir checkout simulado de invitados sin reservar previamente. |
| RF-11 | Permitir reservas por cantidad exclusivas para miembros autenticados. |
| RF-12 | Verificar y vencer reservas según la duración configurada. |
| RF-13 | Evitar sobreventa ante compras/reservas concurrentes. |
| RF-14 | Guardar pedidos, líneas, totales y precios históricos. |
| RF-15 | Restringir el historial de pedidos a propietarios o administradores. |
| RF-16 | Coordinar Claims entre Orders y Catalog con idempotencia y compensaciones. |
| RF-17 | Validar Cognito y RBAC en BFF; asegurar la comunicación interna. |
| RF-18 | Devolver errores JSON controlados, sin secretos ni trazas internas. |
| RF-19 | Mantener persistencia después de reiniciar servicios. |
| RF-20 | Exponer APIs de negocio únicamente mediante el BFF. |
| RF-21 | Asociar `imageUrl` a productos y representar imágenes locales en React. |
| RF-22 | Permitir administrar la ruta de imagen sin duplicar datos comerciales en React. |

## 4.2 Reglas de negocio

- Cada producto tiene SKU único, nombre, descripción, categoría, nivel de precio, descuento, estado comercial, stock disponible y referencia visual opcional.
- `availableStock` es un **contador persistente de existencias disponibles**. Las reservas y reclamaciones descuentan cantidades atómicamente; las liberaciones/compensaciones restituyen cantidades como máximo una vez.
- No existen `ProductUnitEntity`, `unitId` ni estados individuales `DISPONIBLE`/`VENDIDO` por copia.
- Una reserva pertenece a un `memberSub` validado y tiene `quantity`, `status` y `expiresAt` verificados por Catalog.
- Los invitados pueden comprar, pero agregar artículos al carrito no bloquea stock.
- Miembros y administradores pueden solicitar reservas de 30 segundos (valor configurable) mientras haya disponibilidad.
- Catalog es el único que altera existencias o estados de reservas/Claims; Orders coordina los pasos de compra, guarda pedidos y sus snapshots.
- Las cantidades deben ser positivas; un ajuste no puede producir stock negativo. La validación efectiva reside en el servicio de negocio.
- Los niveles `LOW`, `MEDIUM`, `HIGH` y descuentos se administran en Catalog; React no decide el total final.
- Un pedido confirmado mantiene sus snapshots aunque cambien precios, imágenes, nombres o descuentos del catálogo.
- Una misma `idempotencyKey` no debe generar dos pedidos y un mismo `operationId` no debe descontar dos veces el inventario.
- Un invitado no obtiene acceso público al historial de otros pedidos.
- El backend mantiene la relación producto → `imageUrl`; los archivos estáticos viven en `frontend/public/images/products/` o un almacenamiento de imágenes apropiado.
