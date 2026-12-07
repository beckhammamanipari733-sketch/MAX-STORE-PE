
/* =========================================
   MAX-STORE PE
   MODULO DE PRODUCTOS
   ========================================= */

document.addEventListener("DOMContentLoaded", () => {

    inicializarContadores();
    inicializarCalculoGanancia();
    inicializarFormulario();
    inicializarConfirmaciones();
    inicializarFiltros();

});

/* =========================================
   CONTADORES DE CARACTERES
   ========================================= */

function inicializarContadores() {

    configurarContador(
        "codigo",
        "contadorCodigo",
        50
    );

    configurarContador(
        "nombre",
        "contadorNombre",
        150
    );

    configurarContador(
        "descripcion",
        "contadorDescripcion",
        2000
    );

}

function configurarContador(
    idCampo,
    idContador,
    maximo
) {

    const campo = document.getElementById(idCampo);
    const contador = document.getElementById(idContador);

    if (!campo || !contador) {
        return;
    }

    function actualizar() {

        const cantidad = campo.value.length;

        contador.textContent = `${cantidad}/${maximo}`;

        contador.classList.toggle(
            "text-warning",
            cantidad >= maximo * 0.9
        );

    }

    campo.addEventListener("input", actualizar);

    actualizar();

}

/* =========================================
   CALCULO DE GANANCIA
   ========================================= */

function inicializarCalculoGanancia() {

    const precioCompra =
        document.getElementById("precioCompra");

    const precioVenta =
        document.getElementById("precioVenta");

    const gananciaUnitaria =
        document.getElementById("gananciaUnitaria");

    const margenGanancia =
        document.getElementById("margenGanancia");

    const alertaPrecio =
        document.getElementById("alertaPrecio");

    if (!precioCompra
        || !precioVenta
        || !gananciaUnitaria
        || !margenGanancia
        || !alertaPrecio) {

        return;

    }

    const formatoMoneda = new Intl.NumberFormat("es-PE", {

        style: "currency",
        currency: "PEN",
        minimumFractionDigits: 2,
        maximumFractionDigits: 2

    });

    const formatoPorcentaje = new Intl.NumberFormat("es-PE", {

        minimumFractionDigits: 2,
        maximumFractionDigits: 2

    });

    function calcularGanancia() {

        const compra = precioCompra.valueAsNumber;
        const venta = precioVenta.valueAsNumber;

        if (!Number.isFinite(compra)
            || !Number.isFinite(venta)
            || compra < 0
            || venta < 0
            || !precioCompra.validity.valid
            || !precioVenta.validity.valid) {

            gananciaUnitaria.textContent = "—";
            margenGanancia.textContent = "—";

            gananciaUnitaria.classList.remove("negative-value");
            margenGanancia.classList.remove("negative-value");

            alertaPrecio.hidden = true;

            return;

        }

        const compraCentimos = Math.round(compra * 100);
        const ventaCentimos = Math.round(venta * 100);

        const gananciaCentimos =
            ventaCentimos - compraCentimos;

        const ganancia = gananciaCentimos / 100;

        gananciaUnitaria.textContent =
            formatoMoneda.format(ganancia);

        if (ventaCentimos > 0) {

            const margen =
                (gananciaCentimos / ventaCentimos) * 100;

            margenGanancia.textContent =
                formatoPorcentaje.format(margen) + "%";

        } else {

            margenGanancia.textContent = "—";

        }

        const perdida = gananciaCentimos < 0;

        gananciaUnitaria.classList.toggle(
            "negative-value",
            perdida
        );

        margenGanancia.classList.toggle(
            "negative-value",
            perdida
        );

        alertaPrecio.hidden = !perdida;

    }

    precioCompra.addEventListener(
        "input",
        calcularGanancia
    );

    precioVenta.addEventListener(
        "input",
        calcularGanancia
    );

    calcularGanancia();

}

/* =========================================
   FORMULARIO DE PRODUCTOS
   ========================================= */

function inicializarFormulario() {

    const formulario =
        document.getElementById("productoForm");

    const botonGuardar =
        document.getElementById("guardarProducto");

    if (!formulario || !botonGuardar) {
        return;
    }

    const textoOriginal =
        botonGuardar.textContent.trim();

    const codigo = document.getElementById("codigo");
    const nombre = document.getElementById("nombre");

    const descripcion =
        document.getElementById("descripcion");

    [codigo, nombre].forEach(campo => {

        if (!campo) {
            return;
        }

        campo.addEventListener("input", () => {

            campo.setCustomValidity("");

        });

    });

    formulario.addEventListener("submit", evento => {

        if (codigo) {
            codigo.value = codigo.value.trim();
        }

        if (nombre) {
            nombre.value = nombre.value.trim();
        }

        if (descripcion) {
            descripcion.value = descripcion.value.trim();
        }

        if (codigo && codigo.value === "") {

            codigo.setCustomValidity(
                "Ingresa el código del producto."
            );

        }

        if (nombre && nombre.value === "") {

            nombre.setCustomValidity(
                "Ingresa el nombre del producto."
            );

        }

        if (!formulario.checkValidity()) {

            evento.preventDefault();

            formulario.reportValidity();

            return;

        }

        botonGuardar.disabled = true;

        botonGuardar.textContent = "Guardando...";

        botonGuardar.setAttribute(
            "aria-busy",
            "true"
        );

    });

    window.addEventListener("pageshow", () => {

        botonGuardar.disabled = false;

        botonGuardar.textContent = textoOriginal;

        botonGuardar.removeAttribute("aria-busy");

    });

}

/* =========================================
   ACTIVAR Y DESACTIVAR PRODUCTOS
   ========================================= */

