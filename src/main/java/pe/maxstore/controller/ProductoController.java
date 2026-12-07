
package pe.maxstore.controller;

import pe.maxstore.dto.ProductoDTO;
import pe.maxstore.model.Producto;
import pe.maxstore.service.ProductoService;
import pe.maxstore.service.CategoriaService;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/productos")
@PreAuthorize("@permisos.permite('PRODUCTOS')")
public class ProductoController {

    private final ProductoService productoService;
    private final CategoriaService categoriaService;

    public ProductoController(
            ProductoService productoService,
            CategoriaService categoriaService) {

        this.productoService = productoService;
        this.categoriaService = categoriaService;
    }

    /* =====================================
       LISTADO DE PRODUCTOS
       ===================================== */

    @GetMapping
    public String listar(
            @RequestParam(defaultValue = "") String busqueda,
            @RequestParam(required = false) Integer idCategoria,
            @RequestParam(defaultValue = "todos") String estado,
            @RequestParam(defaultValue = "0") int pagina,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        Boolean activo = switch (estado) {

            case "activo" -> true;
            case "inactivo" -> false;
            default -> null;
        };

        Page<Producto> productos;

        try {

            productos = productoService.buscarProductos(
                    busqueda,
                    idCategoria,
                    activo,
                    pagina,
                    10
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    e.getMessage()
            );

            return "redirect:/productos";
        }

        if (productos.getNumber() > 0
                && productos.getNumber() >= productos.getTotalPages()) {

            redirectAttributes.addAttribute(
                    "pagina",
                    Math.max(0, productos.getTotalPages() - 1)
            );

            redirectAttributes.addAttribute("busqueda", busqueda);
            redirectAttributes.addAttribute("estado", estado);

            if (idCategoria != null) {
                redirectAttributes.addAttribute(
                        "idCategoria", idCategoria
                );
            }

            return "redirect:/productos";
        }

        cargarDatosGenerales(
                authentication,
                model,
                "Gestión de productos"
        );

        model.addAttribute(
                "productos",
                productos.getContent()
        );

        model.addAttribute("paginaProductos", productos);
        model.addAttribute("paginaActual", productos.getNumber());
        model.addAttribute("totalPaginas", productos.getTotalPages());
        model.addAttribute("totalResultados", productos.getTotalElements());

        model.addAttribute("busqueda", busqueda);
        model.addAttribute("idCategoria", idCategoria);
        model.addAttribute("estado", estado);

        model.addAttribute(
                "categorias",
                categoriaService.listarTodas()
        );

        model.addAttribute(
                "indicadores",
                productoService.obtenerIndicadores()
        );

        return "productos/lista";
    }

    /* =====================================
       FORMULARIO DE REGISTRO
       ===================================== */

    @GetMapping("/nuevo")
    @PreAuthorize("@permisos.permite('GESTION_PRODUCTOS')")
    public String nuevo(
            Authentication authentication,
            Model model) {

        model.addAttribute(
                "producto",
                new ProductoDTO()
        );

        prepararFormulario(
                authentication,
                model,
                false,
                null
        );

        return "productos/formulario";
    }

    /* =====================================
       GUARDAR PRODUCTO
       ===================================== */

    @PostMapping("/guardar")
    @PreAuthorize("@permisos.permite('GESTION_PRODUCTOS')")
    public String guardar(
            @ModelAttribute("producto") ProductoDTO datos,
            BindingResult bindingResult,
            @RequestParam(name="archivoImagen", required=false) MultipartFile archivoImagen,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {

            model.addAttribute(
                    "mensajeError",
                    "Verifica los datos y valores numéricos ingresados."
            );

        } else {

            try {

                Producto producto = convertirProducto(datos);

                productoService.registrar(
                        producto,
                        datos.getIdCategoria(), archivoImagen
                );

                redirectAttributes.addFlashAttribute(
                        "mensajeExito",
                        "Producto registrado correctamente."
                );

                return "redirect:/productos";

            } catch (IllegalArgumentException e) {

                model.addAttribute(
                        "mensajeError",
                        e.getMessage()
                );

            } catch (DataIntegrityViolationException e) {

                model.addAttribute(
                        "mensajeError",
                        "No se pudo registrar el producto. "
                                + "Verifica el código y los datos ingresados."
                );
            }
        }

        prepararFormulario(
                authentication,
                model,
                false,
                null
        );

        return "productos/formulario";
    }

    /* =====================================
       FORMULARIO DE EDICION
       ===================================== */

