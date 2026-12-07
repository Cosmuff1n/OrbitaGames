# Órbita Games — Contratos REST y endpoints

> **Versión:** 2.1 · **Fecha:** 1 de diciembre de 2026 · **Origen:** documentación maestra Órbita Games V2.1.
> Rutas, responsabilidades de DTO, ejemplos JSON y gestión de errores.
> Se conserva la numeración de los capítulos originales para facilitar su trazabilidad.

[Índice general](../README.md)

---

# Contratos REST, DTO y errores

# 1. Fronteras de transporte — versión simplificada

```text
React (JSON)
  → BFF Controller + JWT/RBAC
  → Client / ClientImpl (RestClient, JSON)
  → Controller del MS (@Valid DTO propio)
  → Service → ServiceImpl → Repository → SQLite
```

**BFF sin DTO duplicados.** Consultas/CRUD sencillos usan cuerpos JSON. Para crear reservas y checkout autenticados, `TrustedPayloadAdapter` reconstruye el JSON con campos permitidos, valida estructura básica y añade `memberSub` desde un JWT ya validado; en checkout de invitado usa `null`. Se evita aceptar IDs de otros usuarios enviados por React.

En Catalog y Users, `ProductDto`, `CategoryDto`, `PriceTierDto` y `UserProfileDto` se reutilizan cuando lectura y escritura representan el mismo recurso. No hay `ProductRequest`, `CategoryRequest`, `PriceTierRequest`, `ProfileRequest` ni `AdminProfileRequest` separados.

Los Requests de operación —`StockAdjustmentRequest`, `ReservationRequest`, `ReservationQuantityRequest`, `ClaimRequest`, `CheckoutRequest`— **sí se conservan** cuando expresan un comando distinto del CRUD. Los tipos auxiliares de línea pueden definirse como `record` anidados dentro de esos contratos; **no crean dependencias Java entre microservicios**.

# 2. Rutas relevantes del BFF

| HTTP | Ruta | Acceso | Función |
|---|---|---|---|
| GET | `/api/products` y `/api/products/{productId}` | Público | Listado/detalle con `imageUrl`, precio y stock. |
| GET | `/api/categories`, `/api/price-tiers` | Público | Categorías y precios configurados. |
| POST | `/api/orders/guest` | Público | Checkout invitado sin reserva. |
| POST | `/api/orders` | MEMBER/ADMIN | Checkout con identidad validada. |
| GET | `/api/orders/mine` | MEMBER/ADMIN | Pedidos propios. |
| POST | `/api/reservations` | MEMBER/ADMIN | Reserva por cantidad. |
| DELETE | `/api/reservations/{reservationId}` | Propietario/ADMIN | Liberar reserva. |
| POST | `/api/admin/products` | ADMIN | Crear producto con referencia `imageUrl`. |
| PUT | `/api/admin/products/{productId}` | ADMIN | Actualizar producto/imagen. |
| POST | `/api/admin/products/{productId}/stock` | ADMIN | Ajustar cantidad disponible. |
| PUT | `/api/admin/price-tiers/{tierCode}` | ADMIN | Modificar LOW/MEDIUM/HIGH. |

Consultar los Controllers para otras rutas exactas; no asumir que un endpoint propuesto ya está probado.

# 3. Producto: JSON ilustrativo compatible con React

```json
{
  "id": 5,
  "sku": "OG-0005",
  "name": "Persona 5 Royal",
  "description": "Protagonizado por el sujeto que se parece a Charlie",
  "category": "RPG",
  "priceTier": "MEDIUM",
  "price": 50000,
  "stock": 5,
  "discount": 5,
  "featured": true,
  "imageUrl": "/images/products/persona-5-royal.svg"
}
```

Es un **ejemplo basado en la semilla**, no una lectura demostrada de una base SQLite en ejecución. El campo `imageUrl` sustituye a `icon`. El precio se obtiene del nivel y no debe fijarse en React. La descripción se conserva exactamente como en la seed del parche (sin punto final).

# 4. Reserva y ajuste de stock

```json
{
  "reservationId": "identificador-ejemplo",
  "productId": 5,
  "quantity": 2,
  "status": "ACTIVE",
  "expiresAt": "2026-12-01T22:00:30Z"
}
```

No existe `unitId`. Para ajuste administrativo se envía un comando como `{ "delta": -2 }` mediante `StockAdjustmentRequest`, con la validación de negocio en Catalog. Para operaciones Claim, Catalog procesa listas `ClaimRequest.ClaimLine` y devuelve `ClaimDto.ClaimedLine` como tipos anidados.

# 5 Errores

Catalog/Orders/Users usan sus manejadores de excepciones; el BFF simplificado utiliza `GlobalExceptionHandler` para devolver JSON sin un `ApiError` Java propio. Mantener códigos HTTP útiles: `400` petición inválida, `401` credenciales, `403` permisos/propiedad, `404` recurso ausente, `409` stock o idempotencia y `503` fallo del servicio remoto, cuando proceda. Nunca transmitir secretos, IPs internas ni trazas.

# 6 Compatibilidad y validación

Conservar la forma JSON que consume React al reducir archivos DTO. DTO unificados o anidados no justifican cambiar innecesariamente la API pública. Validar en ServiceImpl aunque React/BFF ya hayan validado. Un administrador puede editar `imageUrl`, pero ello no obliga a alojar la imagen dentro de la API: es una referencia a un recurso del frontend.
