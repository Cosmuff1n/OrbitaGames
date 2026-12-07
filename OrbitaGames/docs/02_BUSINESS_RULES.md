# Órbita Games — Reglas de negocio

> **Versión:** 2.1 · **Fecha:** 1 de diciembre de 2026 · **Origen:** documentación maestra Órbita Games V2.1.
> Niveles de precio, reservas, concurrencia, compras, estados y compensaciones.
> Se conserva la numeración de los capítulos originales para facilitar su trazabilidad.

[Índice general](../README.md)

---

# 10. Precios, descuentos y datos configurables

## 10.1 Modelo de niveles de precio

Cada `ProductEntity` referencia **un** `PriceTierEntity` cuyo código es `LOW`, `MEDIUM` o `HIGH`. Los importes son configurables y modificables desde el panel de administración a través del BFF.

| Código | Valor inicial propuesto para desarrollo |
|---|---:|
| `LOW` | $30.000 CLP |
| `MEDIUM` | $50.000 CLP |
| `HIGH` | $70.000 CLP |

Estos importes son **datos semilla configurables**, no constantes incrustadas en componentes ni en condiciones Java. El propósito es modificar un valor central y actualizar todos los productos vinculados.

## 10.2 Responsabilidades de cálculo

- Catalog obtiene `basePrice` desde `PriceTierEntity`.
- El backend valida descuentos y calcula el importe final en CLP con una regla de redondeo documentada.
- El DTO de producto devuelve `price` para mantener compatibilidad con React y puede informar `priceTier` y `discount`.
- Orders **revalida** precios y descuentos al confirmar; nunca confía en el total enviado por React.
- Orders guarda *snapshots* de los importes aceptados.

## 10.3 Política de configuración transversal

| Dato | Fuente de configuración |
|---|---|
| Importes LOW/MEDIUM/HIGH | `catalog.db` + endpoint administrativo. |
| Descuentos de productos | `catalog.db`. |
| Duración de reserva | `application.properties` / variable de entorno. |
| URL BFF | Configuración de build del frontend. |
| URLs de microservicios | Variables de entorno internas del BFF/Clients. |
| Emisor y App Client Cognito | Variables de entorno y configuración de OAuth2. |
| Contraseñas/secrets técnicos | Configuración privada del despliegue, nunca Git. |
| Puertos y volúmenes | Docker Compose / variables operativas. |

Ejemplo de parámetro de reserva:

```properties
inventory.reservation.duration-seconds=${RESERVATION_DURATION_SECONDS:30}
```

---

# 12. Reservas, stock y concurrencia

## 12.1 Prioridad por reserva de cantidades

- CUSTOMER: carrito local, sin reserva; la compra debe reclamar existencias en checkout.
- MEMBER y ADMIN: pueden reservar una **cantidad** disponible para un producto. El BFF obtiene el `memberSub` del JWT, no de React.
- Duración inicial: **30 segundos**, configurable en `inventory.reservation.duration-seconds` / `RESERVATION_DURATION_SECONDS`.
- Reservar resta cantidad del stock libre en la transacción local de Catalog.
- Actualizar, liberar o vencer una reserva debe ajustar cantidades correctamente, sin doble restitución.
- Confirmar una reserva ya descontada no vuelve a restarla; la marca `PROCESSING` evita liberarla durante una confirmación.

## 12.2 Ciclo de vida de reserva y Claim

```text
STOCK DISPONIBLE --reserve(quantity)--> STOCK LIBRE DISMINUYE
                      │
                      ▼
                 RESERVA ACTIVE
                   │        │
              vencimiento   │ iniciar compra
              o liberación  ▼
                   │     PROCESSING
                   ▼        │
           EXPIRED/RELEASED ├── confirmar --> CONFIRMED (stock vendido)
                   │        └── compensar --> restituir cantidad
                   ▼
           RESTAURAR STOCK
```

Las denominaciones exactas de estado se toman de `ReservationStatus` y de los tipos de operación implementados. El diagrama explica el efecto sobre cantidades; no representa entidades de copias individuales.

## 12.3 Expiración verificable por servidor

El servidor fija `expiresAt`, lo almacena y lo valida. El contador React es informativo. `InventoryServiceImpl` contempla vencimientos en las operaciones y cuenta con barrido programado; una reserva en `PROCESSING` no se libera únicamente por vencer el reloj.

## 12.4 Operación atómica y última unidad