    @GetMapping("/editar/{id}")
    @PreAuthorize("@permisos.permite('GESTION_PRODUCTOS')")
    public String editar(
            @PathVariable("id") Integer id,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {

            Producto producto =
                    productoService.buscarPorIdConCategoria(id);

            ProductoDTO datos = new ProductoDTO();

            datos.setCodigo(producto.getCodigo());
            datos.setNombre(producto.getNombre());
            datos.setDescripcion(producto.getDescripcion());

            datos.setIdCategoria(
                    producto.getCategoria().getIdCategoria()
            );

            datos.setPrecioCompra(producto.getPrecioCompra());
            datos.setPrecioVenta(producto.getPrecioVenta());
            datos.setPrecioMediaDocena(producto.getPrecioMediaDocena());
            datos.setPrecioDocena(producto.getPrecioDocena());
            datos.setPrecioCaja(producto.getPrecioCaja());
            datos.setUnidadesCaja(producto.getUnidadesCaja());

            datos.setStockMinimo(producto.getStockMinimo());

            model.addAttribute("producto", datos);
            model.addAttribute("stockActual", producto.getStock());
            model.addAttribute("imagenActual", producto.getImagen());

            prepararFormulario(
                    authentication,
                    model,
                    true,
                    id
            );

            return "productos/formulario";

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    e.getMessage()
            );

            return "redirect:/productos";
        }
    }

    /* =====================================
       ACTUALIZAR PRODUCTO
       ===================================== */

    @PostMapping("/actualizar/{id}")
    @PreAuthorize("@permisos.permite('GESTION_PRODUCTOS')")
    public String actualizar(
            @PathVariable("id") Integer id,
            @ModelAttribute("producto") ProductoDTO datos,
            BindingResult bindingResult,
            @RequestParam(name="archivoImagen", required=false) MultipartFile archivoImagen,
            @RequestParam(defaultValue="false") boolean eliminarImagen,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        Producto existente;

        try {

            existente = productoService.buscarPorIdConCategoria(id);

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    e.getMessage()
            );

            return "redirect:/productos";
        }

        if (bindingResult.hasErrors()) {

            model.addAttribute(
                    "mensajeError",
                    "Verifica los datos y valores numéricos ingresados."
            );

        } else {

            try {

                Producto producto = convertirProducto(datos);

                

                productoService.actualizar(
                        id,
                        producto,
                        datos.getIdCategoria(), archivoImagen, eliminarImagen
                );

                redirectAttributes.addFlashAttribute(
                        "mensajeExito",
                        "Producto actualizado correctamente."
                );

                return "redirect:/productos";

            } catch (IllegalArgumentException e) {

                model.addAttribute(
                        "mensajeError",
                        e.getMessage()
                );

            } catch (DataIntegrityViolationException e) {

                model.addAttribute(
                        "mensajeError",
                        "No se pudo actualizar el producto. "
                                + "Verifica los datos ingresados."
                );
            }
        }

        existente = productoService.buscarPorIdConCategoria(id);
        model.addAttribute("imagenActual", existente.getImagen());
        model.addAttribute(
                "stockActual",
                existente.getStock()
        );

        prepararFormulario(
                authentication,
                model,
                true,
                id
        );

        return "productos/formulario";
    }

    /* =====================================
       DESACTIVAR PRODUCTO
       ===================================== */

    @PostMapping("/desactivar/{id}")
    @PreAuthorize("@permisos.permite('GESTION_PRODUCTOS')")
    public String desactivar(
            @PathVariable("id") Integer id,
            RedirectAttributes redirectAttributes) {

        try {

            productoService.desactivar(id);

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Producto desactivado correctamente."
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    e.getMessage()
            );
        }

        return "redirect:/productos";
    }

    /* =====================================
       ACTIVAR PRODUCTO
       ===================================== */

    @PostMapping("/activar/{id}")
    @PreAuthorize("@permisos.permite('GESTION_PRODUCTOS')")
    public String activar(
            @PathVariable("id") Integer id,
            RedirectAttributes redirectAttributes) {

        try {

            productoService.activar(id);

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Producto activado correctamente."
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    e.getMessage()
            );
        }

        return "redirect:/productos";
    }

    /* =====================================
       CONVERTIR DTO A ENTIDAD
       ===================================== */

    private Producto convertirProducto(ProductoDTO datos) {

        Producto producto = new Producto();

        producto.setCodigo(datos.getCodigo());
        producto.setNombre(datos.getNombre());
        producto.setDescripcion(datos.getDescripcion());
        producto.setPrecioCompra(datos.getPrecioCompra());
        producto.setPrecioVenta(datos.getPrecioVenta());
            producto.setPrecioMediaDocena(datos.getPrecioMediaDocena());
            producto.setPrecioDocena(datos.getPrecioDocena());
            producto.setPrecioCaja(datos.getPrecioCaja());
            producto.setUnidadesCaja(datos.getUnidadesCaja());

        producto.setStockMinimo(datos.getStockMinimo());

        return producto;
    }

    /* =====================================
       PREPARAR FORMULARIO
       ===================================== */

    private void prepararFormulario(
            Authentication authentication,
            Model model,
            boolean modoEdicion,
            Integer idProducto) {

        cargarDatosGenerales(
                authentication,
                model,
                modoEdicion
                        ? "Editar producto"
                        : "Nuevo producto"
        );

        model.addAttribute("modoEdicion", modoEdicion);
        model.addAttribute("idProducto", idProducto);

        model.addAttribute(
                "categorias",
                categoriaService.listarActivas()
        );

        if (!modoEdicion) {

            model.addAttribute("stockActual", 0);
        }
    }

    /* =====================================
       DATOS GENERALES DE LA INTERFAZ
       ===================================== */

    private void cargarDatosGenerales(
            Authentication authentication,
            Model model,
            String titulo) {

        String username = authentication.getName();

        String rol = authentication.getAuthorities()
                .stream()
                .map(authority -> authority.getAuthority())
                .filter(authority ->
                        authority.startsWith("ROLE_"))
                .map(authority ->
                        authority.substring(5))
                .findFirst()
                .orElse("SIN ROL");

        model.addAttribute("username", username);
        model.addAttribute("rol", rol);
        model.addAttribute("titulo", titulo);
        model.addAttribute("modulo", "productos");
    }
}
