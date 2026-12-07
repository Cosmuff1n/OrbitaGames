# Órbita Games — Interfaz y catálogo multimedia

> **Versión:** 2.1 · **Fecha:** 1 de diciembre de 2026 · **Origen:** documentación maestra Órbita Games V2.1.
> React, identidad visual, componentes, imágenes y semillas del catálogo.
> Se conserva la numeración de los capítulos originales para facilitar su trazabilidad.

[Índice general](../README.md)

---

# 7. Frontend React: conservación e integración

## 7.1 Organización y componentes de la V2

```text
frontend/
├── public/images/products/        # SVG provisionales y futuras carátulas JPG/PNG
├── src/
│   ├── app/routes.jsx             # React Router
│   ├── pages/                    # Catálogo, detalle, carrito y panel admin
│   ├── components/
│   │   ├── ProductCard.jsx
│   │   └── ProductImage.jsx       # Componente compartido con imagen fallback
│   ├── context/AppContext.jsx
│   ├── data/                     # Helpers de presentación; no seeds comerciales
│   └── anime-adaptacion.css      # Hoja de estilos personalizada
└── package.json
```

Las pruebas frontend permanecen **junto a su código** (`*.test.jsx`, `*.test.js`), sin concentrarlas en un directorio `tests/`. Se conservan React Router, React-Bootstrap, Axios, el diseño y los estilos previos.

## 7.2 Responsabilidades de React

- Navegación, filtros, formularios, estado visual, carrito, mensajes, autenticación visual y formateo CLP.
- Mostrar `product.imageUrl` a través de `ProductImage` en `ProductCard`, detalle, carrito y vistas administrativas; mostrar `/images/products/placeholder.svg` cuando falte la ruta o falle la carga.
- Editar la ruta de imagen desde administración, enviándola a Catalog vía BFF, sin insertar datos comerciales paralelos en seeds de React.
- Calcular un subtotal de presentación, nunca el precio autorizado de la transacción.
- Guardar imágenes bajo `public/images/products/`; las rutas `/images/products/archivo.svg` son absolutas respecto del origen que sirve React, **no respecto del servicio Catalog**.

## 7.3 Responsabilidades exclusivas del backend

- Catálogo comercial, descripción, precios, descuentos, nivel de precio, stock disponible y ruta `imageUrl`.
- Autorización efectiva, reserva, expiración, compras, idempotencia, integridad y persistencia.
- Decidir qué `memberSub` corresponde a una operación autenticada.

## 7.4 Flujo de datos de catálogo y administración

| Acción | Flujo |
|---|---|
| Ver productos | React → Axios → BFF → Catalog → JSON (`ProductDto`) → React. |
| Ver imagen | `ProductImage` carga desde `/images/products/...`; el BFF no sirve binarios. |
| Cambiar imagen desde administración | Formulario `imageUrl` → Axios → BFF → Catalog → SQLite. |
| Añadir al carrito como invitado | Estado de React; no bloquea existencias. |
| Añadir al carrito como miembro | React solicita reserva al BFF; Catalog descuenta temporalmente cantidades. |
| Pagar | React → BFF → Orders → Catalog para claim/confirmación/compensación. |
| Administrar usuarios | React → BFF → Users, con autorización administrativa. |

## 7.5 Estilos, identidad y logo

Se conserva la identidad visual de la tienda. **No sobrescribir** `src/anime-adaptacion.css` si contiene cambios locales: el parche de imágenes compatible con CSS personalizado añade únicamente selectores `.product-cover-image`, `.product-detail-cover` y `.product-thumb` que falten, con respaldo. No se requiere modificar la tipografía, el layout ni el logo para introducir imágenes.

El diseño de un eventual logo nuevo por una artista colaboradora sigue siendo **opcional** y ajeno a la integración del catálogo.

---

# 22. Imágenes de productos y semillas del catálogo

## 22.1 Dónde se encuentra cada responsabilidad

