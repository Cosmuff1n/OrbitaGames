# Órbita Games — Flujo de datos y comunicación

> Guía de lectura de los flujos documentados en la versión 2.1. No representa resultados de pruebas de integración ya ejecutadas. Los ocho escenarios detallados están en [03_USE_CASES_AND_FLOWS.md](03_USE_CASES_AND_FLOWS.md), capítulo 15.

## Flujo general de la aplicación

```text
React (pantallas y AppContext)
        │ Axios: JSON sobre HTTP(S)
        ▼
BFF (Controller → Client → ClientImpl)
        │ RestClient
        ├──► Catalog: productos, precios, stock, reservas
        │         └──► SQLite exclusivo de Catalog
        ├──► Orders: checkout, estados y coordinación de compra
        │         └──► SQLite exclusivo de Orders
        └──► Users: perfiles y datos del usuario
                  └──► SQLite exclusivo de Users
```

**Separación de responsabilidades:** React no consulta directamente las bases de datos; BFF no mantiene repositorios ni una base de datos propia; Catalog es el único servicio que modifica el inventario. Véase [ARCHITECTURE.md](ARCHITECTURE.md), capítulos 6 y 8.

## Catálogo e imágenes

```text
Catalog (ProductEntity/SQLite, incluye imageUrl)
      → Controller
      → ClientImpl del BFF
      → JSON vía Axios
      → React (ProductCard/ProductImage)
      → archivo estático public/images/products/...
```

Las semillas inicializan datos comerciales en Catalog; React aloja los archivos de portada y aplica el diseño visual. La ruta `imageUrl` une ambos extremos, sin almacenar imágenes binarias en SQLite. La actualización conservadora de bases existentes está documentada en [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md), capítulo 22. El detalle del contrato se encuentra en [API_ENDPOINTS.md](API_ENDPOINTS.md), capítulo 14.

## Reserva de miembro

```text
React → BFF valida JWT Cognito y extrae sub
      → Catalog comprueba stock y registra reserva temporal por cantidad
      → respuesta HTTP con estado y vencimiento
      → React muestra la reserva
```

El control de stock y la expiración son responsabilidad de Catalog, no de React. Las reglas están en [02_BUSINESS_RULES.md](02_BUSINESS_RULES.md), capítulo 12; el recorrido de la última unidad, en [03_USE_CASES_AND_FLOWS.md](03_USE_CASES_AND_FLOWS.md), 15.3–15.4.

## Checkout e inventario

```text
React → BFF → Orders (coordina compra)
                 ├──► Catalog (claim/consumo de cantidades)
                 └──► SQLite de Orders (estado de pedido)
          ← resultado confirmado, rechazado o pendiente de reconciliación
```

`@Transactional` cubre transacciones locales dentro de un servicio: no crea una transacción SQL global entre bases. Orders coordina recuperación e idempotencia y Catalog actualiza cantidades de forma atómica. Véase [02_BUSINESS_RULES.md](02_BUSINESS_RULES.md), capítulo 13, y [03_USE_CASES_AND_FLOWS.md](03_USE_CASES_AND_FLOWS.md), 15.5–15.6.

## Identidad y permisos

Amazon Cognito autentica a MEMBER/ADMIN; BFF verifica el token y aplica autorización. Para una reserva o compra autenticada, el identificador `sub` se obtiene del token verificado, no de un campo arbitrario enviado por React. CUSTOMER puede realizar acciones públicas sin JWT. Véase [SECURITY.md](SECURITY.md), capítulo 11.

## Estado de verificación

Esta página resume decisiones y flujos de diseño del documento maestro V2.1. **No certifica** que los cuatro módulos compilen, que las operaciones se hayan probado extremo a extremo o que el parche más reciente ya esté instalado en la copia local. Consulta [TESTING.md](TESTING.md) y [DEPLOYMENT.md](DEPLOYMENT.md).
