package pe.maxstore.service;
import pe.maxstore.model.Producto;
import pe.maxstore.repository.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.util.*;
import java.util.zip.*;
import java.io.*;
import java.math.BigDecimal;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;

@Service
public class ImportacionProductosService {
 public static final List<String> CABECERA=List.of("codigo","nombre","categoria","costo","precio","stock","stock_minimo","precio_6","precio_12","precio_caja","unidades_caja");
 private final ProductoService productos; private final CategoriaService categorias; private final InventarioService inventario; private final ProductoRepository repo;
 public ImportacionProductosService(ProductoService p,CategoriaService c,InventarioService i,ProductoRepository r){productos=p;categorias=c;inventario=i;repo=r;}
 private static Document xml(byte[] b)throws Exception{var f=DocumentBuilderFactory.newInstance();f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);f.setExpandEntityReferences(false);return f.newDocumentBuilder().parse(new ByteArrayInputStream(b));}
 private static String text(Element e,String tag){var n=e.getElementsByTagName(tag);return n.getLength()==0?"":n.item(0).getTextContent();}
 private static String rich(Element e){var n=e.getElementsByTagName("t");var s=new StringBuilder();for(int i=0;i<n.getLength();i++)s.append(n.item(i).getTextContent());return s.toString();}
 private static List<String[]> leer(MultipartFile archivo)throws Exception{
  if(archivo.isEmpty()||archivo.getSize()>5_000_000)throw new IllegalArgumentException("Archivo vacio o mayor a 5 MB");
  Map<String,byte[]> partes=new HashMap<>();int total=0, entradas=0;
  try(var z=new ZipInputStream(archivo.getInputStream())){ZipEntry e;while((e=z.getNextEntry())!=null){if(++entradas>2000)throw new IllegalArgumentException("Archivo demasiado complejo");byte[] b=z.readNBytes(12_000_001-total);total+=b.length;if(total>12_000_000)throw new IllegalArgumentException("Archivo expandido demasiado grande");if(e.getName().equals("xl/worksheets/sheet1.xml")||e.getName().equals("xl/sharedStrings.xml"))partes.put(e.getName(),b);}}
  List<String> shared=new ArrayList<>();if(partes.containsKey("xl/sharedStrings.xml")){var n=xml(partes.get("xl/sharedStrings.xml")).getElementsByTagName("si");for(int i=0;i<n.getLength();i++)shared.add(rich((Element)n.item(i)));}
  if(!partes.containsKey("xl/worksheets/sheet1.xml"))throw new IllegalArgumentException("Use la plantilla XLSX");
  var rows=xml(partes.get("xl/worksheets/sheet1.xml")).getElementsByTagName("row");if(rows.getLength()>5001)throw new IllegalArgumentException("Maximo 5000 filas por archivo");List<String[]> result=new ArrayList<>();
  for(int i=0;i<rows.getLength();i++){String[] a=new String[11];Arrays.fill(a,"");var cells=((Element)rows.item(i)).getElementsByTagName("c");int col=0;for(int j=0;j<cells.getLength();j++){Element c=(Element)cells.item(j);String ref=c.getAttribute("r");if(!ref.isEmpty()){col=0;for(char ch:ref.toCharArray()){if(ch<'A'||ch>'Z')break;col=col*26+ch-'A'+1;}col--; }if(col>=0&&col<11){if(c.getElementsByTagName("f").getLength()>0)throw new IllegalArgumentException("No se admiten formulas");String v=text(c,"v");if("s".equals(c.getAttribute("t")))v=shared.get(Integer.parseInt(v));else if("inlineStr".equals(c.getAttribute("t")))v=rich(c);a[col]=v.trim();}col++;}if(Arrays.stream(a).anyMatch(s->!s.isBlank()))result.add(a);}
  return result;
 }
 private static BigDecimal dinero(String s){return new BigDecimal(s).setScale(2,java.math.RoundingMode.UNNECESSARY);}
 private static BigDecimal opcional(String s){return s.isBlank()?null:dinero(s);}
 @Transactional(rollbackFor=Exception.class)
 public int importar(MultipartFile archivo,Integer usuario)throws Exception{
  var filas=leer(archivo);if(filas.size()<2||!Arrays.asList(filas.getFirst()).equals(CABECERA))throw new IllegalArgumentException("Cabecera incorrecta o archivo sin productos");
  Map<String,Integer> cats=new HashMap<>();for(var c:categorias.listarActivas())cats.put(c.getNombre().toLowerCase(Locale.ROOT),c.getIdCategoria());Set<String> codigos=new HashSet<>();int n=0;
  for(int i=1;i<filas.size();i++){var a=filas.get(i);try{if(!codigos.add(a[0].toLowerCase(Locale.ROOT))||repo.existsByCodigo(a[0]))throw new IllegalArgumentException("Codigo duplicado: "+a[0]);Integer cat=cats.get(a[2].toLowerCase(Locale.ROOT));if(cat==null)throw new IllegalArgumentException("Categoria activa no encontrada");int stock=Integer.parseInt(a[5]);if(stock<0)throw new IllegalArgumentException("Stock negativo");Producto p=new Producto();p.setCodigo(a[0]);p.setNombre(a[1]);p.setPrecioCompra(dinero(a[3]));p.setPrecioVenta(dinero(a[4]));p.setStockMinimo(a[6].isBlank()?5:Integer.parseInt(a[6]));p.setPrecioMediaDocena(opcional(a[7]));p.setPrecioDocena(opcional(a[8]));p.setPrecioCaja(opcional(a[9]));p.setUnidadesCaja(a[10].isBlank()?null:Integer.valueOf(a[10]));var nuevo=productos.registrar(p,cat);if(stock>0)inventario.registrarEntrada(nuevo.getIdProducto(),usuario,stock,"Importacion XLSX");n++;}catch(RuntimeException e){throw new IllegalArgumentException("Registro "+i+": "+(e instanceof IllegalArgumentException?e.getMessage():"datos invalidos"),e);}}
  return n;
 }
}
