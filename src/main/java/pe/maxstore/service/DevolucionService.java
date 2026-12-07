package pe.maxstore.service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.*;
@Service
public class DevolucionService {
 private final JdbcTemplate db; private final InventarioService inventario; private final AuditoriaService auditoria;
 public DevolucionService(JdbcTemplate db,InventarioService inventario,AuditoriaService auditoria){this.db=db;this.inventario=inventario;this.auditoria=auditoria;}
 @Transactional(readOnly=true) public List<Map<String,Object>> historial(int venta){return db.queryForList("SELECT r.*,p.nombre FROM devoluciones r JOIN detalle_ventas d ON d.id_detalle_venta=r.id_detalle_venta JOIN productos p ON p.id_producto=d.id_producto WHERE d.id_venta=? ORDER BY r.id_devolucion DESC",venta);}
 @Transactional public void devolver(int venta,Integer detalle,int cantidad,boolean todo,int usuario,String motivo){
 if(motivo==null||motivo.isBlank()||motivo.length()>200)throw new IllegalArgumentException("Indique un motivo válido");
 var ventas=db.queryForList("SELECT estado,metodo_pago FROM ventas WHERE id_venta=? FOR UPDATE",venta);
 if(ventas.isEmpty()||!"REGISTRADA".equals(ventas.get(0).get("estado").toString()))throw new IllegalArgumentException("Venta no disponible para devolución");
 var cajas=db.queryForList("SELECT c.id_caja,c.id_usuario,c.cierre FROM caja_cobros p JOIN cajas c ON c.id_caja=p.id_caja WHERE p.id_venta=?",venta);
 if(cajas.isEmpty())throw new IllegalArgumentException("Venta sin cobro de caja registrado");
 int propietario=((Number)cajas.get(0).get("id_usuario")).intValue();
 db.queryForObject("SELECT id_usuario FROM usuarios WHERE id_usuario=? FOR UPDATE",Integer.class,propietario);
 int caja=((Number)cajas.get(0).get("id_caja")).intValue();
 if(db.queryForObject("SELECT COUNT(*) FROM cajas WHERE id_caja=? AND cierre IS NULL",Integer.class,caja)!=1)throw new IllegalArgumentException("La caja original debe estar abierta");
 var filas=db.queryForList("SELECT d.id_detalle_venta,d.id_producto,d.cantidad,d.precio_unitario,COALESCE((SELECT SUM(r.cantidad) FROM devoluciones r WHERE r.id_detalle_venta=d.id_detalle_venta),0) AS devuelto FROM detalle_ventas d WHERE d.id_venta=? ORDER BY d.id_producto",venta);
 boolean cambio=false;
 for(var f:filas){int id=((Number)f.get("id_detalle_venta")).intValue();if(!todo&&!Objects.equals(detalle,id))continue;int restante=((Number)f.get("cantidad")).intValue()-((Number)f.get("devuelto")).intValue();int n=todo?restante:cantidad;if(todo&&n==0)continue;if(n<=0||n>restante)throw new IllegalArgumentException("Cantidad supera el saldo disponible");BigDecimal importe=new BigDecimal(f.get("precio_unitario").toString()).multiply(BigDecimal.valueOf(n));inventario.registrarEntrada(((Number)f.get("id_producto")).intValue(),usuario,n,"Devolución venta "+venta);db.update("INSERT INTO devoluciones(id_detalle_venta,id_usuario,id_caja,cantidad,importe,motivo) VALUES(?,?,?,?,?,?)",id,usuario,caja,n,importe,motivo.trim());cambio=true;}
 if(!cambio)throw new IllegalArgumentException("No hay unidades para devolver");
 int saldo=db.queryForObject("SELECT COALESCE(SUM(d.cantidad-COALESCE((SELECT SUM(r.cantidad) FROM devoluciones r WHERE r.id_detalle_venta=d.id_detalle_venta),0)),0) FROM detalle_ventas d WHERE d.id_venta=?",Integer.class,venta);
 if(saldo==0)db.update("UPDATE ventas SET estado='ANULADA' WHERE id_venta=?",venta);
 auditoria.registrar(usuario,"DEVOLVER","VENTAS",venta,motivo.trim());
 }
}
