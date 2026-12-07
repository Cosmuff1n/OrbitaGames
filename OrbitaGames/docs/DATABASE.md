# Órbita Games — Persistencia y modelo de datos

> **Versión:** 2.1 · **Fecha:** 1 de diciembre de 2026 · **Origen:** documentación maestra Órbita Games V2.1.
> SQLite por microservicio, entidades, consistencia, stock por cantidades y evolución.
> Se conserva la numeración de los capítulos originales para facilitar su trazabilidad.

[Índice general](../README.md)

---

# 9. Modelo de dominio y persistencia SQLite

## 9.1 Distribución por propietario

| Servicio | Entidad | Responsabilidad |
|---|---|---|
| Catalog | `ProductEntity` | Producto, SKU, nombre, descripción, categoría, nivel, descuento, `availableStock`, `imageUrl`. |
| Catalog | `CategoryEntity` | Clasificación comercial. |
| Catalog | `PriceTierEntity` | Importes globales editables. |
| Catalog | `StockReservationEntity` | Producto, **cantidad**, miembro, estado, expiración y vínculo de operación. |
| Catalog | `InventoryOperationEntity` | Operación Claim e idempotencia/reconciliación de stock. |
| Orders | `OrderEntity` | Pedido, estado técnico/comercial, comprador, total e idempotencia. |
| Orders | `OrderItemEntity` | Producto, cantidad y snapshots de importe/nombre. |
| Users | `UserProfileEntity` | Perfil asociado al `sub` de Cognito, sin contraseñas. |

El BFF no tiene entidades de dominio, repositorios ni base SQLite.

## 9.2 Inventario por cantidades (decisión de V2)

**Se descartó la entidad `ProductUnitEntity`**. Cada videojuego es un producto comercial y sus unidades idénticas se representan con `ProductEntity.availableStock`.

```text
ProductEntity (SKU único)
  ├── id / sku / name / description
  ├── category / priceTier / discount / featured / active
  ├── availableStock     (entero >= 0, unidades libres)
  └── imageUrl           (ruta/URL de la carátula; nullable al migrar)

StockReservationEntity
  ├── id / product / quantity
  ├── memberSub / operationId
  ├── status / createdAt / expiresAt
  └── snapshots útiles para confirmación
```

**Ejemplo:** si un producto tiene `availableStock = 3` y un miembro reserva `quantity = 2`, quedan `1` disponible; el backend almacena la reserva de 2 unidades, no dos registros de copias físicas. Confirmarla **no debe descontar nuevamente** esas 2 unidades. Si expira sin estar en `PROCESSING`, se restituyen exactamente una vez.

La reserva y la operación Claim tienen sus propios estados; no existen estados individuales `RESERVADO`/`VENDIDO` por copia. El stock agregado debe actualizarse mediante sentencias condicionales atómicas y transacciones locales. `StockAdjustmentRequest` sirve al ajuste administrativo sin permitir valores que produzcan stock negativo.

## 9.3 Pedidos y perfiles

`OrderEntity` conserva identificador, referencia, estados, fechas, contacto, `memberSub` cuando procede, total e idempotencia. Cada `OrderItemEntity` conserva `productId`, `quantity`, nombre e importes **snapshot**, independientes de futuras modificaciones del catálogo.

La base `users.db` guarda perfiles; la identidad y las contraseñas están gestionadas por Cognito.

## 9.4 Restricciones, índices y consistencia

- `sku`, códigos de nivel, nombres de categorías e identificadores idempotentes únicos según ámbito.
- Índices útiles por producto, estado de reserva, `expiresAt` y operación.
- No escribir una misma base SQLite desde microservicios distintos ni usar FK entre tres archivos diferentes.
- Validar datos en ServiceImpl, aplicar transacciones JPA locales y controlar las carreras de stock con actualizaciones SQL condicionales.
- No suponer que un simple `SELECT` seguido de `save` impide ventas concurrentes.

## 9.5 Persistencia inicial y evolución del esquema

`CatalogSeedData` prepara `LOW`, `MEDIUM` y `HIGH` con valores configurables y lee `backend/catalog-service/src/main/resources/catalog-seed.psv`. La carga de nuevos productos se efectúa **solo si el catálogo está vacío**. En la variante del parche multimedia, para una base existente completa exclusivamente `imageUrl` faltantes y actualiza la descripción de Persona 5 Royal solo si coincide exactamente con la descripción original; no reemplaza nombres, precios, descuentos ni stock ya editados.

`ProductEntity.imageUrl` queda **nullable** para permitir incorporar la columna a registros ya existentes con Hibernate `ddl-auto=update`. En un entorno productivo se deberá planificar migración y copia de respaldo explícitas. Nunca borrar `catalog.db` para instalar carátulas.