| Elemento | Ubicación | Función |
|---|---|---|
| `imageUrl` | `ProductEntity` y `ProductDto` de Catalog | Referencia visual que pertenece al registro comercial. |
| Catálogo inicial | `backend/catalog-service/src/main/resources/catalog-seed.psv` | Seed autoritativa que usa `CatalogSeedData`. |
| Copia PSV de apoyo | `backend/catalog-seed.psv` | Referencia replicada; para ejecución, comprobar la ruta de recursos. |
| Archivos gráficos | `frontend/public/images/products/` | SVG temporales o futuras imágenes JPG/PNG. |
| Render y fallback | `frontend/src/components/ProductImage.jsx` | Muestra imagen y reemplaza errores por placeholder. |
| Presentación | `ProductCard.jsx`, `ProductDetail.jsx`, `Cart.jsx`, `AdminProducts.jsx` | Reutilizan `ProductImage`, adaptando tamaño/contexto. |
| Estilos | `frontend/src/anime-adaptacion.css` | Nuevos selectores sin sustituir personalizaciones previas. |

No se guardan imágenes binarios/BLOB en SQLite. La ruta debe coincidir con un archivo servido en la publicación de React (por ejemplo `/images/products/persona-5-royal.svg`). Si el frontend y el BFF tienen orígenes diferentes, mantener la ruta relativa al **origen de React** o utilizar una URL absoluta bien configurada, no prefijar automáticamente el host del BFF.

## 22.2 Formato real de las seeds

```psv
# name|description|category|tier|discount|featured|imageUrl|units
Persona 5 Royal|Protagonizado por el sujeto que se parece a Charlie|RPG|MEDIUM|5|true|/images/products/persona-5-royal.svg|5
```

La columna histórica `units` significa **cantidad inicial**, no filas individuales de `ProductUnitEntity`. La V2 inserta `availableStock` con esa cantidad. El SKU es asignado por el cargador (`OG-...`), no una columna del archivo PSV. La descripción se conserva como texto exacto de la semilla, sin punto final.

La seed multimedia contempla **12 videojuegos** e incluye archivos SVG provisionales de esos productos y un `placeholder.svg` adicional (13 recursos). Los SVG no son portadas oficiales. Pueden sustituirse por archivos JPG/PNG con rutas correspondientes.

## 22.3 Base nueva y base existente

**Base nueva:** `CatalogSeedData` crea niveles iniciales si faltan, categorías y productos semilla; `imageUrl` se incorpora en cada nuevo producto. La ausencia de un archivo de imagen afecta la visualización, no la fila del producto.

**Base ya poblada:** el cargador compara por nombre sin distinguir mayúsculas y **solo completa `imageUrl` vacío o nulo** para productos correspondientes. Respecto de Persona 5 Royal, cambia la descripción únicamente si todavía vale exactamente `RPG de aventuras urbanas por turnos.`; si un administrador ya cambió el texto, se conserva. No reescribe otros campos ni incorpora automáticamente productos nuevos mientras el catálogo no esté vacío.

**Ruta ya definida:** si se edita el PSV después de importar, **no se sobreescribe** `imageUrl` existente. Cambiarla en administración o ejecutar una migración consciente. No borrar SQLite para forzar un cambio visual.

## 22.4 Cómo añadir una portada real

1. Colocar la imagen elegida en `frontend/public/images/products/` (por ejemplo `persona-5-royal.jpg`).
2. Editar el producto desde el panel administrativo con `imageUrl = /images/products/persona-5-royal.jpg`.
3. Verificar que React sirva el archivo directamente en esa ruta y que `ProductImage` lo muestre en tarjetas y detalle.
4. Si será una instalación **nueva**, modificar también el `catalog-seed.psv` del classpath para que las próximas bases arranquen con esa ruta. Una base existente requiere actualización explícita.
5. Confirmar permisos de uso de las imágenes antes de publicarlas.

## 22.5 Compatibilidad con CSS personalizado

El primer instalador del parche de imágenes rechazaba `anime-adaptacion.css` cuando se había modificado respecto de la base V2: fue una **protección contra sobrescritura**, no un fallo del archivo del usuario. La variante `ORBITA_GAMES_PARCHE_IMAGENES_PERSONA5_V2_CSS_PERSONALIZADO.zip` mantiene el contenido CSS local y agrega únicamente `.product-cover-image`, `.product-detail-cover` y `.product-thumb` ausentes. Conserva las comprobaciones de integridad del resto de archivos y crea respaldo antes de modificar.

El documento describe el **resultado previsto del parche corregido**. No confirma por sí solo que el instalador ya se haya aplicado exitosamente en la máquina local.
