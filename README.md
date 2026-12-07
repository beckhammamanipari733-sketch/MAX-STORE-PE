# MAX-STORE PE

## Sistema web de gestión comercial

### Universidad Nacional del Altiplano - Puno
Facultad de Ingeniería Estadística e Informática

- Curso: Ingeniería de Software I
- Docente: Ing. López Cueva Milton Antonio
- Año: 2026

## Integrantes

- Chura Chambilla Raúl Cristian
- Castillo Quilca Alex Angel
- Mamani Pari Beckham Mark Antony
- Arias Ramírez Alex

## Descripción

Sistema web orientado a la gestión comercial de una empresa importadora, diseñado para centralizar las ventas, inventario, clientes, compras y pedidos.

## Funcionalidades

- Gestión de usuarios, roles y permisos.
- Punto de venta POS.
- Gestión de productos y categorías.
- Control de inventario y Kardex.
- Gestión de clientes y proveedores.
- Compras y precios mayoristas.
- Apertura y cierre de caja.
- Cotizaciones y devoluciones.
- Catálogo público y pedidos por WhatsApp.
- Reportes e inteligencia comercial.
- Importación de productos desde Excel.
- Auditoría de operaciones.

## Tecnologías utilizadas

- Java 21
- Spring Boot
- Spring Security
- Spring Data JPA
- MariaDB
- Thymeleaf
- HTML5, CSS3 y JavaScript
- Maven

## Ejecución local

1. Instalar Java 21 y Maven.
2. Configurar MariaDB y la base de datos max_store_pe.
3. Configurar la variable de entorno DB_PASSWORD.
4. Ejecutar: mvn spring-boot:run
5. Abrir http://localhost:8080

## Consideraciones

Los comprobantes son internos y no tienen validez tributaria.
La integración oficial con RENIEC y SUNAT queda como mejora futura.

Proyecto académico desarrollado para Ingeniería de Software I.
