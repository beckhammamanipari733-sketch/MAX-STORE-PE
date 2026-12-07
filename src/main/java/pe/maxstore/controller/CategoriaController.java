
package pe.maxstore.controller;

import pe.maxstore.dto.CategoriaDTO;
import pe.maxstore.model.Categoria;
import pe.maxstore.service.CategoriaService;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Comparator;
import java.util.List;

@Controller
@RequestMapping("/categorias")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class CategoriaController {

    private final CategoriaService categoriaService;

    public CategoriaController(
            CategoriaService categoriaService) {

        this.categoriaService = categoriaService;
    }

    /* =====================================
       LISTAR CATEGORIAS
       ===================================== */

    @GetMapping
    public String listar(
            Authentication authentication,
            Model model) {

        cargarDatosGenerales(
                authentication,
                model,
                "Gestión de categorías"
        );

        List<Categoria> categorias =
                categoriaService.listarTodas()
                        .stream()
                        .sorted(Comparator.comparing(
                                Categoria::getNombre,
                                String.CASE_INSENSITIVE_ORDER
                        ))
                        .toList();

        long activas = categorias.stream()
                .filter(Categoria::isActivo)
                .count();

        long inactivas = categorias.size() - activas;

        model.addAttribute("categorias", categorias);
        model.addAttribute("totalCategorias", categorias.size());
        model.addAttribute("categoriasActivas", activas);
        model.addAttribute("categoriasInactivas", inactivas);

        return "categorias/lista";
    }

    /* =====================================
       FORMULARIO DE REGISTRO
       ===================================== */

    @GetMapping("/nuevo")
    public String nuevo(
            Authentication authentication,
            Model model) {

        cargarDatosGenerales(
                authentication,
                model,
                "Nueva categoría"
        );

        model.addAttribute("categoria", new CategoriaDTO());
        model.addAttribute("modoEdicion", false);

        return "categorias/formulario";
    }

    /* =====================================
       GUARDAR CATEGORIA
       ===================================== */

    @PostMapping("/guardar")
    public String guardar(
            @ModelAttribute("categoria") CategoriaDTO datos,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {

            categoriaService.registrar(
                    datos.getNombre(),
                    datos.getDescripcion()
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Categoría registrada correctamente."
            );

            return "redirect:/categorias";

        } catch (IllegalArgumentException e) {

            model.addAttribute("mensajeError", e.getMessage());

        } catch (DataIntegrityViolationException e) {

            model.addAttribute(
                    "mensajeError",
                    "No se pudo registrar la categoría. "
                            + "Verifica que el nombre no esté duplicado."
            );
        }

        cargarDatosGenerales(
                authentication,
                model,
                "Nueva categoría"
        );

        model.addAttribute("modoEdicion", false);

        return "categorias/formulario";
    }

    /* =====================================
       FORMULARIO DE EDICION
       ===================================== */

    @GetMapping("/editar/{id}")
    public String editar(
            @PathVariable("id") Integer id,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {

            Categoria categoria =
                    categoriaService.buscarPorId(id);

            CategoriaDTO datos = new CategoriaDTO(
                    categoria.getNombre(),
                    categoria.getDescripcion()
            );

            cargarDatosGenerales(
                    authentication,
                    model,
                    "Editar categoría"
            );

            model.addAttribute("categoria", datos);
            model.addAttribute("idCategoria", id);
            model.addAttribute("modoEdicion", true);

            return "categorias/formulario";

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    e.getMessage()
            );

            return "redirect:/categorias";
        }
    }

    /* =====================================
       ACTUALIZAR CATEGORIA
       ===================================== */

    @PostMapping("/actualizar/{id}")
    public String actualizar(
            @PathVariable("id") Integer id,
            @ModelAttribute("categoria") CategoriaDTO datos,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {

            categoriaService.actualizar(
                    id,
                    datos.getNombre(),
                    datos.getDescripcion()
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Categoría actualizada correctamente."
            );

            return "redirect:/categorias";

        } catch (IllegalArgumentException e) {

            model.addAttribute("mensajeError", e.getMessage());

        } catch (DataIntegrityViolationException e) {

            model.addAttribute(
                    "mensajeError",
                    "No se pudo actualizar la categoría. "
                            + "Verifica los datos ingresados."
            );
        }

        cargarDatosGenerales(
                authentication,
                model,
                "Editar categoría"
        );

        model.addAttribute("idCategoria", id);
        model.addAttribute("modoEdicion", true);

        return "categorias/formulario";
    }

    /* =====================================
       DESACTIVAR CATEGORIA
       ===================================== */

    @PostMapping("/desactivar/{id}")
    public String desactivar(
            @PathVariable("id") Integer id,
            RedirectAttributes redirectAttributes) {

        try {

            categoriaService.desactivar(id);

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Categoría desactivada correctamente."
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    e.getMessage()
            );
        }

        return "redirect:/categorias";
    }

    /* =====================================
       ACTIVAR CATEGORIA
       ===================================== */

    @PostMapping("/activar/{id}")
    public String activar(
            @PathVariable("id") Integer id,
            RedirectAttributes redirectAttributes) {

        try {

            categoriaService.activar(id);

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Categoría activada correctamente."
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    e.getMessage()
            );
        }

        return "redirect:/categorias";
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
        model.addAttribute("modulo", "categorias");
    }
}
