package pe.maxstore.controller;
import pe.maxstore.service.NegocioService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
@Controller
@RequestMapping("/admin/negocio")
public class NegocioController {
 private final NegocioService negocio;
 public NegocioController(NegocioService negocio){this.negocio=negocio;}
 @GetMapping public String inicio(Model m,Authentication a){m.addAttribute("username",a.getName());m.addAttribute("rol","ADMINISTRADOR");m.addAttribute("titulo","Configuración del negocio");m.addAttribute("modulo","negocio");m.addAttribute("negocio",negocio.datos());return "negocio/formulario";}
 @PostMapping public String guardar(@RequestParam String nombre,@RequestParam String ruc,@RequestParam String direccion,@RequestParam String telefono,@RequestParam String whatsapp,@RequestParam(required=false) MultipartFile archivo,Authentication a,RedirectAttributes flash){try{negocio.guardar(nombre,ruc,direccion,telefono,whatsapp,archivo,a.getName());flash.addFlashAttribute("mensajeExito","Configuración guardada");}catch(IllegalArgumentException e){flash.addFlashAttribute("mensajeError",e.getMessage());}return "redirect:/admin/negocio";}
}
