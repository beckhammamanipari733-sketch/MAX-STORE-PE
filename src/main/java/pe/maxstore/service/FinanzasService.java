package pe.maxstore.service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
@Service
public class FinanzasService {
 private final JdbcTemplate db; private final AuditoriaService auditoria;
 public FinanzasService(JdbcTemplate db, AuditoriaService auditoria){this.db=db;this.auditoria=auditoria;}
 @Transactional(readOnly=true) public Map<String,Object> resumen(LocalDate desde,LocalDate hasta){
  var a=desde.atStartOfDay();var b=hasta.plusDays(1).atStartOfDay();
  Map<String,Object> m=new LinkedHashMap<>();
  m.putAll(db.queryForMap("SELECT COALESCE(SUM(total-COALESCE((SELECT SUM(r.importe) FROM devoluciones r JOIN detalle_ventas d ON d.id_detalle_venta=r.id_detalle_venta WHERE d.id_venta=ventas.id_venta),0)),0) AS ventas, COALESCE(SUM(igv_comprobante-ROUND(COALESCE((SELECT SUM(r.importe) FROM devoluciones r JOIN detalle_ventas d ON d.id_detalle_venta=r.id_detalle_venta WHERE d.id_venta=ventas.id_venta),0)*18/118,2)),0) AS igv FROM ventas WHERE estado='REGISTRADA' AND fecha_venta>=? AND fecha_venta<?",a,b));
  m.putAll(db.queryForMap("SELECT COALESCE(SUM(CASE WHEN d.costo_unitario_historico IS NOT NULL THEN d.subtotal-COALESCE((SELECT SUM(r.importe) FROM devoluciones r WHERE r.id_detalle_venta=d.id_detalle_venta),0) ELSE 0 END),0) AS ingreso_con_costo, COALESCE(SUM((d.cantidad-COALESCE((SELECT SUM(r.cantidad) FROM devoluciones r WHERE r.id_detalle_venta=d.id_detalle_venta),0))*d.costo_unitario_historico),0) AS costo, COUNT(CASE WHEN d.costo_unitario_historico IS NULL THEN 1 END) AS sin_costo FROM detalle_ventas d JOIN ventas v ON v.id_venta=d.id_venta WHERE v.estado='REGISTRADA' AND v.fecha_venta>=? AND v.fecha_venta<?",a,b));
  m.put("gastos",db.queryForObject("SELECT COALESCE(SUM(monto),0) FROM gastos WHERE fecha>=? AND fecha<?",BigDecimal.class,a,b));
  m.put("compras",db.queryForObject("SELECT COALESCE(SUM(cantidad*costo_unitario),0) FROM compras WHERE fecha>=? AND fecha<?",BigDecimal.class,a,b));
  m.put("margen",new BigDecimal(m.get("ingreso_con_costo").toString()).subtract(new BigDecimal(m.get("costo").toString())));
  return m;
 }
 @Transactional(readOnly=true) public List<Map<String,Object>> gastos(LocalDate desde,LocalDate hasta){return db.queryForList("SELECT g.*,u.username FROM gastos g JOIN usuarios u ON u.id_usuario=g.id_usuario WHERE g.fecha>=? AND g.fecha<? ORDER BY g.id_gasto DESC LIMIT 200",desde.atStartOfDay(),hasta.plusDays(1).atStartOfDay());}
 @Transactional public void registrar(String concepto,BigDecimal monto,Integer usuario){concepto=concepto.trim();if(concepto.isEmpty()||concepto.length()>150||monto.signum()<=0||monto.scale()>2||monto.compareTo(new BigDecimal("9999999999.99"))>0)throw new IllegalArgumentException("Concepto o monto invalido");db.update("INSERT INTO gastos(id_usuario,concepto,monto) VALUES(?,?,?)",usuario,concepto,monto);auditoria.registrar(usuario,"REGISTRAR","GASTOS",null,"Gasto: "+concepto+" S/ "+monto);}
}
