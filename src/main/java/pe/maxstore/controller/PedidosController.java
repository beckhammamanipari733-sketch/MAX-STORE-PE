package pe.maxstore.controller;
import pe.maxstore.model.*;
import pe.maxstore.service.*;
import pe.maxstore.dto.DetalleVentaDTO;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.*;
@Controller
@RequestMapping("/pedidos")
public class PedidosController {
 private final PedidoService pedidos; private final ClienteService clientes; private final ProductoService productos; private final UsuarioService usuarios;
 public PedidosController(PedidoService p,ClienteService c,ProductoService pr,UsuarioService u){pedidos=p;clientes=c;productos=pr;usuarios=u;}
 private void base(Model m,Authentication a,String titulo){m.addAttribute("username",a.getName());m.addAttribute("rol",a.getAuthorities().iterator().next().getAuthority().replace("ROLE_",""));m.addAttribute("modulo","pedidos");m.addAttribute("titulo",titulo);}
 @GetMapping("/pendientes") @ResponseBody public long pendientes(){return pedidos.listarPorEstado(Pedido.EstadoPedido.PENDIENTE).size();}
 @GetMapping public String lista(@RequestParam(required=false) Pedido.EstadoPedido estado,Model m,Authentication a){base(m,a,"Pedidos");m.addAttribute("pedidos",(estado==null?pedidos.listarTodos():pedidos.listarPorEstado(estado)).stream().sorted(Comparator.comparing(Pedido::getIdPedido).reversed()).toList());m.addAttribute("estados",Pedido.EstadoPedido.values());return "pedidos/lista";}
 @GetMapping("/nuevo") public String nuevo(Model m,Authentication a){base(m,a,"Nuevo pedido");m.addAttribute("clientes",clientes.listarActivos());m.addAttribute("productos",productos.listarActivos());return "pedidos/formulario";}
 @PostMapping("/guardar") public String guardar(@RequestParam Integer idCliente,@RequestParam List<Integer> idProducto,@RequestParam List<Integer> cantidad,@RequestParam(required=false) String observacion,Authentication a,RedirectAttributes r){try{if(idProducto.size()!=cantidad.size()||idProducto.size()>100)throw new IllegalArgumentException("Detalle inválido");List<DetalleVentaDTO> ds=new ArrayList<>();for(int i=0;i<idProducto.size();i++)ds.add(new DetalleVentaDTO(idProducto.get(i),cantidad.get(i)));var p=pedidos.registrarPedido(idCliente,usuarios.buscarPorUsername(a.getName()).getIdUsuario(),ds,observacion);return "redirect:/pedidos/"+p.getIdPedido();}catch(IllegalArgumentException|ArithmeticException|org.springframework.dao.DataIntegrityViolationException e){r.addFlashAttribute("mensajeError",e instanceof IllegalArgumentException?e.getMessage():"No se pudo guardar");return "redirect:/pedidos/nuevo";}}
 @GetMapping("/{id}") public String detalle(@PathVariable Integer id,Model m,Authentication a){base(m,a,"Detalle del pedido");var p=pedidos.buscarPorId(id);m.addAttribute("pedido",p);m.addAttribute("detalles",pedidos.detalleVisible(id));m.addAttribute("historial",pedidos.listarHistorial(id));m.addAttribute("pagos",new Venta.MetodoPago[]{Venta.MetodoPago.EFECTIVO, Venta.MetodoPago.YAPE});m.addAttribute("siguiente",switch(p.getEstado()){case PENDIENTE->"CONFIRMADO";case CONFIRMADO->"EN_PREPARACION";case EN_PREPARACION->"LISTO_PARA_RECOJO";case LISTO_PARA_RECOJO->"ENTREGADO";default->"";});return "pedidos/detalle";}
 @PostMapping("/{id}/estado") public String estado(@PathVariable Integer id,@RequestParam Pedido.EstadoPedido destino,@RequestParam(required=false) String motivo,@RequestParam(required=false) Venta.MetodoPago pago,Authentication a,RedirectAttributes r){try{pedidos.cambiarEstado(id,usuarios.buscarPorUsername(a.getName()).getIdUsuario(),destino,motivo,pago);r.addFlashAttribute("mensajeExito","Estado actualizado");}catch(IllegalArgumentException|org.springframework.dao.DataIntegrityViolationException e){r.addFlashAttribute("mensajeError",e instanceof IllegalArgumentException?e.getMessage():"Operación rechazada");}return "redirect:/pedidos/"+id;}
}
