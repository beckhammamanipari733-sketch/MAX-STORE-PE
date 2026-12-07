package pe.maxstore.service;
import pe.maxstore.model.*; import pe.maxstore.dto.DetalleVentaDTO; import java.util.*; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
@Service public class PedidoPublicoService {
 private final ClienteService clientes; private final PedidoService pedidos;
 public PedidoPublicoService(ClienteService c, PedidoService p){clientes=c;pedidos=p;}
 @Transactional public Map<String,Object> registrar(String nombre,String telefono,List<DetalleVentaDTO> items){
 if(nombre==null||nombre.isBlank()||nombre.length()>200||telefono==null||!telefono.matches("[0-9]{9}" )||items==null||items.isEmpty()||items.size()>50)throw new IllegalArgumentException("Datos de pedido inválidos");
 for(var d:items)if(d==null||d.getCantidad()==null||d.getCantidad()<1||d.getCantidad()>1000)throw new IllegalArgumentException("Cantidad inválida");
 Cliente c=new Cliente();c.setNombreCompleto(nombre.trim());c.setTelefono(telefono);c=clientes.registrar(c);
 Pedido p=pedidos.registrarPedido(c.getIdCliente(),null,items,"Pedido desde catálogo web; contacto: "+telefono+"; cliente: "+nombre.trim());
 return Map.of("codigo",p.getCodigoPedido(),"total",p.getTotal());
 }
}
