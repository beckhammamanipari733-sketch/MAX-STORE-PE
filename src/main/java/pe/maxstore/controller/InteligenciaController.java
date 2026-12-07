package pe.maxstore.controller;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import pe.maxstore.service.ExportacionXlsx;

@Controller
@RequestMapping("/admin/inteligencia")
public class InteligenciaController {
 private final JdbcTemplate db;
 public InteligenciaController(JdbcTemplate db){this.db=db;}
 public record Fila(String codigo,String nombre,String categoria,long stock,long minimo,long unidades,long comprar,String dias,String prioridad){}
 private List<Fila> datos(LocalDate inicio,LocalDate fin,String categoria,String buscar,int cobertura){
  long dias=ChronoUnit.DAYS.between(inicio,fin)+1;
  if(dias<1||dias>367||fin.isAfter(LocalDate.now(ZoneId.of("America/Lima")))||cobertura<1||cobertura>90)throw new IllegalArgumentException("Seleccione fechas válidas (máximo 367 días) y cobertura de 1 a 90 días.");
  return db.query("""
   SELECT p.codigo,p.nombre,c.nombre categoria,p.stock,p.stock_minimo,COALESCE(s.unidades,0) unidades
   FROM productos p JOIN categorias c ON c.id_categoria=p.id_categoria
   LEFT JOIN (SELECT d.id_producto,SUM(GREATEST(0,d.cantidad-COALESCE(r.devuelto,0))) unidades
     FROM ventas v JOIN detalle_ventas d ON d.id_venta=v.id_venta
     LEFT JOIN (SELECT id_detalle_venta,SUM(cantidad) devuelto FROM devoluciones GROUP BY id_detalle_venta) r ON r.id_detalle_venta=d.id_detalle_venta
     WHERE v.estado='REGISTRADA' AND v.fecha_venta>=? AND v.fecha_venta<? GROUP BY d.id_producto) s ON s.id_producto=p.id_producto
   WHERE p.activo=1 AND c.activo=1 AND (?='' OR c.nombre=?) AND (?='' OR LOCATE(LOWER(?),LOWER(CONCAT(p.codigo,' ',p.nombre)))>0)
   """,(rs,n)->{
    long stock=rs.getLong("stock"),min=rs.getLong("stock_minimo"),u=rs.getLong("unidades");
    long objetivo=Math.max(min+1,(long)Math.ceil((double)u/dias*cobertura));
    long compra=Math.max(0,objetivo-stock);
    double restante=u>0?(double)stock*dias/u:Double.POSITIVE_INFINITY;
    String prioridad=stock==0?"Agotado":stock<=min?"Stock bajo":restante<=cobertura?"Previsión":"Normal";
    return new Fila(rs.getString("codigo"),rs.getString("nombre"),rs.getString("categoria"),stock,min,u,compra,u==0?"Sin datos":String.format(Locale.ROOT,"%.1f",restante),prioridad);
   },inicio.atStartOfDay(),fin.plusDays(1).atStartOfDay(),categoria,categoria,buscar,buscar);
 }
 private List<Fila> reposicion(List<Fila> filas){return filas.stream().filter(f->f.comprar()>0).sorted(Comparator.comparingInt((Fila f)->f.stock()==0?0:f.stock()<=f.minimo()?1:2).thenComparing(Comparator.comparingLong(Fila::unidades).reversed()).thenComparing(Fila::nombre)).toList();}
 @GetMapping public String pantalla(@RequestParam(required=false) LocalDate inicio,@RequestParam(required=false) LocalDate fin,@RequestParam(defaultValue="") String categoria,@RequestParam(defaultValue="") String buscar,@RequestParam(defaultValue="14") int cobertura,@RequestParam(defaultValue="1") int pagina,Model m,Authentication a){
  LocalDate hoy=LocalDate.now(ZoneId.of("America/Lima"));if(fin==null)fin=hoy;if(inicio==null)inicio=fin.minusDays(6);
  m.addAttribute("username",a.getName());m.addAttribute("rol","ADMINISTRADOR");m.addAttribute("modulo","inteligencia");m.addAttribute("titulo","Inteligencia comercial");m.addAttribute("hoy",hoy);m.addAttribute("inicio",inicio);m.addAttribute("fin",fin);m.addAttribute("categoria",categoria);m.addAttribute("buscar",buscar);m.addAttribute("cobertura",cobertura);
  m.addAttribute("categorias",db.queryForList("SELECT nombre FROM categorias WHERE activo=1 ORDER BY nombre",String.class));
  try{var filas=datos(inicio,fin,categoria,buscar,cobertura);var ranking=filas.stream().filter(f->f.unidades()>0).sorted(Comparator.comparingLong(Fila::unidades).reversed().thenComparing(Fila::nombre)).limit(10).toList();var rep=reposicion(filas);int paginas=Math.max(1,(rep.size()+24)/25);pagina=Math.max(1,Math.min(pagina,paginas));
   m.addAttribute("ranking",ranking);m.addAttribute("maximo",ranking.isEmpty()?1:ranking.get(0).unidades());m.addAttribute("agotados",filas.stream().filter(f->f.stock()==0).count());m.addAttribute("bajos",filas.stream().filter(f->f.stock()>0&&f.stock()<=f.minimo()).count());m.addAttribute("sinVentas",filas.stream().filter(f->f.unidades()==0).count());m.addAttribute("totalRepo",rep.size());m.addAttribute("reposicion",rep.subList(Math.min(rep.size(),(pagina-1)*25),Math.min(rep.size(),pagina*25)));m.addAttribute("pagina",pagina);m.addAttribute("paginas",paginas);m.addAttribute("lentos",filas.stream().filter(f->f.stock()>0).sorted(Comparator.comparingLong(Fila::unidades).thenComparing(Fila::nombre)).limit(15).toList());
  }catch(IllegalArgumentException e){m.addAttribute("error",e.getMessage());}return "inteligencia/index";
 }
 @GetMapping("/exportar") public ResponseEntity<byte[]> exportar(@RequestParam LocalDate inicio,@RequestParam LocalDate fin,@RequestParam(defaultValue="") String categoria,@RequestParam(defaultValue="") String buscar,@RequestParam(defaultValue="14") int cobertura){try{List<List<String>> filas=new ArrayList<>();filas.add(List.of("Código","Producto","Categoría","Stock actual","Mínimo","Ventas netas","Compra sugerida","Días estimados","Prioridad"));for(var f:reposicion(datos(inicio,fin,categoria,buscar,cobertura)))filas.add(List.of(f.codigo(),f.nombre(),f.categoria(),""+f.stock(),""+f.minimo(),""+f.unidades(),""+f.comprar(),f.dias(),f.prioridad()));return ResponseEntity.ok().header("Content-Disposition","attachment; filename=reposicion.xlsx").contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")).body(ExportacionXlsx.generar(filas));}catch(IllegalArgumentException e){return ResponseEntity.badRequest().build();}}
}
