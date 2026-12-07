# Órbita Games — Casos de uso y flujos


---

# 1. Flujos completos para implementación y defensa

> Para cada flujo poder explicar quién lo inicia, qué Controller recibe HTTP, qué Client delega, dónde se valida el dominio, qué tabla cambia y qué respuesta recibe React.

## 1.1 Consultar catálogo y mostrar carátula

```text
React / Products
  → Axios GET /api/products
  → BFF CatalogBffController → CatalogClient → CatalogClientImpl
  → Catalog Controller → CatalogServiceImpl → ProductRepository / PriceTierRepository
  → ProductDto (id, sku, ..., stock, imageUrl)
  → JSON al BFF → React ProductCard → ProductImage
  → navegador solicita /images/products/archivo.svg desde el origen del frontend
```

**Responsabilidad:** Catalog conserva la ruta; el servidor de frontend entrega el archivo. Si la imagen no carga, `ProductImage` presenta `placeholder.svg`.

## 1.2 Administrador cambia nivel HIGH

```text
React admin → PUT /api/admin/price-tiers/HIGH
 → BFF comprueba ROLE_ADMIN → CatalogClientImpl
 → Catalog ServiceImpl → PriceTierRepository → catalog.db
 → React consulta catálogo actualizado y muestra nuevo precio
```

## 1.3 Miembro reserva la última unidad disponible

```text
MEMBER agrega cantidad 1 al carrito
 → POST /api/reservations con productId y quantity
 → BFF valida JWT y TrustedPayloadAdapter añade memberSub real
 → ClientImpl → Catalog InventoryController → InventoryServiceImpl
 → UPDATE condicional de availableStock; crea StockReservationEntity ACTIVE
 → reserva con expiresAt vuelve a React
 → segundo solicitante recibe falta de stock
```

## 1.4 Invitado intenta comprar una cantidad reservada

```text
CUSTOMER tiene carrito local, no reserva
 → checkout invitado → BFF → Orders
 → Orders CatalogClient → Catalog Claim
 → condición de stock insuficiente → 409 controlado
 → React informa disponibilidad; no se crea compra confirmada
```

## 1.5 Compra exitosa de miembro

```text
JWT MEMBER + CheckoutRequest
 → BFF TrustedPayloadAdapter inserta memberSub desde JWT
 → Orders OrderServiceImpl registra idempotencyKey y pedido PENDING
 → CatalogClient reclama cantidades/reservas idempotentemente
 → Catalog marca operaciones/reservas PROCESSING
 → resultado simulado aprobado → Catalog confirma Claim
 → Orders almacena snapshots y CONFIRMED
 → React muestra resultado y actualiza carrito
```

La confirmación de una reserva predescontada **no vuelve a descontar** el stock.

## 1.6 Rechazo, timeout y reconciliación

```text
Checkout → Orders PENDING → Catalog Claim
  ├── rechazo conocido → Catalog compensate → Orders REJECTED/CANCELLED
  └── respuesta incierta → Orders RECONCILIATION_REQUIRED
         → consulta por operationId / reintento idempotente
```

La transacción SQL de Orders no revierte automáticamente Catalog. No dar por exitosa una operación con resultado desconocido.

## 1.7 Autenticación y autorización

```text
React → Cognito Authorization Code + PKCE
 → Axios a BFF con credencial válida
 → Spring Security JWT + RBAC
 → BFF decide acceso y extrae JWT sub
 → ClientImpl protegido → microservicio
```

Comprobar por HTTP que visitantes no puedan reservar/administrar y que un MEMBER no vea pedidos ajenos. La autenticación interna no se sustituye por confiar solamente en un encabezado controlado por el navegador.

## 1.8 Persistencia, seeds e imágenes tras reinicio

```text
Catalog almacena cambios en catalog.db
 → reinicio sin borrar volumen
 → CatalogSeedData no recrea productos existentes ni pisa stock/precios
 → si faltaba imageUrl, lo rellena desde catalog-seed.psv
 → React recarga catálogo y muestra el recurso desde public/images/products
```

**Nota:** si `imageUrl` ya tiene valor, editar el archivo PSV por sí solo no cambia la ruta en la base existente: actualizarla desde administración o mediante migración explícita.