function inicializarConfirmaciones() {

    const formularios = document.querySelectorAll(
        ".confirm-product-form"
    );

    formularios.forEach(formulario => {

        const boton = formulario.querySelector(
            'button[type="submit"]'
        );

        const textoOriginal =
            boton ? boton.textContent.trim() : "";

        formulario.addEventListener("submit", evento => {

            const nombre =
                formulario.dataset.nombre || "este producto";

            const accion =
                formulario.dataset.accion || "modificar";

            let mensaje =
                `¿Estás seguro de ${accion} "${nombre}"?`;

            if (accion === "desactivar") {

                mensaje +=
                    "\n\nEl producto no se eliminará de la base de datos.";

            }

            const confirmado = window.confirm(mensaje);

            if (!confirmado) {

                evento.preventDefault();

                return;

            }

            if (boton) {

                boton.disabled = true;

                boton.textContent = "Procesando...";

                boton.setAttribute("aria-busy", "true");

            }

        });

        window.addEventListener("pageshow", () => {

            if (boton) {

                boton.disabled = false;

                boton.textContent = textoOriginal;

                boton.removeAttribute("aria-busy");

            }

        });

    });

}

/* =========================================
   FILTROS DE PRODUCTOS
   ========================================= */

function inicializarFiltros() {

    const formulario =
        document.getElementById("filtroProductos");

    const busqueda =
        document.getElementById("busqueda");

    if (!formulario) {
        return;
    }

    formulario.addEventListener("submit", () => {

        if (busqueda) {

            busqueda.value = busqueda.value.trim();

        }

    });

}

// Enviar el token CSRF en cabecera antes de procesar multipart.
document.addEventListener('DOMContentLoaded', () => {
 const f=document.getElementById('productoForm'), a=document.getElementById('archivoImagen'), v=document.getElementById('vistaImagen'), e=document.getElementById('eliminarImagen');
 if(!f||!a) return;
 const original=v.getAttribute('src'); let url; let busy=false; let synthetic=false;
 const status=document.getElementById('imagenEstado'); const zone=a.closest('.image-placeholder');
 async function convert(file){if(busy||!file)return;busy=true;status.textContent='Procesando imagen...';a.setCustomValidity('Procesando imagen');try{if(file.size>30*1024*1024||/svg/i.test(file.type)||/\.svg$/i.test(file.name))throw Error('Formato no permitido o archivo demasiado grande');const bitmap=await createImageBitmap(file);try{const scale=Math.min(1,1600/Math.max(bitmap.width,bitmap.height));const canvas=document.createElement('canvas');canvas.width=Math.max(1,Math.round(bitmap.width*scale));canvas.height=Math.max(1,Math.round(bitmap.height*scale));const ctx=canvas.getContext('2d');ctx.fillStyle='#fff';ctx.fillRect(0,0,canvas.width,canvas.height);ctx.drawImage(bitmap,0,0,canvas.width,canvas.height);const blob=await new Promise(resolve=>canvas.toBlob(resolve,'image/jpeg',0.85));if(!blob||blob.size>5*1024*1024)throw Error('No se pudo convertir la imagen');const dt=new DataTransfer();dt.items.add(new File([blob],'producto.jpg',{type:'image/jpeg'}));a.files=dt.files;synthetic=true;a.dispatchEvent(new Event('change'));synthetic=false;status.textContent='Imagen lista para guardar';}finally{bitmap.close();}}catch(err){a.value='';synthetic=true;a.dispatchEvent(new Event('change'));synthetic=false;status.textContent='No se pudo leer la imagen. Selecciona otro archivo.';}finally{busy=false;a.setCustomValidity('');}}
 a.addEventListener('change',ev=>{if(!synthetic&&a.files[0]){ev.stopImmediatePropagation();convert(a.files[0]);}},true);
 zone.addEventListener('dragover',ev=>ev.preventDefault());zone.addEventListener('drop',ev=>{ev.preventDefault();convert(ev.dataTransfer.files[0]);});
 document.addEventListener('paste',ev=>{const item=Array.from(ev.clipboardData?.items||[]).find(x=>x.kind==='file'&&x.type.startsWith('image/'));if(item){ev.preventDefault();convert(item.getAsFile());}});
 f.addEventListener('submit',ev=>{if(busy){ev.preventDefault();ev.stopImmediatePropagation();}},true);
 a.addEventListener('change',()=>{if(url) URL.revokeObjectURL(url); const file=a.files[0]; a.setCustomValidity(file&&file.size>5*1024*1024?'Máximo 5 MB':''); if(file){if(e)e.checked=false;url=URL.createObjectURL(file);v.src=url;v.hidden=false;}else{if(original)v.src=original;else v.removeAttribute('src');v.hidden=!original;}});
 if(e)e.addEventListener('change',()=>{if(e.checked){a.value='';a.dispatchEvent(new Event('change'));v.hidden=true;}else v.hidden=!original;});
 f.addEventListener('submit',async ev=>{if(ev.defaultPrevented)return;ev.preventDefault();const b=document.getElementById('guardarProducto');try{const data=new FormData(f);const token=data.get('_csrf');if(!token)throw Error('Token de seguridad no disponible');const response=await fetch(f.action,{method:'POST',body:data,headers:{'X-CSRF-TOKEN':token},credentials:'same-origin'});if(response.redirected){location.assign(response.url);return;}if(!response.ok)throw Error('No se pudo guardar (HTTP '+response.status+')');const html=await response.text();document.open();document.write(html);document.close();}catch(err){alert(err.message);b.disabled=false;b.textContent='Guardar';b.removeAttribute('aria-busy');}});
});
