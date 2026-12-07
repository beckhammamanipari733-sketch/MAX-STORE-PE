package pe.maxstore.controller;
import pe.maxstore.service.*;
import pe.maxstore.repository.MovimientoInventarioRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
@Controller
@RequestMapping("/inventario")
public class InventarioController {
 private final InventarioService inventario; private final ProductoService productos; private final UsuarioService usuarios; private final MovimientoInventarioRepository movimientos;
 public InventarioController(InventarioService i, ProductoService p, UsuarioService u, MovimientoInventarioRepository m){inventario=i;productos=p;usuarios=u;movimientos=m;}
 @GetMapping public String lista(Authentication a,Model m){
 m.addAttribute("username",a.getName());m.addAttribute("rol",a.getAuthorities().iterator().next().getAuthority().substring(5));m.addAttribute("titulo","Inventario");m.addAttribute("modulo","inventario");m.addAttribute("productos",productos.listarActivos());m.addAttribute("movimientos",movimientos.listarConDatos(PageRequest.of(0,100)));return "inventario/lista";}
 @GetMapping("/kardex") public String kardex(@RequestParam(required=false) Integer idProducto, @RequestParam(required=false) java.time.LocalDate desde, @RequestParam(required=false) java.time.LocalDate hasta, @RequestParam(defaultValue="0") int pagina, Authentication a, Model m) {
 java.time.LocalDate hoy=java.time.LocalDate.now();
 if(desde==null) desde=hoy.minusDays(30); if(hasta==null) hasta=hoy;
 pagina=Math.max(0,Math.min(pagina,100000));
 m.addAttribute("username",a.getName());m.addAttribute("rol",a.getAuthorities().iterator().next().getAuthority().substring(5));m.addAttribute("titulo","Kardex");m.addAttribute("modulo","inventario");
 m.addAttribute("productos",productos.listarTodos());m.addAttribute("idProducto",idProducto);m.addAttribute("desde",desde);m.addAttribute("hasta",hasta);m.addAttribute("pagina",pagina);
 if(desde.isAfter(hasta)||hasta.getYear()>9998||desde.getYear()<1900){m.addAttribute("mensajeError","Rango de fechas invalido");m.addAttribute("movimientos",java.util.List.of());m.addAttribute("siguiente",false);}else{
 var filas=movimientos.kardex(idProducto,desde.atStartOfDay(),hasta.plusDays(1).atStartOfDay(),PageRequest.of(pagina,50));m.addAttribute("movimientos",filas);m.addAttribute("siguiente",filas.size()==50);}
 return "inventario/kardex";}
 @PostMapping("/ajuste") @PreAuthorize("hasRole('ADMINISTRADOR')") public String ajuste(@RequestParam Integer idProducto,@RequestParam int esperado,@RequestParam int contado,@RequestParam String motivo,Authentication a,RedirectAttributes r){try{inventario.ajustarConteo(idProducto,usuarios.buscarPorUsername(a.getName()).getIdUsuario(),esperado,contado,motivo);r.addFlashAttribute("mensajeExito","Ajuste registrado");}catch(IllegalArgumentException|ArithmeticException e){r.addFlashAttribute("mensajeError",e.getMessage());}return "redirect:/inventario";}
 @PostMapping("/entrada") @PreAuthorize("@permisos.permite('ENTRADAS')") public String entrada(@RequestParam Integer idProducto,@RequestParam Integer cantidad,@RequestParam String motivo,Authentication a,RedirectAttributes r){try{inventario.registrarEntrada(idProducto,usuarios.buscarPorUsername(a.getName()).getIdUsuario(),cantidad,motivo);r.addFlashAttribute("mensajeExito","Entrada registrada correctamente");}catch(IllegalArgumentException|ArithmeticException e){r.addFlashAttribute("mensajeError",e.getMessage());}return "redirect:/inventario";}
}
