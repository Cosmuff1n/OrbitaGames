# Órbita Games — Arquitectura y estructura

> **Versión:** 2.1 · **Fecha:** 1 de diciembre de 2026 · **Origen:** documentación maestra Órbita Games V2.1.
> Tecnologías, límites de servicio, CSR, Client/ClientImpl, BFF liviano y convenciones.
> Se conserva la numeración de los capítulos originales para facilitar su trazabilidad.

[Índice general](../README.md)

---

# 1. Tecnologías y decisiones técnicas

| Capa | Tecnología | Uso |
|---|---|---|
| Interfaz | React | Componentes y estados de interfaz. |
| Navegación | React Router | Vistas públicas y administración. |
| Estilos | React-Bootstrap y CSS existente | Diseño visual sin cambios de identidad. |
| HTTP frontend | Axios | Comunicación HTTPS con el BFF. |
| Autenticación | Amazon Cognito + OAuth2/OIDC PKCE | Identidad de miembros y administradores. |
| Backend | Java + Spring Boot | API REST, lógica de negocio y coordinación. |
| Dependencias/compilación | **Gradle** | Compilación y gestión de dependencias. |
| Inyección | Spring IoC + constructores | Dependencias explícitas. |
| Boilerplate | Lombok | Constructores y accesores donde correspondan. |
| Persistencia | Spring Data JPA / Hibernate | Repositorios y entidades. |
| Base de datos | SQLite, una por servicio | Persistencia local por servicio. |
| HTTP entre servicios | Spring RestClient | Integración síncrona mediante Client/ClientImpl. |
| Seguridad BFF | Spring Security | Validación de tokens y permisos. |
| Contenedores | Docker Compose | Ejecución de procesos aislados. |
| Proxy/HTTPS | Caddy | Publicación segura. |
| Servidor | AWS EC2 | Infraestructura dedicada. |

## 1.1 Elección de Gradle y riesgo académico

Se eligió **Gradle por familiaridad técnica previa y por la necesidad de reducir tiempo de configuración y aprendizaje**, manteniendo compatibilidad con el ecosistema de Spring Boot.

La pauta de evaluación nombra explícitamente **Maven**. Por ello, Gradle es una **elección técnica deliberada, pero no una equivalencia académica automáticamente aceptada**. Se deberá confirmar con el docente su aceptación o asumir el posible descuento. Esta es la única justificación del documento basada en experiencia previa.

---

# 2. Arquitectura general y límites de responsabilidad

```text
NAVEGADOR / REACT 19
  React Router + AppContext + React-Bootstrap + Axios
       │ HTTPS / JSON
       ▼
ORBITA-GAMES-BFF   (sin SQLite, Repository ni DTO propios)
  Spring Security / JWT Cognito / RBAC
  Controllers ─► Client (interfaz) ─► ClientImpl (RestClient)
  TrustedPayloadAdapter en operaciones que requieren identidad
       │ Red HTTP privada; claves de servicio
       ├──────────────────────┬──────────────────────┐
       ▼                      ▼                      ▼
CATALOG-SERVICE          ORDERS-SERVICE          USERS-SERVICE
  Productos/categorías     Pedidos/checkout         Perfiles
  PriceTier/stock          Orquestación Saga        Cognito sub
  Reservas/Claims          Snapshots históricos      users.db
  catalog.db               orders.db
       ▲                      │
       └── CatalogClient ◄────┘  (HTTP, nunca SQL cruzado)
```

- **Catalog** es dueño de `ProductEntity`, cantidades de stock, precios, categorías, reservas y operaciones Claim. También guarda `imageUrl`, no el archivo binario.
- **Orders** es dueño de `OrderEntity`, `OrderItemEntity`, estados y coordinación del checkout/compensaciones; consulta a Catalog mediante `CatalogClient`/`CatalogClientImpl`.
- **Users** es dueño de perfiles y nunca almacena contraseñas de Cognito.
- **BFF** valida tokens, aplica acceso y delega JSON vía Controllers/Clients. **No contiene una carpeta de DTO ni capa genérica `Service/ServiceImpl` para simples reenvíos**. `TrustedPayloadAdapter`, ubicado en `controller/`, reconstruye exclusivamente los campos permitidos de reservas y checkout y añade el `sub` obtenido del JWT validado.
- Los microservicios conservan sus propios `dto/`, entidades, repositorios y Service/ServiceImpl. Reducir DTO **no** implica fusionar servicios, bases de datos ni responsabilidades.

