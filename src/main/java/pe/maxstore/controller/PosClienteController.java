package pe.maxstore.controller;
import pe.maxstore.model.Cliente;
import pe.maxstore.service.ClienteService;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.dao.DataIntegrityViolationException;
import java.util.*;
@RestController
@RequestMapping("/ventas/cliente-pos")
public class PosClienteController {
 private final ClienteService clientes;
 public PosClienteController(ClienteService clientes){this.clientes=clientes;}
 private Cliente.TipoDocumento tipo(String t,String d){if("DNI".equals(t)&&d!=null&&d.matches("[0-9]{8}"))return Cliente.TipoDocumento.DNI;if("RUC".equals(t)&&d!=null&&d.matches("[0-9]{11}"))return Cliente.TipoDocumento.RUC;throw new IllegalArgumentException("Documento invalido");}
 private Map<String,Object> datos(Cliente c){return Map.of("id",c.getIdCliente(),"nombre",c.getNombreCompleto(),"direccion",Objects.toString(c.getDireccion(),""));}
 @PostMapping("/buscar") public ResponseEntity<?> buscar(@RequestParam String tipo,@RequestParam String documento){try{var c=clientes.buscarDocumento(tipo(tipo,documento),documento);if(c.isEmpty())return ResponseEntity.ok(Map.of("encontrado",false));if(!c.get().isActivo())return ResponseEntity.badRequest().body(Map.of("error","Cliente inactivo; consulte al administrador"));return ResponseEntity.ok(datos(c.get()));}catch(IllegalArgumentException e){return ResponseEntity.badRequest().body(Map.of("error",e.getMessage()));}}
 @PostMapping("/nuevo") public ResponseEntity<?> nuevo(@RequestParam String tipo,@RequestParam String documento,@RequestParam String nombre,@RequestParam(defaultValue="") String direccion,@RequestParam(defaultValue="") String telefono){try{Cliente c=new Cliente();c.setTipoDocumento(tipo(tipo,documento));c.setNumeroDocumento(documento);c.setNombreCompleto(nombre);c.setDireccion(direccion);c.setTelefono(telefono);if(c.getTipoDocumento()==Cliente.TipoDocumento.RUC&&direccion.isBlank())throw new IllegalArgumentException("Ingrese direccion fiscal");return ResponseEntity.ok(datos(clientes.registrar(c)));}catch(IllegalArgumentException e){return ResponseEntity.badRequest().body(Map.of("error",e.getMessage()));}catch(DataIntegrityViolationException e){return ResponseEntity.badRequest().body(Map.of("error","Documento duplicado o datos invalidos"));}}
}
