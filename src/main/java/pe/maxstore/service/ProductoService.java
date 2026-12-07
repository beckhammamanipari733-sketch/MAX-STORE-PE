
package pe.maxstore.service;

import pe.maxstore.model.Producto;
import pe.maxstore.model.Categoria;
import pe.maxstore.repository.ProductoRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class ProductoService {

    private static final Logger logger =
            LoggerFactory.getLogger(ProductoService.class);

    private final ProductoRepository productoRepository;
    private final CategoriaService categoriaService;
    private final ImagenService imagenService;

    public ProductoService(
            ProductoRepository productoRepository,
            CategoriaService categoriaService,
            ImagenService imagenService) {

        this.productoRepository = productoRepository;
        this.categoriaService = categoriaService;
        this.imagenService = imagenService;
    }

    /* =====================================
       CONSULTAS GENERALES
       ===================================== */

    public List<Producto> listarTodos() {

        return productoRepository.findAll();
    }

    public List<Producto> listarActivos() {

        return productoRepository.findByActivoTrue();
    }

    public Producto buscarPorId(Integer idProducto) {

        return productoRepository.findById(idProducto)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Producto no encontrado"
                ));
    }

    public Producto buscarPorIdConCategoria(Integer idProducto) {

        return productoRepository.buscarConCategoria(idProducto)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Producto no encontrado"
                ));
    }

    public Producto buscarPorCodigo(String codigo) {

        return productoRepository.findByCodigo(codigo)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Código de producto no encontrado"
                ));
    }

    public List<Producto> buscarPorNombre(String nombre) {

        if (nombre == null || nombre.isBlank()) {

            return listarActivos();
        }

        return productoRepository
                .findByNombreContainingIgnoreCaseAndActivoTrue(
                        nombre.trim()
                );
    }

    public List<Producto> listarPorCategoria(Integer idCategoria) {

        return productoRepository
                .findByCategoria_IdCategoriaAndActivoTrue(
                        idCategoria
                );
    }

    public List<Producto> listarStockBajo() {

        return productoRepository.findProductosConStockBajo();
    }

    /* =====================================
       BUSQUEDA Y PAGINACION
       ===================================== */

    public Page<Producto> buscarProductos(
            String busqueda,
            Integer idCategoria,
            Boolean activo,
            int pagina,
            int tamanio) {

        String texto = limpiarTexto(busqueda);

        if (texto != null && texto.length() > 150) {

            throw new IllegalArgumentException(
                    "La búsqueda es demasiado larga"
            );
        }

        pagina = Math.max(0, pagina);

        tamanio = Math.max(1, Math.min(tamanio, 100));

        Pageable pageable = PageRequest.of(
                pagina,
                tamanio,
                Sort.by(
                        Sort.Order.asc("nombre"),
                        Sort.Order.asc("idProducto")
                )
        );

        return productoRepository.buscarProductos(
                texto,
                idCategoria,
                activo,
                pageable
        );
    }

    /* =====================================
       INDICADORES
       ===================================== */

    public Map<String, Long> obtenerIndicadores() {

        Map<String, Long> indicadores =
                new LinkedHashMap<>();

        indicadores.put(
                "totalProductos",
                productoRepository.count()
        );

        indicadores.put(
                "productosActivos",
                productoRepository.countByActivoTrue()
        );

        indicadores.put(
                "productosInactivos",
                productoRepository.countByActivoFalse()
        );

        indicadores.put(
                "productosStockBajo",
                productoRepository.contarProductosConStockBajo()
        );

        indicadores.put(
                "productosSinStock",
                productoRepository.contarProductosSinStock()
        );

        return indicadores;
    }

    /* =====================================
       REGISTRAR PRODUCTO SIN IMAGEN
       COMPATIBILIDAD CON CODIGO ANTERIOR
       ===================================== */

    @Transactional
    public Producto registrar(
            Producto datos,
            Integer idCategoria) {

        return registrar(
                datos,
                idCategoria,
                null
        );
    }

    /* =====================================
       REGISTRAR PRODUCTO CON IMAGEN OPCIONAL
       ===================================== */

    @Transactional
    public Producto registrar(
            Producto datos,
            Integer idCategoria,
            MultipartFile archivoImagen) {

        validarDatos(datos);

        String codigo = datos.getCodigo().trim();

        if (productoRepository.existsByCodigo(codigo)) {

            throw new IllegalArgumentException(
                    "Ya existe un producto con ese código"
            );
        }

        Categoria categoria =
                obtenerCategoriaActiva(idCategoria);

        Producto producto = new Producto();

        copiarDatos(datos, producto);

        producto.setCategoria(categoria);
        producto.setStock(0);
        producto.setActivo(true);
        producto.setImagen(null);

        if (tieneArchivo(archivoImagen)) {

            verificarTransaccionActiva();

            String nuevaImagen =
                    imagenService.guardar(archivoImagen);

            coordinarArchivosConTransaccion(
                    null,
                    nuevaImagen
            );

            producto.setImagen(nuevaImagen);
        }

        return productoRepository.saveAndFlush(producto);
    }

    /* =====================================
       ACTUALIZAR PRODUCTO SIN CAMBIAR IMAGEN
       COMPATIBILIDAD CON CODIGO ANTERIOR
       ===================================== */

    @Transactional
    public Producto actualizar(
            Integer idProducto,
            Producto datos,
            Integer idCategoria) {

        return actualizar(
                idProducto,
                datos,
                idCategoria,
                null,
                false
        );
    }

    /* =====================================
       ACTUALIZAR PRODUCTO CON IMAGEN OPCIONAL
       ===================================== */

    @Transactional
    public Producto actualizar(
            Integer idProducto,
            Producto datos,
            Integer idCategoria,
            MultipartFile archivoImagen,
            boolean eliminarImagen) {

        validarDatos(datos);

        boolean nuevaImagenSeleccionada =
                tieneArchivo(archivoImagen);

        if (nuevaImagenSeleccionada && eliminarImagen) {

            throw new IllegalArgumentException(
                    "No puedes seleccionar una nueva imagen "
                            + "y retirar la imagen al mismo tiempo"
            );
        }

        Producto producto =
                buscarProductoConBloqueo(idProducto);

        productoRepository
                .findByCodigo(datos.getCodigo().trim())
                .ifPresent(existente -> {

                    if (!existente.getIdProducto()
                            .equals(idProducto)) {

                        throw new IllegalArgumentException(
                                "El código pertenece a otro producto"
                        );
                    }
                });

        Categoria categoria =
                obtenerCategoriaActiva(idCategoria);

        String imagenAnterior = producto.getImagen();

        String imagenNueva = imagenAnterior;

        if (nuevaImagenSeleccionada) {

            verificarTransaccionActiva();

            imagenNueva =
                    imagenService.guardar(archivoImagen);

            coordinarArchivosConTransaccion(
                    imagenAnterior,
                    imagenNueva
            );

        } else if (eliminarImagen) {

            verificarTransaccionActiva();

            imagenNueva = null;

            coordinarArchivosConTransaccion(
                    imagenAnterior,
                    null
            );
        }

        copiarDatos(datos, producto);

        producto.setCategoria(categoria);
        producto.setImagen(imagenNueva);

        return productoRepository.saveAndFlush(producto);
    }

    /* =====================================
       DESACTIVAR PRODUCTO
       ===================================== */

    @Transactional
    public void desactivar(Integer idProducto) {

        Producto producto =
                buscarProductoConBloqueo(idProducto);

        producto.setActivo(false);

        productoRepository.save(producto);
    }

    /* =====================================
       ACTIVAR PRODUCTO
       ===================================== */

    @Transactional
    public void activar(Integer idProducto) {

        Producto producto =
                buscarProductoConBloqueo(idProducto);

        obtenerCategoriaActiva(
                producto.getCategoria().getIdCategoria()
        );

        producto.setActivo(true);

        productoRepository.save(producto);
    }

    /* =====================================
       VERIFICAR ARCHIVO SELECCIONADO
       ===================================== */

    private boolean tieneArchivo(MultipartFile archivo) {

        if (archivo == null) {

            return false;
        }

        String nombre = archivo.getOriginalFilename();

        if (archivo.isEmpty()) {

            if (nombre != null && !nombre.isBlank()) {

                throw new IllegalArgumentException(
                        "La imagen seleccionada está vacía"
                );
            }

            return false;
        }

        return true;
    }

    /* =====================================
       VERIFICAR TRANSACCION ACTIVA
       ===================================== */

    private void verificarTransaccionActiva() {

        if (!TransactionSynchronizationManager
                .isActualTransactionActive()

                || !TransactionSynchronizationManager
                .isSynchronizationActive()) {

            throw new IllegalStateException(
                    "No existe una transacción activa "
                            + "para administrar la imagen"
            );
        }
    }

    /* =====================================
       COORDINAR ARCHIVOS CON MARIADB
       ===================================== */

    private void coordinarArchivosConTransaccion(
            String imagenAnterior,
            String imagenNueva) {

        if (Objects.equals(
                imagenAnterior,
                imagenNueva)) {

            return;
        }

        try {

            verificarTransaccionActiva();

            TransactionSynchronizationManager
                    .registerSynchronization(
                            new TransactionSynchronization() {

                                @Override
                                public void afterCompletion(int status) {

                                    if (status == STATUS_COMMITTED) {

                                        eliminarImagenSegura(
                                                imagenAnterior
                                        );

                                    } else if (status == STATUS_ROLLED_BACK) {

                                        eliminarImagenSegura(
                                                imagenNueva
                                        );

                                    } else {

                                        logger.warn(
                                                "Resultado desconocido de la "
                                                        + "transacción de imágenes. "
                                                        + "Se conservan los archivos "
                                                        + "para evitar pérdida de datos. "
                                                        + "Anterior: {}, Nueva: {}",
                                                imagenAnterior,
                                                imagenNueva
                                        );
                                    }
                                }
                            });

        } catch (RuntimeException e) {

            eliminarImagenSegura(imagenNueva);

            throw e;
        }
    }

    /* =====================================
       ELIMINACION SEGURA DE ARCHIVOS
       ===================================== */

    private void eliminarImagenSegura(
            String nombreArchivo) {

        if (nombreArchivo == null
                || nombreArchivo.isBlank()) {

            return;
        }

        try {

            imagenService.eliminar(nombreArchivo);

        } catch (RuntimeException e) {

            logger.warn(
                    "No se pudo eliminar la imagen: {}",
                    nombreArchivo,
                    e
            );
        }
    }

    /* =====================================
       BUSCAR PRODUCTO CON BLOQUEO
       ===================================== */

    private Producto buscarProductoConBloqueo(
            Integer idProducto) {

        return productoRepository
                .buscarConBloqueo(idProducto)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Producto no encontrado"
                ));
    }

    /* =====================================
       OBTENER CATEGORIA ACTIVA
       ===================================== */

    private Categoria obtenerCategoriaActiva(
            Integer idCategoria) {

        if (idCategoria == null || idCategoria <= 0) {

            throw new IllegalArgumentException(
                    "Debes seleccionar una categoría"
            );
        }

        Categoria categoria =
                categoriaService.buscarPorId(idCategoria);

        if (!categoria.isActivo()) {

            throw new IllegalArgumentException(
                    "La categoría está desactivada"
            );
        }

        return categoria;
    }

    /* =====================================
       COPIAR DATOS COMERCIALES
       ===================================== */

    private void copiarDatos(
            Producto origen,
            Producto destino) {

        destino.setCodigo(
                origen.getCodigo().trim()
        );

        destino.setNombre(
                origen.getNombre().trim()
        );

        destino.setDescripcion(
                limpiarTexto(origen.getDescripcion())
        );

        destino.setPrecioCompra(
                origen.getPrecioCompra()
                        .setScale(2, RoundingMode.UNNECESSARY)
        );

        destino.setPrecioVenta(
                origen.getPrecioVenta()
                        .setScale(2, RoundingMode.UNNECESSARY)
        );

        destino.setPrecioMediaDocena(origen.getPrecioMediaDocena());
        destino.setPrecioDocena(origen.getPrecioDocena());
        destino.setPrecioCaja(origen.getPrecioCaja());
        destino.setUnidadesCaja(origen.getUnidadesCaja());
        destino.setStockMinimo(
                origen.getStockMinimo()
        );
    }

    /* =====================================
       VALIDACIONES
       ===================================== */

    private void validarDatos(Producto producto) {

        if (producto == null) {

            throw new IllegalArgumentException(
                    "Los datos del producto son obligatorios"
            );
        }

        if (producto.getCodigo() == null
                || producto.getCodigo().isBlank()
                || producto.getCodigo().trim().length() > 50) {

            throw new IllegalArgumentException(
                    "El código es obligatorio y admite "
                            + "hasta 50 caracteres"
            );
        }

        if (producto.getNombre() == null
                || producto.getNombre().isBlank()
                || producto.getNombre().trim().length() > 150) {

            throw new IllegalArgumentException(
                    "El nombre es obligatorio y admite "
                            + "hasta 150 caracteres"
            );
        }

        if (producto.getDescripcion() != null
                && producto.getDescripcion().trim().length() > 2000) {

            throw new IllegalArgumentException(
                    "La descripción no puede superar "
                            + "los 2000 caracteres"
            );
        }

        validarPrecio(
                producto.getPrecioCompra(),
                "Precio de compra"
        );

        validarPrecio(
                producto.getPrecioVenta(),
                "Precio de venta"
        );

        for (BigDecimal precio : new BigDecimal[]{producto.getPrecioMediaDocena(), producto.getPrecioDocena(), producto.getPrecioCaja()}) {
            if (precio != null) {
                validarPrecio(precio, "Precio mayorista");
                if (precio.compareTo(producto.getPrecioVenta()) > 0) throw new IllegalArgumentException("El precio mayorista no puede superar el unitario");
            }
        }
        if (producto.getUnidadesCaja() != null && producto.getUnidadesCaja() < 2) throw new IllegalArgumentException("La caja debe contener al menos dos unidades");
        if (producto.getPrecioCaja() != null && producto.getUnidadesCaja() == null) throw new IllegalArgumentException("Indica las unidades por caja");
        if (producto.getStockMinimo() == null
                || producto.getStockMinimo() < 0) {

            throw new IllegalArgumentException(
                    "El stock mínimo debe ser mayor o igual a cero"
            );
        }
    }

    /* =====================================
       VALIDAR PRECIO
       ===================================== */

    private void validarPrecio(
            BigDecimal precio,
            String campo) {

        if (precio == null) {

            throw new IllegalArgumentException(
                    campo + " es obligatorio"
            );
        }

        if (precio.signum() < 0) {

            throw new IllegalArgumentException(
                    campo + " no puede ser negativo"
            );
        }

        if (precio.stripTrailingZeros().scale() > 2) {

            throw new IllegalArgumentException(
                    campo + " admite hasta dos decimales"
            );
        }

        if (precio.compareTo(
                new BigDecimal("99999999.99")) > 0) {

            throw new IllegalArgumentException(
                    campo + " supera el importe permitido"
            );
        }
    }

    /* =====================================
       LIMPIAR TEXTO
       ===================================== */

    private String limpiarTexto(String texto) {

        if (texto == null || texto.isBlank()) {

            return null;
        }

        return texto.trim();
    }
}