## 2.1 Invariantes arquitectónicas

**Prohibido:** React → microservicio privado; Orders → `catalog.db`; BFF → SQLite; Users → contraseñas de Cognito; React → precio definitivo; `@Transactional` presuntamente distribuido; confiar en `memberSub` enviado por el cliente o exponer credenciales internas.

**Permitido y esperado:** compartir JSON entre capas sin copiar cada DTO en el BFF; tipos auxiliares anidados en los DTO de operaciones del servicio responsable; cliente HTTP explícito para cruces entre dominios.

---

# 3. Microservicios y arquitectura interna

## 3.1 Patrón CSR de servicios persistentes

```text
Controller → Service (interfaz) → ServiceImpl → Repository JPA → Entity → SQLite
```

`CatalogServiceImpl` administra CRUD, validación comercial, categorías, precios y transformación a `ProductDto`. `InventoryServiceImpl` administra cantidades, reservas, Claim, confirmación, compensación y expiraciones. `OrderServiceImpl` coordina pedidos y Saga, sin modificar directamente la base de Catalog. `UserProfileServiceImpl` administra perfiles propios y acciones administrativas.

La aplicación utiliza inyección por constructor (`@RequiredArgsConstructor`, campos `private final`) y separa operaciones, repositorios y transporte HTTP.

## 3.2 Comunicación entre microservicios

```text
OrderServiceImpl
  └── CatalogClient (interfaz)
        └── CatalogClientImpl (RestClient)
              └── Catalog /internal/claims...
                    └── InventoryController
                          └── InventoryServiceImpl → Repository → catalog.db
```

La transacción local de Orders no puede revertir automáticamente cambios confirmados en Catalog: deben existir operaciones idempotentes de consulta, confirmación y compensación.

## 3.3 BFF liviano — Controllers, Client y ClientImpl

```text
React (Axios)
  └── BffController (@RestController)
        ├── Spring Security: JWT Cognito / RBAC
        ├── TrustedPayloadAdapter (solo reserva/checkout)
        └── Client (interfaz)
              └── ClientImpl (RestClient)
                    └── Controller del microservicio
```

El BFF utiliza `ResponseEntity<String>` y/o cuerpos JSON cuando solamente reenvía datos; no replica `ProductDto`, `OrderDto`, `PriceTierDto` ni `UserProfileDto`. La clase `TrustedPayloadAdapter` reconstruye entradas desde mapas validados **sin confiar en `memberSub` recibido de React**; en reservas exige identidad de miembro, y en checkout añade la identidad del JWT o `null` para un invitado.

**No crear `BffService`/`BffServiceImpl` por defecto**. Solo justificar una capa adicional si implementa una orquestación real distinta de la del negocio, y mantener la seguridad en BFF y la Saga en Orders.

## 3.4 Distribución de carpetas y propiedad

```text
backend/
├── catalog-service/
│   └── src/main/java/cl/orbitagames/{controller,service,serviceimpl,repository,model,dto,config,exception}
├── orders-service/
│   └── src/main/java/cl/orbitagames/{controller,service,serviceimpl,repository,model,dto,client,clientimpl,config,exception}
├── users-service/
│   └── src/main/java/cl/orbitagames/{controller,service,serviceimpl,repository,model,dto,exception}
└── orbita-games-bff/
    └── src/main/java/cl/orbitagames/{controller,client,clientimpl,config,exception}
```

Son rutas de referencia del código V2 y sus parches; los paquetes adicionales que ya existan por motivos justificados no deben eliminarse arbitrariamente. El BFF **no necesita `dto/`** en la variante simplificada.

## 3.5 DTO mínimos sin mezclar responsabilidades

