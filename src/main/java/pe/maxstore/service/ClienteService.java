
package pe.maxstore.service;

import pe.maxstore.model.Cliente;
import pe.maxstore.repository.ClienteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ClienteService {

    private final ClienteRepository clienteRepository;

    public ClienteService(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    public java.util.Optional<Cliente> buscarDocumento(Cliente.TipoDocumento tipo, String numero) {
        return clienteRepository.findByTipoDocumentoAndNumeroDocumento(tipo, numero);
    }

    public List<Cliente> listarTodos() {
        return clienteRepository.findAll();
    }

    public List<Cliente> listarActivos() {
        return clienteRepository.findByActivoTrue();
    }

    public Cliente buscarPorId(Integer idCliente) {
        return clienteRepository.findById(idCliente)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Cliente no encontrado"
                ));
    }

    public List<Cliente> buscarPorNombre(String nombre) {

        if (nombre == null || nombre.isBlank()) {
            return listarActivos();
        }

        return clienteRepository
                .findByNombreCompletoContainingIgnoreCaseAndActivoTrue(
                        nombre.trim()
                );
    }

    @Transactional
    public Cliente registrar(Cliente datos) {

        validarDatos(datos, null);

        Cliente cliente = new Cliente();

        copiarDatos(datos, cliente);
        cliente.setActivo(true);

        return clienteRepository.save(cliente);
    }

    @Transactional
    public Cliente actualizar(Integer idCliente, Cliente datos) {

        Cliente cliente = buscarPorId(idCliente);

        validarDatos(datos, idCliente);
        copiarDatos(datos, cliente);

        return clienteRepository.save(cliente);
    }

    @Transactional
    public void desactivar(Integer idCliente) {

        Cliente cliente = buscarPorId(idCliente);

        cliente.setActivo(false);

        clienteRepository.save(cliente);
    }

    @Transactional
    public void activar(Integer idCliente) {

        Cliente cliente = buscarPorId(idCliente);

        cliente.setActivo(true);

        clienteRepository.save(cliente);
    }

    private void copiarDatos(Cliente origen, Cliente destino) {

        destino.setTipoDocumento(origen.getTipoDocumento());

        destino.setNumeroDocumento(
                limpiar(origen.getNumeroDocumento())
        );

        destino.setNombreCompleto(
                origen.getNombreCompleto().trim()
        );

        destino.setTelefono(limpiar(origen.getTelefono()));
        destino.setCorreo(limpiar(origen.getCorreo()));
        destino.setDireccion(limpiar(origen.getDireccion()));
    }

    private void validarDatos(Cliente cliente, Integer idCliente) {

        if (cliente == null) {
            throw new IllegalArgumentException(
                    "Los datos del cliente son obligatorios"
            );
        }

        String nombre = limpiar(cliente.getNombreCompleto());

        if (nombre == null || nombre.length() > 200) {
            throw new IllegalArgumentException(
                    "El nombre es obligatorio y admite hasta 200 caracteres"
            );
        }

        String documento = limpiar(cliente.getNumeroDocumento());

        Cliente.TipoDocumento tipo = cliente.getTipoDocumento();

        if ((tipo == null) != (documento == null)) {
            throw new IllegalArgumentException(
                    "Debe indicar el tipo y numero de documento"
            );
        }

        if (documento != null) {

            if (documento.length() > 20) {
                throw new IllegalArgumentException(
                        "El documento no puede superar los 20 caracteres"
                );
            }

            if (tipo == Cliente.TipoDocumento.DNI
                    && !documento.matches("[0-9]{8}")) {

                throw new IllegalArgumentException(
                        "El DNI debe contener 8 digitos"
                );
            }

            if (tipo == Cliente.TipoDocumento.RUC
                    && !documento.matches("[0-9]{11}")) {

                throw new IllegalArgumentException(
                        "El RUC debe contener 11 digitos"
                );
            }

            clienteRepository
                    .findByTipoDocumentoAndNumeroDocumento(tipo, documento)
                    .ifPresent(existente -> {

                        if (!existente.getIdCliente().equals(idCliente)) {
                            throw new IllegalArgumentException(
                                    "Ya existe un cliente con ese documento"
                            );
                        }
                    });
        }

        validarLongitud(cliente.getTelefono(), 20, "Telefono");
        validarLongitud(cliente.getCorreo(), 150, "Correo");
        validarLongitud(cliente.getDireccion(), 255, "Direccion");

        String correo = limpiar(cliente.getCorreo());

        if (correo != null
                && !correo.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

            throw new IllegalArgumentException(
                    "El correo electronico no es valido"
            );
        }
    }

    private void validarLongitud(
            String valor,
            int maximo,
            String campo
    ) {

        valor = limpiar(valor);

        if (valor != null && valor.length() > maximo) {
            throw new IllegalArgumentException(
                    campo + " no puede superar los "
                            + maximo + " caracteres"
            );
        }
    }

    private String limpiar(String valor) {

        if (valor == null || valor.isBlank()) {
            return null;
        }

        return valor.trim();
    }
}
