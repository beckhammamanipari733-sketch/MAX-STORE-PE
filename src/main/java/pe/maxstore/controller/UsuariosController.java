package pe.maxstore.controller;
import pe.maxstore.model.Usuario;
import pe.maxstore.service.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.dao.DataIntegrityViolationException;
import java.util.Map;
@Controller @RequestMapping("/usuarios") @PreAuthorize("hasRole('ADMINISTRADOR')")
public class UsuariosController {
 private final UsuarioService usuarios; private final RolService roles; private final AuditoriaService auditoria;
 public UsuariosController(UsuarioService u,RolService r,AuditoriaService a){usuarios=u;roles=r;auditoria=a;}
 @GetMapping @Transactional(readOnly=true) public String lista(Model m,Authentication a){m.addAttribute("username",a.getName());m.addAttribute("rol","ADMINISTRADOR");m.addAttribute("modulo","usuarios");m.addAttribute("titulo","Usuarios");m.addAttribute("usuarios",usuarios.listarTodos().stream().map(u->Map.of("id",u.getIdUsuario(),"nombre",u.getNombres()+" "+u.getApellidos(),"username",u.getUsername(),"rol",u.getRol().getNombre(),"activo",u.isActivo())).toList());m.addAttribute("roles",roles.listarRoles());return "usuarios/lista";}
 @PostMapping("/guardar") public String guardar(@RequestParam String nombres,@RequestParam String apellidos,@RequestParam String username,@RequestParam(required=false) String correo,@RequestParam Integer idRol,@RequestParam String password,Authentication a,RedirectAttributes r){try{Usuario u=new Usuario();u.setNombres(nombres);u.setApellidos(apellidos);u.setUsername(username);u.setCorreo(correo);Usuario nuevo=usuarios.registrar(u,idRol,password);auditoria.registrar(usuarios.buscarPorUsername(a.getName()).getIdUsuario(),"CREAR","USUARIOS",nuevo.getIdUsuario(),"Usuario creado");r.addFlashAttribute("mensajeExito","Usuario registrado");}catch(IllegalArgumentException|DataIntegrityViolationException e){r.addFlashAttribute("mensajeError",e instanceof IllegalArgumentException?e.getMessage():"Datos duplicados o inválidos");}return "redirect:/usuarios";}
 @PostMapping("/{id}/estado") public String estado(@PathVariable Integer id,@RequestParam boolean activo,Authentication a,RedirectAttributes r){try{if(activo)usuarios.activar(id);else usuarios.desactivar(id);auditoria.registrar(usuarios.buscarPorUsername(a.getName()).getIdUsuario(),activo?"ACTIVAR":"DESACTIVAR","USUARIOS",id,"Estado de usuario actualizado");r.addFlashAttribute("mensajeExito","Estado actualizado");}catch(IllegalArgumentException e){r.addFlashAttribute("mensajeError",e.getMessage());}return "redirect:/usuarios";}
 @PostMapping("/{id}/clave") public String clave(@PathVariable Integer id,@RequestParam String password,Authentication a,RedirectAttributes r){try{usuarios.cambiarPassword(id,password);auditoria.registrar(usuarios.buscarPorUsername(a.getName()).getIdUsuario(),"CAMBIAR_CLAVE","USUARIOS",id,"Contraseña actualizada");r.addFlashAttribute("mensajeExito","Contraseña actualizada");}catch(IllegalArgumentException e){r.addFlashAttribute("mensajeError",e.getMessage());}return "redirect:/usuarios";}
}
