package pe.maxstore.controller;
import pe.maxstore.service.*;
import org.springframework.stereotype.Controller;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.LocalDate;
import java.math.BigDecimal;
@Controller @RequestMapping("/finanzas") @PreAuthorize("hasRole('ADMINISTRADOR')")
public class FinanzasController {
 private final FinanzasService finanzas;private final UsuarioService usuarios;
 public FinanzasController(FinanzasService f,UsuarioService u){finanzas=f;usuarios=u;}
 @GetMapping public String inicio(@RequestParam(required=false) LocalDate desde,@RequestParam(required=false) LocalDate hasta,Authentication a,Model m){
 LocalDate hoy=LocalDate.now(java.time.ZoneId.of("America/Lima"));if(desde==null)desde=hoy.withDayOfMonth(1);if(hasta==null)hasta=hoy;
 if(desde.isAfter(hasta)||desde.isBefore(LocalDate.of(2000,1,1))||hasta.isAfter(hoy)){m.addAttribute("mensajeError","Rango de fechas invalido");desde=hoy.withDayOfMonth(1);hasta=hoy;}
 m.addAttribute("desde",desde);m.addAttribute("hasta",hasta);m.addAttribute("resumen",finanzas.resumen(desde,hasta));m.addAttribute("gastos",finanzas.gastos(desde,hasta));m.addAttribute("username",a.getName());m.addAttribute("rol","ADMINISTRADOR");m.addAttribute("titulo","Ganancias y gastos");m.addAttribute("modulo","finanzas");return "finanzas/index";}
 @PostMapping("/gasto") public String gasto(@RequestParam String concepto,@RequestParam BigDecimal monto,Authentication a,RedirectAttributes r){try{finanzas.registrar(concepto,monto,usuarios.buscarPorUsername(a.getName()).getIdUsuario());r.addFlashAttribute("mensajeExito","Gasto registrado");}catch(IllegalArgumentException e){r.addFlashAttribute("mensajeError",e.getMessage());}return "redirect:/finanzas";}
}
