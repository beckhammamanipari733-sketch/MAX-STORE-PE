package pe.maxstore.controller;
import pe.maxstore.service.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.dao.DataIntegrityViolationException;
import java.math.BigDecimal;
@Controller
@RequestMapping("/compras")
public class CompraController {
 private final CompraService compras;private final UsuarioService usuarios;private final ProductoService productos;
 public CompraController(CompraService c,UsuarioService u,ProductoService p){compras=c;usuarios=u;productos=p;}
 private Integer id(Authentication a){return usuarios.buscarPorUsername(a.getName()).getIdUsuario();}
 @GetMapping public String inicio(Authentication a,Model m){m.addAttribute("username",a.getName());m.addAttribute("rol",a.getAuthorities().iterator().next().getAuthority().substring(5));m.addAttribute("titulo","Proveedores y compras");m.addAttribute("modulo","compras");m.addAttribute("proveedores",compras.proveedores());m.addAttribute("historial",compras.historial());m.addAttribute("productos",productos.listarActivos());return "compras/index";}
 @PostMapping("/proveedor") public String proveedor(@RequestParam String nombre,@RequestParam String ruc,@RequestParam String telefono,Authentication a,RedirectAttributes r){try{compras.proveedor(nombre,ruc,telefono,id(a));r.addFlashAttribute("mensajeExito","Proveedor registrado");}catch(IllegalArgumentException e){r.addFlashAttribute("mensajeError",e.getMessage());}catch(DataIntegrityViolationException e){r.addFlashAttribute("mensajeError","Proveedor duplicado o datos invalidos");}return "redirect:/compras";}
 @PostMapping("/recibir") public String recibir(@RequestParam Integer proveedor,@RequestParam Integer producto,@RequestParam Integer cantidad,@RequestParam BigDecimal costo,@RequestParam String referencia,Authentication a,RedirectAttributes r){try{compras.recibir(proveedor,producto,cantidad,costo,referencia,id(a));r.addFlashAttribute("mensajeExito","Compra recibida e inventario actualizado");}catch(IllegalArgumentException|ArithmeticException e){r.addFlashAttribute("mensajeError",e.getMessage());}catch(DataIntegrityViolationException e){r.addFlashAttribute("mensajeError","No se pudo registrar la compra");}return "redirect:/compras";}
}
