
"use strict";

document.addEventListener("DOMContentLoaded", function () {

    const password = document.getElementById("password");
    const togglePassword = document.getElementById("togglePassword");

    if (!password || !togglePassword) {
        return;
    }

    const ojoAbierto = `
        <svg width="21" height="21"
             viewBox="0 0 24 24"
             fill="none"
             stroke="currentColor"
             stroke-width="1.8"
             stroke-linecap="round"
             stroke-linejoin="round">
            <path d="M2 12s3.6-7 10-7 10 7 10 7
                     -3.6 7-10 7S2 12 2 12z"/>
            <circle cx="12" cy="12" r="3"/>
        </svg>
    `;

    const ojoCerrado = `
        <svg width="21" height="21"
             viewBox="0 0 24 24"
             fill="none"
             stroke="currentColor"
             stroke-width="1.8"
             stroke-linecap="round"
             stroke-linejoin="round">
            <path d="m3 3 18 18"/>
            <path d="M10.6 10.6a2 2 0 0 0 2.8 2.8"/>
            <path d="M9.9 5.2A11 11 0 0 1 12 5
                     c6 0 10 7 10 7a17 17 0 0 1-2.2 2.9"/>
            <path d="M6.2 6.2C3.6 8 2 12 2 12
                     s4 7 10 7a10 10 0 0 0 5.8-1.8"/>
        </svg>
    `;

    togglePassword.innerHTML = ojoAbierto;

    togglePassword.addEventListener("click", function (event) {

        event.preventDefault();

        const mostrar = password.type === "password";

        password.type = mostrar ? "text" : "password";

        togglePassword.innerHTML =
            mostrar ? ojoCerrado : ojoAbierto;

        togglePassword.setAttribute(
            "aria-label",
            mostrar ? "Ocultar contraseña" : "Mostrar contraseña"
        );

        togglePassword.setAttribute(
            "aria-pressed",
            String(mostrar)
        );

    });

});