Catalog realiza disminuciones condicionadas (`UPDATE ... SET available_stock = available_stock - quantity WHERE ... available_stock >= quantity`) o mecanismo equivalente dentro de SQLite/JPA, comprobando las filas afectadas. Ante dos clientes que piden la última unidad, solo uno debe obtenerla; el otro recibe un conflicto de disponibilidad. Compensaciones y expiraciones deben ser idempotentes.

---

# 13. Compras, transacciones y compensaciones

## 13.1 Principio transaccional

Dentro de una única base SQLite, `@Transactional` permite confirmar o revertir cambios locales. **No** existe un rollback automático sobre una base SQLite de otro servicio después de una petición HTTP ya confirmada.

Por ello, `orders-service` orquestará una **Saga sencilla por HTTP**: pasos persistidos, confirmaciones, compensaciones y recuperación de estados inciertos.

## 13.2 Estados propuestos del pedido

| Estado | Significado |
|---|---|
| `PENDING` | Solicitud registrada y validación iniciada. |
| `PROCESSING` | Unidades aseguradas; confirmación en curso. |
| `CONFIRMED` | Operación completada y unidades vendidas. |
| `REJECTED` | Compra simulada rechazada sin venta definitiva. |
| `CANCELLED` | Operación cancelada y compensada correctamente. |
| `RECONCILIATION_REQUIRED` | Resultado remoto incierto que debe comprobarse/recuperarse. |

Estos nombres son **propuesta de estados internos**, no evidencia de una API construida. El frontend puede continuar presentando resultados de pago `pagado`/`rechazado` mediante adaptadores.

## 13.3 Compra de MEMBER

1. React muestra un carrito cuyos productos tienen reservas válidas pertenecientes al miembro.
2. React solicita checkout a BFF. El BFF autentica y autoriza.
3. Orders recibe una clave de idempotencia y crea/recupera `OrderEntity` en estado `PENDING`.
4. Orders llama por `CatalogClient` a una operación para **iniciar confirmación** de las reservas, validando expiración, propiedad y vigencia.
5. Catalog marca las reservas/unidades como `PROCESSING` dentro de su transacción.
6. Orders calcula/registra importes finales que Catalog confirmó; realiza simulación de resultado.
7. **Éxito:** Orders solicita a Catalog confirmar venta; al verificar la confirmación, persiste `CONFIRMED` y sus snapshots.
8. **Rechazo/fallo conocido:** Orders pide la compensación/liberación; registra `REJECTED` o `CANCELLED` tras confirmar la compensación.
9. **Respuesta perdida o estado desconocido:** Orders conserva `RECONCILIATION_REQUIRED`, consulta estado remoto y reintenta idempotentemente; no declara éxito ni libera indiscriminadamente.
10. BFF devuelve un resultado claro; React actualiza carrito y vista de resultado.

## 13.4 Compra de CUSTOMER

1. React compone un carrito sin reservas exclusivas.
2. En checkout, el invitado aporta los datos necesarios; el BFF aplica validaciones y defensas de abuso.
3. Orders crea o recupera pedido usando la clave idempotente.
4. Catalog reclama las unidades **atómicamente en ese instante**; si no hay stock suficiente, no confirma una compra parcial.
5. Se ejecuta el resultado simulado y la confirmación/compensación correspondiente.
6. No se publica un historial de pedidos para el invitado.

**Importante:** si un MEMBER reserva la última unidad antes de que el invitado la reclame, el invitado ya no podrá comprarla. Si el invitado la vendió primero, esa venta se respeta.

## 13.5 Idempotencia y recuperación

- Cada petición de compra lleva `idempotencyKey` estable, generado una vez por intención de compra y reutilizado en reintentos.
- Orders conserva una restricción única sobre esa clave por ámbito adecuado, junto con el estado/resultados.
- Catalog debe admitir comandos idempotentes de asegurar, confirmar, liberar y consultar estado.
- Cada paso remoto tiene un identificador correlacionable (`orderId` o `operationId`) y registro persistente del último estado conocido.
- Los reintentos no deben disminuir dos veces el stock ni vender dos veces la unidad.
- Cuando una respuesta HTTP se pierde, **no se supone que falló la operación remota**: primero se consulta su resultado.

## 13.6 Garantías y límites

La Saga **no proporciona atomicidad instantánea global de bases diferentes**. Puede existir un estado transitorio pendiente mientras se reconcilian fallos. La garantía buscada es consistencia final, operaciones repetibles sin duplicación y decisiones controladas, no la ilusión de una transacción SQL distribuida automática.

Para esta evaluación no se incorpora infraestructura de colas/eventos. Se usa coordinación síncrona con RestClient y estados durables, con un mecanismo de recuperación que se implementará y validará.
