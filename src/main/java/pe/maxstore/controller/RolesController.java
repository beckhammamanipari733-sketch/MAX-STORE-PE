package pe.maxstore.controller;
import pe.maxstore.service.PermisosService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.*;
@Controller @RequestMapping("/roles") @PreAuthorize("hasRole('ADMINISTRADOR')")
public class RolesController {
 private final PermisosService permisos;
 public RolesController(PermisosService permisos){this.permisos=permisos;}
 @GetMapping public String lista(Model m,Authentication a){m.addAttribute("username",a.getName());m.addAttribute("rol","ADMINISTRADOR");m.addAttribute("titulo","Roles y permisos");m.addAttribute("modulo","roles");m.addAttribute("roles",permisos.roles());m.addAttribute("modulos",PermisosService.MODULOS);return "roles/lista";}
 @PostMapping public String guardar(@RequestParam(required=false) Integer id,@RequestParam String nombre,@RequestParam(defaultValue="") String descripcion,@RequestParam(required=false) List<String> seleccion,Authentication a,RedirectAttributes r){try{permisos.guardar(id,nombre,descripcion,seleccion==null?List.of():seleccion,a.getName());r.addFlashAttribute("mensajeExito","Rol guardado");}catch(IllegalArgumentException|org.springframework.dao.DataAccessException e){r.addFlashAttribute("mensajeError","No se pudo guardar el rol; revise los datos");}return "redirect:/roles";}
}
