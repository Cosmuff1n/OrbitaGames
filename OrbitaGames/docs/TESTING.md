# Órbita Games — Pruebas y verificación

> **Versión:** 2.1 · **Fecha:** 1 de diciembre de 2026 · **Origen:** documentación maestra Órbita Games V2.1.
> Plan de pruebas, evidencia, rúbrica y límites de verificación.
> Se conserva la numeración de los capítulos originales para facilitar su trazabilidad.

[Índice general](../README.md)

---

# 19. Pruebas y evidencias: fase final

La evaluación requiere al menos **20 pruebas unitarias funcionales de Jest** para React; deben estar junto a sus componentes o lógica de producción. Backend utiliza `src/test/java`. Mantener también pruebas manuales/integradas sobre permisos, cantidades, expiraciones, Saga y catálogo multimedia.

**Pruebas específicas añadidas por el cambio de imágenes:** `ProductCard` renderiza correctamente `ProductImage`, se muestra el fallback cuando la imagen falla, el detalle y el carrito usan `imageUrl`, el formulario admin edita la ruta, las semillas no destruyen cambios preexistentes y el producto Persona 5 Royal muestra su texto exacto cuando procede.

**Importante:** los paquetes de parches documentan comprobaciones aisladas, pero **no consta** una ejecución completa y exitosa de los cuatro módulos con Gradle y las pruebas React en el equipo del usuario. No declarar compilación, cobertura, endpoints operativos ni despliegue como verificados sin resultados reales.

---

# 20. Cobertura de la evaluación

## 20.1 Exigencias técnicas principales

La pauta de Fullstack II requiere: React, React Router, React-Bootstrap, Axios, estados y validaciones de formulario; Spring Boot, Lombok, Spring Data JPA, SQLite y CRUD REST; seguridad/autorización; Git/GitHub y una suite mínima de 20 tests Jest. La especificación oficial indica Maven: ver el riesgo descrito en §5.1.

## 20.2 Distribución de la evaluación

| Entregable / instancia | Peso |
|---|---:|
| Código y repositorios | 40 % |
| Informe técnico | 27 % |
| Defensa y demostración práctica | 33 % |

## 20.3 Evidencias previstas

- **Código:** ZIP frontend y ZIP backend sin carpetas de dependencias ni artefactos pesados innecesarios; repositorios auditables.
- **Informe técnico PDF:** interfaz y React-Bootstrap, validaciones de formularios, Git/ramas, arquitectura Spring Boot, JPA, Lombok y SQLite, integraciones, decisiones y capturas reales.
- **Defensa:** navegación con React Router, estados, responsividad, CRUD completo desde React, peticiones Axios observables en Network, persistencia SQLite, permisos Cognito y ejecución en vivo de mínimo 20 tests Jest.
- **Flujos propios del proyecto:** exhibir la última unidad, diferencia CUSTOMER/MEMBER, vencimiento de 30 segundos y resultado coherente tras fallo/reintento, sin desplazar los criterios oficiales de la evaluación.

**Nota:** la presente versión es un **documento maestro de planificación**, no reemplaza el informe final con evidencias ni certifica cumplimiento de la rúbrica.
