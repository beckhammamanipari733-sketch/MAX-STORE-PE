
/* =========================================
   MAX-STORE PE
   NAVEGACION GENERAL DEL SISTEMA
   ========================================= */

"use strict";

document.addEventListener("DOMContentLoaded", () => {

    const body = document.body;

    const sidebar = document.getElementById("sidebar");

    const sidebarToggle =
        document.getElementById("sidebarToggle");

    const sidebarOverlay =
        document.getElementById("sidebarOverlay");

    const currentDate =
        document.getElementById("currentDate");

    const mobileMedia =
        window.matchMedia("(max-width: 768px)");

    const storageKey = "maxstore.sidebar.collapsed";

    /* =====================================
       PREFERENCIAS DEL MENU
       ===================================== */

    function obtenerPreferencia() {

        try {

            return localStorage.getItem(storageKey) === "true";

        } catch (error) {

            return false;

        }
    }

    function guardarPreferencia(collapsed) {

        try {

            localStorage.setItem(
                storageKey,
                String(collapsed)
            );

        } catch (error) {

            // El menu funciona aunque no exista almacenamiento.

        }
    }

    /* =====================================
       DETECTAR DISPOSITIVO
       ===================================== */

    function esMovil() {

        return mobileMedia.matches;

    }

    /* =====================================
       ACCESIBILIDAD DEL MENU
       ===================================== */

    function actualizarEstadoMenu() {

        if (!sidebarToggle || !sidebar) {

            return;

        }

        const expandido = esMovil()

            ? body.classList.contains("sidebar-open")

            : !body.classList.contains("sidebar-collapsed");

        sidebarToggle.setAttribute(
            "aria-expanded",
            String(expandido)
        );

        sidebarToggle.setAttribute(
            "aria-label",
            expandido ? "Cerrar menu" : "Abrir menu"
        );

        sidebar.inert = esMovil() && !expandido;

    }

    /* =====================================
       CERRAR MENU MOVIL
       ===================================== */

    function cerrarMenuMovil(devolverFoco = false) {

        body.classList.remove("sidebar-open");

        actualizarEstadoMenu();

        if (devolverFoco && sidebarToggle) {

            sidebarToggle.focus();

        }
    }

    /* =====================================
       ABRIR O CONTRAER MENU
       ===================================== */

    function alternarMenu() {

        if (esMovil()) {

            body.classList.toggle("sidebar-open");

        } else {

            const collapsed = body.classList.toggle(
                "sidebar-collapsed"
            );

            guardarPreferencia(collapsed);

        }

        actualizarEstadoMenu();

        if (
            esMovil() &&
            body.classList.contains("sidebar-open")
        ) {

            sidebar?.querySelector("a")?.focus();

        }
    }

    /* =====================================
       CONFIGURACION INICIAL
       ===================================== */

    if (obtenerPreferencia()) {

        body.classList.add("sidebar-collapsed");

    }

    actualizarEstadoMenu();

    /* =====================================
       EVENTOS DEL MENU
       ===================================== */

    if (sidebarToggle) {

        sidebarToggle.addEventListener(
            "click",
            alternarMenu
        );

    }

    if (sidebarOverlay) {

        sidebarOverlay.addEventListener("click", () => {

            cerrarMenuMovil(true);

        });

    }

    document.addEventListener("keydown", (event) => {

        if (
            event.key === "Escape" &&
            body.classList.contains("sidebar-open")
        ) {

            cerrarMenuMovil(true);

        }
    });

    /* =====================================
       CAMBIO DE TAMANO DE PANTALLA
       ===================================== */

    mobileMedia.addEventListener("change", () => {

        cerrarMenuMovil();

        actualizarEstadoMenu();

    });

    /* =====================================
       NAVEGACION MOVIL
       ===================================== */

    if (sidebar) {

        const enlaces = sidebar.querySelectorAll("a");

        enlaces.forEach((enlace) => {

            enlace.addEventListener("click", () => {

                if (esMovil()) {

                    cerrarMenuMovil();

                }
            });
        });
    }

    /* =====================================
       FECHA ACTUAL DE PERU
       ===================================== */

    function actualizarFecha() {

        if (!currentDate) {

            return;

        }

        const fecha = new Date();

        const formato = new Intl.DateTimeFormat(
            "es-PE",
            {
                weekday: "long",
                day: "numeric",
                month: "long",
                year: "numeric",
                timeZone: "America/Lima"
            }
        );

        currentDate.textContent = formato.format(fecha);

    }

    actualizarFecha();

    window.addEventListener("focus", actualizarFecha);

    document.addEventListener("visibilitychange", () => {

        if (!document.hidden) {

            actualizarFecha();

        }
    });

});
