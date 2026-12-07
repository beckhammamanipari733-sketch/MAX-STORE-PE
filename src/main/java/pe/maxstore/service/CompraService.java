package pe.maxstore.service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.maxstore.repository.ProductoRepository;
import java.math.BigDecimal;
import java.util.*;
@Service
public class CompraService {
 private final JdbcTemplate db; private final InventarioService inventario; private final ProductoRepository productos; private final AuditoriaService auditoria;
 public CompraService(JdbcTemplate db, InventarioService inventario, ProductoRepository productos, AuditoriaService auditoria){this.db=db;this.inventario=inventario;this.productos=productos;this.auditoria=auditoria;}
 public List<Map<String,Object>> proveedores(){return db.queryForList("SELECT * FROM proveedores ORDER BY nombre");}
 public List<Map<String,Object>> historial(){return db.queryForList("SELECT c.*, p.nombre AS proveedor, pr.nombre AS producto, c.cantidad*c.costo_unitario AS total FROM compras c JOIN proveedores p ON p.id_proveedor=c.id_proveedor JOIN productos pr ON pr.id_producto=c.id_producto ORDER BY c.id_compra DESC LIMIT 100");}
 @Transactional public void proveedor(String nombre,String ruc,String telefono,Integer usuario){
  nombre=nombre.trim();ruc=ruc.trim();telefono=telefono.trim();
  if(nombre.isEmpty()||nombre.length()>150||(!ruc.isEmpty()&&!ruc.matches("[0-9]{11}"))||telefono.length()>20)throw new IllegalArgumentException("Datos de proveedor invalidos");
  db.update("INSERT INTO proveedores(nombre,ruc,telefono) VALUES(?,?,?)",nombre,ruc.isEmpty()?null:ruc,telefono);auditoria.registrar(usuario,"REGISTRAR","PROVEEDORES",null,"Proveedor: "+nombre);
 }
 @Transactional public void recibir(Integer proveedor,Integer producto,Integer cantidad,BigDecimal costo,String referencia,Integer usuario){
  if(cantidad==null||cantidad<=0||costo==null||costo.signum()<0||costo.scale()>2||costo.compareTo(new BigDecimal("99999999.99"))>0||referencia.length()>100)throw new IllegalArgumentException("Cantidad, costo o referencia invalidos");
  if(db.queryForObject("SELECT COUNT(*) FROM proveedores WHERE id_proveedor=?",Integer.class,proveedor)==0)throw new IllegalArgumentException("Proveedor inexistente");
  var p=productos.buscarConBloqueo(producto).orElseThrow(()->new IllegalArgumentException("Producto inexistente"));
  if(!p.isActivo())throw new IllegalArgumentException("Producto inactivo");
  db.update("INSERT INTO compras(id_proveedor,id_producto,id_usuario,cantidad,costo_unitario,referencia) VALUES(?,?,?,?,?,?)",proveedor,producto,usuario,cantidad,costo,referencia);
  inventario.registrarEntrada(producto,usuario,cantidad,"Compra proveedor #"+proveedor+" "+referencia);
  auditoria.registrar(usuario,"REGISTRAR","COMPRAS",null,"Recepcion de "+cantidad+" unidades del producto "+producto);
 }
}
