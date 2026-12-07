package pe.maxstore.controller;
import pe.maxstore.service.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
@Controller
@RequestMapping("/caja")
public class CajaController {
 private final CajaService caja; private final UsuarioService usuarios;
 public CajaController(CajaService c,UsuarioService u){caja=c;usuarios=u;}
 private Integer id(Authentication a){return usuarios.buscarPorUsername(a.getName()).getIdUsuario();}
 @GetMapping public String inicio(Authentication a,Model m){
  m.addAttribute("username",a.getName());m.addAttribute("rol",a.getAuthorities().iterator().next().getAuthority().replace("ROLE_",""));
  m.addAttribute("titulo","Control de caja");m.addAttribute("modulo","caja");
  var h=caja.historial(id(a));m.addAttribute("historial",h);m.addAttribute("activa",h.isEmpty()||h.get(0).get("cierre")!=null?null:h.get(0));return "caja/index";
 }
 @PostMapping("/abrir") public String abrir(Authentication a,@RequestParam BigDecimal inicial,RedirectAttributes r){
  try{caja.abrir(id(a),inicial);r.addFlashAttribute("mensajeExito","Caja abierta");}catch(IllegalArgumentException e){r.addFlashAttribute("mensajeError",e.getMessage());}return "redirect:/caja";
 }
 @PostMapping("/cerrar") public String cerrar(Authentication a,@RequestParam BigDecimal contado,RedirectAttributes r){
  try{caja.cerrar(id(a),contado);r.addFlashAttribute("mensajeExito","Caja cerrada");}catch(IllegalArgumentException e){r.addFlashAttribute("mensajeError",e.getMessage());}return "redirect:/caja";
 }
}
