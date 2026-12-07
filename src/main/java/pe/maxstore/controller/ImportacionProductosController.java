package pe.maxstore.controller;
import pe.maxstore.service.*;
import org.springframework.stereotype.Controller;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.http.ResponseEntity;
import org.springframework.ui.Model;
import java.util.List;
@Controller @RequestMapping("/productos/importar") @PreAuthorize("@permisos.permite('GESTION_PRODUCTOS')")
public class ImportacionProductosController {
 private final ImportacionProductosService servicio;private final UsuarioService usuarios;
 public ImportacionProductosController(ImportacionProductosService s,UsuarioService u){servicio=s;usuarios=u;}
 @GetMapping public String formulario(Authentication a,Model m){m.addAttribute("username",a.getName());m.addAttribute("rol",a.getAuthorities().iterator().next().getAuthority().substring(5));m.addAttribute("titulo","Importar productos");m.addAttribute("modulo","productos");return "productos/importar";}
 @GetMapping("/plantilla") @ResponseBody public ResponseEntity<byte[]> plantilla(){return ResponseEntity.ok().header("Content-Disposition","attachment; filename=plantilla-productos.xlsx").header("Content-Type","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet").body(ExportacionXlsx.generar(List.of(ImportacionProductosService.CABECERA)));}
 @PostMapping public String importar(@RequestParam("archivo") MultipartFile archivo,Authentication a,RedirectAttributes r){try{int n=servicio.importar(archivo,usuarios.buscarPorUsername(a.getName()).getIdUsuario());r.addFlashAttribute("mensajeExito",n+" productos importados");}catch(Exception e){r.addFlashAttribute("mensajeError",e instanceof IllegalArgumentException?e.getMessage():"No se pudo importar. Revise el archivo; no se guardaron cambios.");}return "redirect:/productos/importar";}
}
