package pe.maxstore.controller;
import pe.maxstore.repository.ProductoRepository;
import pe.maxstore.controller.ImagenController;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.ResponseEntity;
import org.springframework.core.io.Resource;
@Controller
@RequestMapping("/catalogo")
public class CatalogoController {
 private final pe.maxstore.service.PedidoPublicoService publico; private final ProductoRepository productos; private final ImagenController imagenes;
 private final pe.maxstore.service.NegocioService negocio;
 public CatalogoController(ProductoRepository p,ImagenController i,pe.maxstore.service.PedidoPublicoService s,pe.maxstore.service.NegocioService n){productos=p;imagenes=i;publico=s;negocio=n;}
 @GetMapping @Transactional(readOnly=true) public String catalogo(Model m){var datos=negocio.datos();m.addAttribute("negocio",datos);m.addAttribute("numero",datos.get("whatsapp"));m.addAttribute("productos",productos.findByActivoTrue().stream().filter(p->p.getCategoria().isActivo()).map(p->{var d=new java.util.HashMap<String,Object>();d.put("id",p.getIdProducto());d.put("codigo",p.getCodigo());d.put("nombre",p.getNombre());d.put("categoria",p.getCategoria().getNombre());d.put("descripcion",p.getDescripcion()==null?"":p.getDescripcion());d.put("precio",p.getPrecioVenta());d.put("stock",p.getStock());d.put("imagen",p.getImagen()==null?"":p.getImagen());d.put("media",p.precioParaCantidad(6));d.put("docena",p.precioParaCantidad(12));d.put("caja",p.getPrecioCaja()==null?p.getPrecioVenta():p.getPrecioCaja());d.put("unidadesCaja",p.getUnidadesCaja()==null?0:p.getUnidadesCaja());return d;}).toList());return "catalogo/index";}
 @GetMapping("/logo") public ResponseEntity<Resource> logo(){String logo=(String)negocio.datos().get("logo");return logo==null?ResponseEntity.notFound().build():imagenes.mostrarImagen(logo);}
 @GetMapping("/imagen/{id}") @Transactional(readOnly=true) public ResponseEntity<Resource> imagen(@PathVariable Integer id){var p=productos.findById(id).orElse(null);if(p==null||!p.isActivo()||!p.getCategoria().isActivo()||p.getImagen()==null)return ResponseEntity.notFound().build();return imagenes.mostrarImagen(p.getImagen());}
 @PostMapping("/pedido") @ResponseBody public ResponseEntity<?> pedido(@RequestParam String nombre,@RequestParam String telefono,@RequestParam String token,@RequestParam java.util.List<Integer> idProducto,@RequestParam java.util.List<Integer> cantidad,jakarta.servlet.http.HttpSession session){
 synchronized(session){
 if(!token.matches("[a-zA-Z0-9-]{16,80}")||idProducto.size()!=cantidad.size()||idProducto.size()>50)return ResponseEntity.badRequest().body(java.util.Map.of("error","Solicitud inválida"));
 if(token.equals(session.getAttribute("ultimoPedidoToken")))return ResponseEntity.ok(session.getAttribute("ultimoPedidoResultado"));
 Long anterior=(Long)session.getAttribute("ultimoPedidoTiempo");if(anterior!=null&&System.currentTimeMillis()-anterior<10000)return ResponseEntity.status(429).body(java.util.Map.of("error","Espere unos segundos"));
 try{var items=new java.util.ArrayList<pe.maxstore.dto.DetalleVentaDTO>();for(int i=0;i<idProducto.size();i++)items.add(new pe.maxstore.dto.DetalleVentaDTO(idProducto.get(i),cantidad.get(i)));var resultado=publico.registrar(nombre,telefono,items);session.setAttribute("ultimoPedidoToken",token);session.setAttribute("ultimoPedidoResultado",resultado);session.setAttribute("ultimoPedidoTiempo",System.currentTimeMillis());return ResponseEntity.ok(resultado);}catch(IllegalArgumentException|ArithmeticException|org.springframework.dao.DataIntegrityViolationException e){return ResponseEntity.badRequest().body(java.util.Map.of("error","Revise los datos y existencias del pedido"));}
 }}
}
