
"use strict";

document.addEventListener("DOMContentLoaded", function () {

    /* =====================================
       BUSQUEDA Y FILTROS
       ===================================== */

    const buscador =
        document.getElementById("buscarCategoria");

    const filtroEstado =
        document.getElementById("filtroEstado");

    const tabla =
        document.getElementById("tablaCategorias");

    const filas =
        document.querySelectorAll(".category-row");

    const sinResultados =
        document.getElementById("sinResultados");

    function normalizarTexto(texto) {

        return texto
            .toLowerCase()
            .normalize("NFD")
            .replace(/[\u0300-\u036f]/g, "")
            .trim();

    }

    function filtrarCategorias() {

        if (!buscador || !filtroEstado || !tabla) {
            return;
        }

        const busqueda =
            normalizarTexto(buscador.value);

        const estadoSeleccionado =
            filtroEstado.value;

        let resultados = 0;

        filas.forEach(function (fila) {

            const nombre =
                fila.cells[1].textContent;

            const descripcion =
                fila.cells[2].textContent;

            const texto =
                normalizarTexto(
                    nombre + " " + descripcion
                );

            const estado =
                fila.dataset.estado;

            const coincideBusqueda =
                texto.includes(busqueda);

            const coincideEstado =
                estadoSeleccionado === "todos" ||
                estado === estadoSeleccionado;

            const mostrar =
                coincideBusqueda && coincideEstado;

            fila.hidden = !mostrar;

            if (mostrar) {
                resultados++;
            }

        });

        tabla.hidden = resultados === 0;

        if (sinResultados) {
            sinResultados.hidden = resultados !== 0;
        }

    }

    if (buscador) {

        buscador.addEventListener(
            "input",
            filtrarCategorias
        );

    }

    if (filtroEstado) {

        filtroEstado.addEventListener(
            "change",
            filtrarCategorias
        );

    }

    filtrarCategorias();

    /* =====================================
       CONFIRMACION DE ESTADOS
       ===================================== */

    const formulariosConfirmacion =
        document.querySelectorAll(".confirm-form");

    formulariosConfirmacion.forEach(function (formulario) {

        formulario.addEventListener("submit", function (evento) {

            const nombre =
                formulario.dataset.nombre;

            const accion =
                formulario.dataset.accion;

            let mensaje;

            if (accion === "desactivar") {

                mensaje =
                    '¿Deseas desactivar la categoría "' +
                    nombre +
                    '"?\n\nEl registro no será eliminado.';

            } else {

                mensaje =
                    '¿Deseas activar la categoría "' +
                    nombre +
                    '"?';

            }

            if (!window.confirm(mensaje)) {

                evento.preventDefault();

                return;

            }

            const boton =
                formulario.querySelector(
                    'button[type="submit"]'
                );

            if (boton) {
                boton.disabled = true;
            }

        });

    });

    /* =====================================
       CONTADORES DE CARACTERES
       ===================================== */

    const nombre =
        document.getElementById("nombre");

    const descripcion =
        document.getElementById("descripcion");

    const contadorNombre =
        document.getElementById("contadorNombre");

    const contadorDescripcion =
        document.getElementById("contadorDescripcion");

    function actualizarContador(campo, contador, limite) {

        if (!campo || !contador) {
            return;
        }

        contador.textContent =
            campo.value.length + "/" + limite;

        contador.classList.toggle(
            "text-warning",
            campo.value.length >= limite * 0.9
        );

    }

    if (nombre) {

        nombre.addEventListener("input", function () {

            nombre.setCustomValidity("");

            actualizarContador(
                nombre,
                contadorNombre,
                100
            );

        });

        actualizarContador(
            nombre,
            contadorNombre,
            100
        );

    }

    if (descripcion) {

        descripcion.addEventListener("input", function () {

            actualizarContador(
                descripcion,
                contadorDescripcion,
                255
            );

        });

        actualizarContador(
            descripcion,
            contadorDescripcion,
            255
        );

    }

    /* =====================================
       VALIDACION DEL FORMULARIO
       ===================================== */

    const categoriaForm =
        document.getElementById("categoriaForm");

    const guardarCategoria =
        document.getElementById("guardarCategoria");

    if (categoriaForm && nombre) {

        categoriaForm.addEventListener("submit", function (evento) {

            nombre.value = nombre.value.trim();

            if (descripcion) {
                descripcion.value =
                    descripcion.value.trim();
            }

            if (nombre.value.length === 0) {

                evento.preventDefault();

                nombre.setCustomValidity(
                    "Ingresa el nombre de la categoría."
                );

                nombre.reportValidity();

                return;

            }

            if (!categoriaForm.checkValidity()) {

                evento.preventDefault();

                categoriaForm.reportValidity();

                return;

            }

            if (guardarCategoria) {

                guardarCategoria.disabled = true;

                guardarCategoria.textContent =
                    "Guardando...";

                guardarCategoria.setAttribute(
                    "aria-busy",
                    "true"
                );

            }

        });

    }

    /* RESTAURAR BOTONES AL VOLVER A LA PAGINA */

    const textoOriginal =
        guardarCategoria
            ? guardarCategoria.textContent
            : "";

    window.addEventListener("pageshow", function () {

        if (guardarCategoria) {

            guardarCategoria.disabled = false;

            guardarCategoria.textContent =
                textoOriginal;

            guardarCategoria.removeAttribute(
                "aria-busy"
            );

        }

        formulariosConfirmacion.forEach(function (formulario) {

            const boton =
                formulario.querySelector(
                    'button[type="submit"]'
                );

            if (boton) {
                boton.disabled = false;
            }

        });

    });

});
