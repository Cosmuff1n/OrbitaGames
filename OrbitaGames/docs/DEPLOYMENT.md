# Órbita Games — Despliegue y operación

> **Versión:** 2.1 · **Fecha:** 1 de diciembre de 2026 · **Origen:** documentación maestra Órbita Games V2.1.
> EC2, Docker Compose, Caddy, persistencia, versiones y diagnóstico.
> Se conserva la numeración de los capítulos originales para facilitar su trazabilidad.

[Índice general](../README.md)

---

# 16. Infraestructura y despliegue

## 16.1 Topología de producción acordada

```text
Internet
   │ HTTPS
   ▼
AWS EC2 — ÓRBITA GAMES
   │
   ▼
Caddy (proxy inverso / certificados TLS)
   │
   ├── [sitio React, si se decide servirlo aquí]
   │
   └── orbita-games-bff  (única API de negocio pública)
            │  Red Docker privada
            ├── catalog-service ── volumen catalog.db
            ├── orders-service  ── volumen orders.db
            └── users-service   ── volumen users.db
```

Se utilizarán **Docker**, **Docker Compose**, **Caddy** y una instancia EC2 **exclusiva del proyecto**, independiente de otras aplicaciones. Ningún puerto de servicio interno debe exponerse públicamente mediante mapeos inseguros.

## 16.2 Persistencia y copias de respaldo

Cada archivo SQLite reside en un volumen o bind mount persistente sobre almacenamiento de la instancia. Se hará copia de seguridad coherente con SQLite; **copiar archivos en caliente sin un método de backup consistente puede producir respaldos incompletos**, especialmente si está activo WAL. Se documentará la restauración antes de considerar finalizado el despliegue.

## 16.3 Publicación de React

**Por concretar durante implementación:** mantener el alojamiento web del frontend o publicar el `dist/` mediante Caddy en la nueva EC2. En ambos casos, React llamará exclusivamente a la URL pública del BFF y se configurarán correctamente los redirect URI de Cognito, HTTPS, CORS y políticas de seguridad.

## 16.4 Límites de infraestructura

- Cuatro procesos Java más proxy pueden superar la memoria de instancias pequeñas; dimensionar y medir.
- SQLite es apropiado para el alcance local de cada microservicio, pero no debe compartir su archivo entre múltiples instancias escritoras de manera ingenua.
- EC2 requiere reglas de firewall/security group limitadas a lo necesario.
- Las variables sensibles viven fuera de Git y se documentan por nombre, no por valor real.
- Docker Compose debe definir red, health checks razonables, reinicios y rutas de volumen.

---

# 23. Versiones de código y verificación pendiente

## 23.1 Base y secuencia de parches documentadas

1. Base fullstack V2: `ORBITA_GAMES_FULLSTACK_V2_RECONSTRUIDO.zip` (o backend V2 equivalente).
2. Unificación de DTO CRUD: `ORBITA_GAMES_PARCHE_DTO_UNIFICADOS_V2_FACIL_SEGURO.zip`.
3. Limpieza de DTO de Catalog, Orders, Users y BFF: `ORBITA_GAMES_PARCHE_LIMPIEZA_DTO_TODOS_MS_V2.zip`.
4. Soporte de imágenes + seed especial de Persona 5 Royal: `ORBITA_GAMES_PARCHE_IMAGENES_PERSONA5_V2_CSS_PERSONALIZADO.zip`.

Los instaladores emplean comprobaciones de contenido y respaldos. No mezclar sus archivos con revisiones distintas sin revisar los diffs. Si falla una comprobación, detenerse y preservar los cambios del proyecto; no forzar su reemplazo.

## 23.2 Herramientas y validación

La configuración base V2 especifica **Java 26**, **Spring Boot 4.0.9**, Gradle y SQLite por servicio. En el frontend se usa React 19, Vite, Axios, React Router y Jest.

```powershell
# Desde la carpeta backend del proyecto
.\gradlew.bat clean build
# Comprobación acotada de Catalog
.\gradlew.bat :catalog-service:compileJava

# Desde la carpeta frontend del proyecto
npm run build
npm test -- --watch=false
```

**Estado de evidencias:** se inspeccionaron los archivos suministrados de V2 y los manifiestos/cambios de los parches para actualizar esta documentación. No se ha certificado que la copia local del usuario tenga instalados todos los cambios, ni se ha realizado una ejecución end-to-end en su máquina. La documentación es una guía de arquitectura y del código objetivo; pruebas, capturas y resultados se agregan solo cuando existan.
