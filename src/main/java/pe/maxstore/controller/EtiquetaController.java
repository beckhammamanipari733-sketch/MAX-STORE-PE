package pe.maxstore.controller;
import pe.maxstore.service.ProductoService;
import org.springframework.stereotype.Controller;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
@Controller
@PreAuthorize("@permisos.permite('GESTION_PRODUCTOS')")
public class EtiquetaController {
 private final ProductoService productos;
 public EtiquetaController(ProductoService productos){this.productos=productos;}
 @GetMapping("/productos/etiquetas/{id}")
 public String etiquetas(@PathVariable Integer id,Model model){model.addAttribute("producto",productos.buscarPorIdConCategoria(id));return "productos/etiquetas";}
}
