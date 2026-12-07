
/* =========================================
   MAX-STORE PE
   FUNCIONES DEL DASHBOARD
   ========================================= */

"use strict";

document.addEventListener("DOMContentLoaded", () => {

    const refreshDashboard =
        document.getElementById("refreshDashboard");

    const lastUpdate =
        document.getElementById("lastUpdate");

    /* =====================================
       FORMATO DE FECHA Y HORA
       ===================================== */

    function mostrarUltimaActualizacion() {

        if (!lastUpdate) {

            return;

        }

        const fecha = new Date();

        const formato = new Intl.DateTimeFormat(
            "es-PE",
            {
                day: "2-digit",
                month: "2-digit",
                year: "numeric",
                hour: "2-digit",
                minute: "2-digit",
                second: "2-digit",
                hour12: false,
                timeZone: "America/Lima"
            }
        );

        lastUpdate.textContent = formato.format(fecha);

    }

    mostrarUltimaActualizacion();

    /* =====================================
       ACTUALIZAR DASHBOARD
       ===================================== */

    if (refreshDashboard) {

        refreshDashboard.addEventListener("click", () => {

            refreshDashboard.disabled = true;

            refreshDashboard.setAttribute(
                "aria-busy",
                "true"
            );

            const texto = refreshDashboard.querySelector(
                ".refresh-text"
            );

            if (texto) {

                texto.textContent = "Actualizando...";

            }

            window.location.reload();

        });

        window.addEventListener("pageshow", () => {

            refreshDashboard.disabled = false;

            refreshDashboard.removeAttribute("aria-busy");

            const texto = refreshDashboard.querySelector(
                ".refresh-text"
            );

            if (texto) {

                texto.textContent = "Actualizar";

            }
        });
    }

});