| Servicio | Archivos DTO tras limpieza | Regla |
|---|---:|---|
| Catalog | 10 | Reutilizar `ProductDto`, `CategoryDto`, `PriceTierDto` para CRUD; conservar contratos de reservas, stock y Claims. |
| Orders | 6 | Mantener contratos de compra/pedido/Claim; tipos de línea anidados cuando pertenecen a ese contrato. |
| Users | 2 | `UserProfileDto` unificado y tipo de error. |
| BFF | **0** | JSON delegado; `TrustedPayloadAdapter` es adaptador de seguridad, no DTO. |
| **Total** | **18** | Cantidad de archivos después del parche; tipos Java anidados no se cuentan como archivos separados. |

No establecer un máximo arbitrario: agregar un DTO solo si existe un contrato semánticamente diferente, una validación particular o una frontera de seguridad real. `StockAdjustmentRequest`, `ReservationRequest` y `ClaimRequest` son ejemplos válidos; **no** reintroducir `ProductRequest` solo para repetir los campos de `ProductDto`.

---

# 4. Convenciones de código y colaboración

## 4.1 Nombres y formato

- Usar variables semánticas (`product`, `productId`, `reservation`, `response`, `caughtException`), no nombres de una letra.
- DTO Java en `record` con cada campo en una línea, anotaciones en línea anterior y espacio entre atributos cuando mejoren la lectura.
- Inyección de dependencias por constructor (`@RequiredArgsConstructor`, `private final`).
- Los tests de React se ubican junto a los `.jsx`; las pruebas Java siguen `src/test/java`.

```java
public record StockAdjustmentRequest(

        int delta

) {}
```

El DTO de stock es un contrato de operación separado porque su significado difiere del CRUD de productos. Las validaciones de importe/cantidad y del estado se aplican en ServiceImpl.

## 4.2 Cohesión, DTO y responsabilidad única

- Un microservicio mantiene su dominio, datos y reglas; el BFF solo autentica, autoriza, adapta lo mínimo y delega.
- No crear una clase `Request` distinta si duplica todos los campos del DTO del mismo recurso.
- No fusionar entidades o repositorios entre servicios para ahorrar clases.
- Un tipo de línea anidado en un DTO es válido cuando describe exclusivamente esa operación.
- Eliminar carpetas/clases sin uso solo después de revisar importaciones y pruebas; mantener respaldo al aplicar parches.
- El BFF **no mantiene DTO de catálogo, usuarios o pedidos** y no implementa negocio de inventario.
- `imageUrl` es un dato comercial, mientras que la imagen física y el fallback son de presentación.

## 4.3 Colaboración y control de versiones

Guardar commits pequeños, no incluir secretos/keystores ni `.db` sensibles en Git. Si un parche detecta diferencias de archivos, **no forzarlo ni descartar cambios locales**: revisar el diff y aplicar un merge seguro. En particular, conservar personalizaciones de `anime-adaptacion.css`.

---

# 5. Orden de implementación y revisión

La V2 y sus parches introducen ya varias piezas que el documento anterior mencionaba solo como futuras. El siguiente orden describe **verificación e integración**, no garantiza que cada paso ya compile en el equipo.

| Paso | Trabajo | Evidencia esperada |
|---|---|---|
| 1 | Confirmar que están aplicados el parche de DTO unificados y la limpieza de DTO de los cuatro módulos. | DTO por servicio: Catalog 10, Orders 6, Users 2, BFF 0; imports correctos. |
| 2 | Aplicar parche multimedia compatible con CSS personalizado, conservando cambios locales. | `imageUrl` en Entity/Dto y `ProductImage.jsx` en frontend; archivo CSS intacto salvo selectores nuevos. |
| 3 | Compilar cada módulo backend con Java 26 y Gradle configurado. | Builds sin errores y pruebas Java reales. |
| 4 | Construir frontend y ejecutar tests co-localizados. | `npm run build`, `npm test -- --watch=false` y resultados reales. |
| 5 | Iniciar Catalog y verificar importación PSV con SQLite nueva. | 12 productos, 12 rutas de imagen y descripción especial P5R. |
| 6 | Verificar **sin borrar DB existente** que se preservan stock/precios/descripciones administradas. | Solo se rellenan imágenes faltantes y descripción original de P5R cuando corresponda. |
| 7 | Probar rutas BFF, permisos JWT y `TrustedPayloadAdapter`. | Un `memberSub` inventado por React no se utiliza. |
| 8 | Probar reservas/Claims, última unidad, expiración, reintento y compensación. | No hay sobreventa ni descuentos/restituciones dobles. |
| 9 | Probar CRUD, imágenes, filtros, carrito, checkout y panel admin desde React. | Navegación y peticiones Axios end-to-end. |
| 10 | Despliegue privado de microservicios y público de BFF/React en EC2; añadir informe y evidencias. | HTTPS, volúmenes SQLite y recuperación de reinicio. |

Las pruebas automáticas no se consideran exitosas solo porque exista un parche o una compilación aislada de DTO.

---

# 6. Decisiones acordadas, límites y puntos operativos

## 6.1 Decisiones vigentes

| Tema | Decisión aplicada al diseño V2 |
|---|---|
| Identidad visual | Mantener CSS, componentes, diseño y logo actual; logo nuevo opcional por artista colaboradora. |
| Frontend | React 19, React Router, React-Bootstrap, Axios → BFF. |
| Servicios | Catalog, Orders, Users y BFF independientes. |
| Servicios persistentes | Controller → Service → ServiceImpl → Repository → Entity → SQLite. |
| BFF | Controller → Client → ClientImpl/RestClient, sin DTO propios ni ServiceImpl de simple proxy. |
| Seguridad BFF | Cognito/JWT/RBAC + `TrustedPayloadAdapter` para reservas y checkout. |
| Compilación | Java 26, Spring Boot 4.0.9, Gradle; criterio docente por Maven aún por considerar. |
| Bases de datos | `catalog.db`, `orders.db`, `users.db`; ninguna para BFF. |
| Inventario | **Cantidad `availableStock`, no copias individuales `ProductUnitEntity`.** |
| Reserva | Cantidad por producto durante 30 s configurables; miembro autenticado. |
| Claims/Saga | Catalog controla stock y Claims; Orders coordina pedido, confirmación, compensación e idempotencia. |
| DTO | CRUD por recurso reutiliza DTO cuando es viable; Requests operativos conservados; tipos de línea anidados. |
| Imagen | `ProductDto.imageUrl` / `ProductEntity.imageUrl`, archivos estáticos en React `public/images/products`. |
| Inicialización | Catalog lee PSV, no reinicia productos ya existentes, rellena imágenes ausentes de forma conservadora. |
| Persona 5 Royal | Descripción: `Protagonizado por el sujeto que se parece a Charlie`. |
| CSS | Preservar `anime-adaptacion.css` personalizado; solo añadir clases faltantes. |
| Autorización | MEMBER consulta solo propios, CUSTOMER invitado sin reserva, ADMIN administra. |
| Precios | LOW $30.000, MEDIUM $50.000, HIGH $70.000 iniciales y editables. |
| Despliegue | EC2 dedicada, Docker Compose, Caddy HTTPS, red interna y volúmenes. |
| Tests | Mínimo 20 Jest co-localizados y pruebas Java; verificar todo antes de declarar éxito. |

## 6.2 Pendientes de comprobación y decisiones operativas

1. Confirmar aplicación exitosa de los tres parches en la copia local de trabajo; el primer instalador multimedia se detuvo al detectar CSS modificado, y se proporcionó una versión compatible con personalizaciones.
2. Ejecutar `gradlew.bat clean build` o compilar módulo por módulo con JDK 26; revisar resultado, no inferirlo.
3. Ejecutar `npm run build` y `npm test -- --watch=false` tras instalar dependencias del frontend.
4. Probar migración de `imageUrl` sobre una copia de `catalog.db` real con sus datos de stock/precio preservados.
5. Decidir carátulas definitivas y revisar derechos de uso; los SVG actuales son **provisionales y originales**, no carátulas oficiales.
6. Completar pruebas de JWT, permisos, comunicación interna confiable, última unidad, idempotencia, Saga y fallback visual.
7. Validar despliegue, respaldos SQLite, políticas de origen/HTTPS y redirecciones Cognito.
8. Confirmar aceptación académica de Gradle frente a la referencia a Maven en la pauta.

**Criterio rector:** menos clases no significa menos arquitectura. Mantener fronteras de dominio, estados consistentes, protección de identidad y código legible; evitar duplicación de DTO sin justificación.
