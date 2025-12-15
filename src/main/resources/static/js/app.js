console.log(">>> app.js SE EJECUTÓ");

// ================== CONFIG ==================

const BASE_PATH = ""; // mismo backend (Spring Boot en localhost:8080)

// Helper para construir URLs del backend (evita errores de rutas tipo /documentos)
function apiUrl(path) {
    const p = (path || "").startsWith("/") ? path : "/" + (path || "");
    // BASE_PATH normalmente es "" (mismo host). Si algún día usas subpath, seguirá funcionando.
    return (BASE_PATH + "/api" + p).replace(/\/\/+/g, "/");
}

async function fetchJson(url, options = {}) {
    console.log("[fetch]", url, options.method || "GET");
    const resp = await fetch(url, options);
    if (!resp.ok) {
        let detalle = "";
        try { detalle = await resp.text(); } catch (e) {}
        console.error("[fetch] ERROR", resp.status, url, detalle);
        throw new Error(`HTTP ${resp.status} ${url}`);
    }
    return resp.json();
}

// ========== CARRITO DE DOCUMENTOS ==========
let carritoDocumentos = new Set();

// Control de cantidad de documentos visibles en la tabla principal
let listaDocumentosCompleta = [];
let mostrandoSoloPrimeros = true;
const LIMITE_DOCUMENTOS_INICIAL = 10;

// 🔹 Nuevo: array donde guardamos lo que viene del backend
let documentosOriginales = [];

// Orden actual de la tabla
let ordenColumna = null;    // "id", "codigo", "nombre", "barco", "ubicacion", "estado", "digital"
let ordenDireccion = "asc"; // "asc" | "desc"

// ================== MENSAJE GLOBAL ==================
function mostrarMensajeGlobal(texto, tipo = "ok") {
    const box = document.getElementById("mensajeGlobal");
    if (!box) return;

    if (!texto) {
        box.style.display = "none";
        box.textContent = "";
        box.className = "mensaje-global";
        return;
    }

    box.textContent = texto;
    box.className = "mensaje-global " + (tipo === "error" ? "error" : "ok");
    box.style.display = "block";

    // Se oculta solo después de 5 segundos
    clearTimeout(mostrarMensajeGlobal._timeout);
    mostrarMensajeGlobal._timeout = setTimeout(() => {
        box.style.display = "none";
    }, 5000);
}

// ================== UTIL CARRITO ==================
function actualizarResumenCarrito() {
    const resumen = document.getElementById("resumenCarrito");
    if (!resumen) return;
    const cantidad = carritoDocumentos.size;
    if (cantidad === 0) {
        resumen.textContent = "Carrito vacío";
    } else if (cantidad === 1) {
        resumen.textContent = "Carrito: 1 documento seleccionado";
    } else {
        resumen.textContent = `Carrito: ${cantidad} documentos seleccionados`;
    }
}

// ================== VISOR MODAL DE DOCUMENTOS (VOUCHER / DIGITAL) ==================
let currentViewerUrl = null;
let currentViewerFilename = null;

function abrirVisor(url, filename, titulo) {
    const modal = document.getElementById("viewerModal");
    const frame = document.getElementById("viewerFrame");
    const titleEl = document.getElementById("viewerTitle");
    const btnDescargar = document.getElementById("btnDescargarModal");

    // Si por algún motivo el HTML del visor no existe, usamos fallback:
    if (!modal || !frame) {
        const nuevaVentana = window.open(url, "_blank");
        if (!nuevaVentana) {
            const a = document.createElement("a");
            a.href = url;
            a.download = filename || "archivo";
            document.body.appendChild(a);
            a.click();
            a.remove();
        }
        return;
    }

    // Liberar URL anterior si había
    if (currentViewerUrl) {
        try {
            URL.revokeObjectURL(currentViewerUrl);
        } catch (e) {
            console.warn("No se pudo revocar URL anterior:", e);
        }
    }

    currentViewerUrl = url;
    currentViewerFilename = filename || "archivo";

    frame.src = url;
    if (titleEl && titulo) {
        titleEl.textContent = titulo;
    }

    modal.style.display = "flex";

    if (btnDescargar) {
        btnDescargar.onclick = () => {
            if (!currentViewerUrl) return;
            const a = document.createElement("a");
            a.href = currentViewerUrl;
            a.download = currentViewerFilename || "archivo";
            document.body.appendChild(a);
            a.click();
            a.remove();
        };
    }
}

function cerrarVisor() {
    const modal = document.getElementById("viewerModal");
    const frame = document.getElementById("viewerFrame");

    if (modal) {
        modal.style.display = "none";
    }
    if (frame) {
        frame.src = "";
    }
    if (currentViewerUrl) {
        try {
            URL.revokeObjectURL(currentViewerUrl);
        } catch (e) {
            console.warn("No se pudo revocar URL del visor:", e);
        }
        currentViewerUrl = null;
    }
}

// ================== ORDENAMIENTO ==================
function ordenarTabla(columna) {
    if (ordenColumna === columna) {
        // Si se vuelve a hacer click, alternamos asc/desc
        ordenDireccion = (ordenDireccion === "asc") ? "desc" : "asc";
    } else {
        ordenColumna = columna;
        ordenDireccion = "asc";
    }
    aplicarFiltrosYRender();
}

// ================== FILTROS ==================
function aplicarFiltrosYRender() {
    // Si aún no hay datos cargados, no hacemos nada raro
    if (!Array.isArray(documentosOriginales) || documentosOriginales.length === 0) {
        renderTablaDocumentos([]);
        return;
    }

    let filtrados = [...documentosOriginales];

    // Leer checkboxes de tipo
    const cbManual = document.getElementById("filtroTipoManual");
    const cbPlano = document.getElementById("filtroTipoPlano");
    const cbCert = document.getElementById("filtroTipoCertificado");

    const tiposSeleccionados = [];
    if (cbManual && cbManual.checked) tiposSeleccionados.push("MANUAL");
    if (cbPlano && cbPlano.checked) tiposSeleccionados.push("PLANO");
    if (cbCert && cbCert.checked) tiposSeleccionados.push("CERTIFICADO");

    // Si hay tipos marcados, filtramos; si ninguno marcado, mostramos todo
    if (tiposSeleccionados.length > 0) {
        filtrados = filtrados.filter(doc => {
            if (!doc.tipo) return false;
            const tipoUpper = doc.tipo.toString().toUpperCase();
            return tiposSeleccionados.some(t => tipoUpper.includes(t));
        });
    }

    // Ordenar según la columna elegida
    if (ordenColumna) {
        filtrados.sort((a, b) => {
            let va, vb;

            switch (ordenColumna) {
                case "id":
                    va = a.id;
                    vb = b.id;
                    break;
                case "codigo":
                    va = a.codigo || "";
                    vb = b.codigo || "";
                    break;
                case "nombre":
                    va = a.nombre || "";
                    vb = b.nombre || "";
                    break;
                case "barco":
                    va = a.barco || "";
                    vb = b.barco || "";
                    break;
                case "ubicacion":
                    va = a.ubicacion || "";
                    vb = b.ubicacion || "";
                    break;
                case "estado":
                    va = a.estadoDocumento || "";
                    vb = b.estadoDocumento || "";
                    break;
                case "digital":
                    va = a.rutaDigital ? 1 : 0;
                    vb = b.rutaDigital ? 1 : 0;
                    break;
                default:
                    va = "";
                    vb = "";
            }

            if (typeof va === "string") va = va.toUpperCase();
            if (typeof vb === "string") vb = vb.toUpperCase();

            if (va < vb) return ordenDireccion === "asc" ? -1 : 1;
            if (va > vb) return ordenDireccion === "asc" ? 1 : -1;
            return 0;
        });
    }

    renderTablaDocumentos(filtrados);
}

// ---------- RENDER TABLA DE DOCUMENTOS ----------
function renderTablaDocumentos(documentos) {
    const cont = document.getElementById("documentosContainer");
    if (!cont) return;

    // Guardamos siempre la lista completa (por si luego queremos "ver todos")
    listaDocumentosCompleta = Array.isArray(documentos) ? documentos : [];

    if (!listaDocumentosCompleta.length) {
        cont.innerHTML = "<p class='texto-sin-registros'>No hay documentos disponibles.</p>";
        actualizarResumenCarrito();
        return;
    }

    // Decidimos si mostramos solo los primeros N o todos
    const docsParaMostrar = mostrandoSoloPrimeros
        ? listaDocumentosCompleta.slice(0, LIMITE_DOCUMENTOS_INICIAL)
        : listaDocumentosCompleta;

    let html = `
        <div class="barra-docs" style="margin-bottom:8px; display:flex; align-items:center; gap:12px; flex-wrap:wrap;">
            <label style="font-size:0.85rem;">
                <input type="checkbox" id="checkTodos" onchange="toggleSeleccionTodos(this)" />
                Seleccionar todos visibles
            </label>
            <button type="button" class="btn-primario" onclick="retirarMultiple()">
                🧾 Voucher múltiple (carrito)
            </button>
            <button type="button" class="btn-secundario" onclick="vaciarCarrito()">
                Vaciar carrito
            </button>
    `;

    // 🔹 Botón Ver todos / Mostrar solo primeros en la barra superior
    if (listaDocumentosCompleta.length > LIMITE_DOCUMENTOS_INICIAL) {
        const restantes = listaDocumentosCompleta.length - LIMITE_DOCUMENTOS_INICIAL;
        if (mostrandoSoloPrimeros) {
            html += `
                <button type="button" class="btn-secundario" style="margin-left:auto;" onclick="verTodosLosDocumentos()">
                    Ver todos los ${listaDocumentosCompleta.length} documentos (+${restantes})
                </button>
            `;
        } else {
            html += `
                <button type="button" class="btn-secundario" style="margin-left:auto;" onclick="verSoloPrimeros()">
                    Mostrar solo los primeros ${LIMITE_DOCUMENTOS_INICIAL}
                </button>
            `;
        }
        html += `<span id="resumenCarrito" class="texto-sin-registros"></span>`;
    } else {
        html += `
            <span id="resumenCarrito" class="texto-sin-registros" style="margin-left:auto;"></span>
        `;
    }

    const cls = (col) => {
        if (ordenColumna !== col) return "sortable";
        return "sortable " + (ordenDireccion === "asc" ? "sorted-asc" : "sorted-desc");
    };

    html += `</div>
        <table class="tabla-documentos">
            <thead>
                <tr>
                    <th class="col-sel">Sel.</th>
                    <th class="col-id ${cls("id")}" onclick="ordenarTabla('id')">ID</th>
                    <th class="col-codigo ${cls("codigo")}" onclick="ordenarTabla('codigo')">Código</th>
                    <th class="col-nombre ${cls("nombre")}" onclick="ordenarTabla('nombre')">Nombre</th>
                    <th class="col-barco ${cls("barco")}" onclick="ordenarTabla('barco')">Barco</th>
                    <th class="col-ubicacion ${cls("ubicacion")}" onclick="ordenarTabla('ubicacion')">Ubicación</th>
                    <th class="col-estado ${cls("estado")}" onclick="ordenarTabla('estado')">Estado</th>
                    <th class="col-digital ${cls("digital")}" onclick="ordenarTabla('digital')">Digital</th>
                    <th class="col-acciones">Acciones</th>
                </tr>
            </thead>
            <tbody>`;

    docsParaMostrar.forEach(doc => {
        const estado = doc.estadoDocumento || "DESCONOCIDO";
        const esDisponible = estado === "DISPONIBLE";
        const tieneDigital = !!doc.rutaDigital;
        const tipoDoc = doc.tipo || "";

        const enCarrito = carritoDocumentos.has(doc.id);
        if (!esDisponible && enCarrito) {
            carritoDocumentos.delete(doc.id);
        }

        html += `
            <tr>
                <td class="col-sel">
                    <input
                        type="checkbox"
                        class="chk-doc"
                        value="${doc.id}"
                        ${enCarrito ? "checked" : ""}
                        ${esDisponible ? "" : "disabled"}
                        onchange="toggleSeleccionDoc(${doc.id}, this)"
                    >
                </td>
                <td class="col-id"><span class="chip-id">#${doc.id}</span></td>
                <td class="col-codigo">${doc.codigo || ""}</td>
                <td class="col-nombre">
                    <div class="doc-nombre-principal">${doc.nombre || ""}</div>
                    <div class="doc-tipo-secundario">
                        ${tipoDoc ? "(" + tipoDoc + ")" : ""}
                    </div>
                </td>
                <td class="col-barco">${doc.barco || ""}</td>
                <td class="col-ubicacion">${doc.ubicacion || ""}</td>
                <td class="col-estado">
                    <span class="badge ${esDisponible ? "badge-disponible" : "badge-retirado"}">
                        ${estado}
                    </span>
                </td>
                <td class="col-digital">
                    <span class="badge ${tieneDigital ? "badge-digital-si" : "badge-digital-no"}">
                        ${tieneDigital ? "Sí" : "No"}
                    </span>
                </td>

                <td class="acciones-tabla col-acciones">
                    <div class="acciones-fila">
                        <!-- Línea superior -->
                        <div class="acciones-linea-superior">
                            <button 
                                type="button"
                                class="btn-primario"
                                onclick="generarVoucherDesdeUI(${doc.id})"
                                ${esDisponible ? "" : "disabled"}
                            >
                                📄 Retirar / Voucher
                            </button>

                            ${tieneDigital ? `
                            <button
                                type="button"
                                class="btn-digital"
                                onclick="descargarDigital(${doc.id})"
                            >
                                Ver / Descargar
                            </button>
                            ` : ""}
                        </div>

                        <!-- Línea media: Subir digital + Historial en la misma fila -->
                        <div class="acciones-linea-media">
                            <input type="file" id="file-doc-${doc.id}">
                            <button 
                                type="button"
                                class="btn-secundario"
                                onclick="subirDigital(${doc.id})"
                            >
                                📄⬆️ Subir digital
                            </button>
                            <button 
                                type="button"
                                class="btn-secundario"
                                onclick="verHistorial(${doc.id})"
                            >
                                🕒 Historial
                            </button>
                        </div>

                    </div>
                </td>
            </tr>
        `;
    });

    html += `</tbody></table>`;
    cont.innerHTML = html;
    actualizarResumenCarrito();
}

// ================== Render tabla retiros ==================
function renderTablaRetiros(retiros) {
    const cont = document.getElementById("retirosContainer");

    if (!retiros || retiros.length === 0) {
        cont.innerHTML = "<p class='texto-sin-registros'>No hay documentos retirados.</p>";
        return;
    }

    // Ordenar por fechaRetiro (más recientes primero)
    const ordenados = [...retiros].sort((a, b) => {
        const fa = a.fechaRetiro ? new Date(a.fechaRetiro) : new Date(0);
        const fb = b.fechaRetiro ? new Date(b.fechaRetiro) : new Date(0);
        return fb - fa; // descendente
    });

    // Tomar solo los últimos 5 movimientos
    const ultimosCinco = ordenados.slice(0, 5);

    let html = `
        <table>
            <thead>
                <tr>
                    <th>ID retiro</th>
                    <th>Voucher</th>
                    <th>Documento</th>
                    <th>Persona</th>
                    <th>Fecha retiro</th>
                    <th>Estado</th>
                </tr>
            </thead>
            <tbody>
    `;

    ultimosCinco.forEach(r => {
        const doc = r.documento || {};
        const estado = r.estado || "";
        const claseBadge = estado === "RETIRADO" ? "badge-retirado" : "badge-disponible";

        html += `
            <tr>
                <td class="chip-id">#${r.id}</td>
                <td>${r.codigoVoucher || ""}</td>
                <td>${doc.nombre || ""}</td>
                <td>${r.nombrePersona || ""}</td>
                <td>${r.fechaRetiro || ""}</td>
                <td>
                    <span class="badge ${claseBadge}">${estado}</span>
                </td>
            </tr>
        `;
    });

    html += `
            </tbody>
        </table>
    `;

    cont.innerHTML = html;
}

// ================== CARGAR DOCUMENTOS ==================
async function cargarDocumentos() {
    const cont = document.getElementById("documentosContainer");
    const msgBusqueda = document.getElementById("mensajeBusqueda");
    if (msgBusqueda) {
        msgBusqueda.textContent = "";
        msgBusqueda.className = "mensaje";
    }

    cont.innerHTML = "Cargando documentos...";

    try {
        const url = apiUrl("/documentos");
        const data = await fetchJson(url);

        documentosOriginales = Array.isArray(data) ? data : [];
        mostrandoSoloPrimeros = true;
        aplicarFiltrosYRender();
    } catch (err) {
        console.error(err);
        cont.innerHTML = "<p class='texto-sin-registros'>No se pudo cargar la lista. Revisa consola (F12) y Network.</p>";
    }
}

// ================== BUSCAR DOCUMENTOS ==================
async function buscarDocumentos() {
    const texto = document.getElementById("inputBuscar").value.trim();
    const msgBusqueda = document.getElementById("mensajeBusqueda");
    msgBusqueda.textContent = "";

    if (texto === "") {
        msgBusqueda.textContent = "Ingresa un texto para buscar.";
        msgBusqueda.className = "mensaje error";
        return;
    }

    const cont = document.getElementById("documentosContainer");
    cont.innerHTML = "Buscando documentos...";

    try {
        const url = apiUrl("/documentos/buscar?texto=" + encodeURIComponent(texto));
        const data = await fetchJson(url);

        documentosOriginales = Array.isArray(data) ? data : [];

        if (data.length === 0) {
            cont.innerHTML = "<p class='texto-sin-registros'>No se encontraron documentos para ese criterio.</p>";
        } else {
            mostrandoSoloPrimeros = true;
            aplicarFiltrosYRender();
            msgBusqueda.textContent = `Se encontraron ${data.length} documento(s).`;
            msgBusqueda.className = "mensaje ok";
        }
    } catch (err) {
        console.error(err);
        cont.innerHTML = "<p class='texto-sin-registros'>Error de conexión con el servidor.</p>";
    }
}

// ================== GENERAR VOUCHER / RETIRAR ==================
async function generarVoucherDesdeUI(idDocumento) {
    const nombrePersona = prompt("Nombre de la persona que retira el documento:", "Hugo Crocco");
    if (!nombrePersona) return;

    const motivo = prompt("Motivo del retiro:", "Revisión manual IGG");
    if (!motivo) return;

    try {
        const body = {
            nombrePersona: nombrePersona,
            motivo: motivo
        };

        const resp = await fetch(apiUrl("/documentos/" + idDocumento + "/voucher"), {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(body)
        });

        if (!resp.ok) {
            console.error("Error al generar voucher, status:", resp.status);
            mostrarMensajeGlobal("Error al generar el voucher de retiro.", "error");
            return;
        }

        const blob = await resp.blob();
        const url = URL.createObjectURL(blob);

        // 👉 Usar visor modal para PREVISUALIZAR el voucher
        abrirVisor(url, "voucher-documento-" + idDocumento + ".pdf", "Voucher de retiro");

        const msgVoucher = document.getElementById("mensajeVoucher");
        if (msgVoucher) {
            msgVoucher.textContent = "Voucher generado correctamente.";
            msgVoucher.className = "mensaje ok";
        }

        mostrarMensajeGlobal(`Voucher generado correctamente para el documento #${idDocumento}.`, "ok");

        await cargarDocumentos();
        await cargarRetiros();
    } catch (err) {
        console.error(err);
        mostrarMensajeGlobal("Error de conexión con el servidor al generar el voucher.", "error");
    }
}

// ================== DEVOLVER DOCUMENTO ==================
async function devolverDocumento() {
    const voucherInput = document.getElementById("inputVoucher");
    const mensaje = document.getElementById("mensajeDevolucion");

    mensaje.textContent = "";
    mensaje.className = "mensaje";

    const codigo = voucherInput.value.trim();
    if (codigo === "") {
        mensaje.textContent = "Ingresa un código de voucher.";
        mensaje.classList.add("error");
        return;
    }

    try {
        const resp = await fetch(apiUrl("/retiros/devolver?voucher=" + encodeURIComponent(codigo)), {
            method: "PUT"
        });

        if (!resp.ok) {
            let detalle = "";
            try {
                detalle = await resp.text();
                console.error("Respuesta de error:", detalle);
            } catch (e) {
                console.error("Error leyendo detalle:", e);
            }

            mensaje.textContent = "Error al devolver documento. Revisa el código de voucher.";
            mensaje.classList.add("error");
            return;
        }

        mensaje.textContent = "Documento devuelto correctamente.";
        mensaje.classList.add("ok");
        voucherInput.value = "";

        await cargarDocumentos();
        await cargarRetiros();
    } catch (err) {
        console.error(err);
        mensaje.textContent = "Error de conexión con el servidor.";
        mensaje.classList.add("error");
    }
}

// ================== CARGAR RETIROS ==================
async function cargarRetiros() {
    const cont = document.getElementById("retirosContainer");
    cont.innerHTML = "Cargando retiros...";

    try {
        const resp = await fetch(apiUrl("/retiros"));
        if (!resp.ok) {
            cont.innerHTML = "<p class='texto-sin-registros'>Error al cargar retiros.</p>";
            return;
        }

        const data = await resp.json();
        renderTablaRetiros(data);
    } catch (err) {
        console.error(err);
        cont.innerHTML = "<p class='texto-sin-registros'>Error de conexión con el servidor.</p>";
    }
}

// ================== SUBIR DOCUMENTO DIGITAL ==================
async function subirDigital(idDocumento) {
    const input = document.getElementById("file-doc-" + idDocumento);

    if (!input || !input.files || input.files.length === 0) {
        mostrarMensajeGlobal("Selecciona un archivo digital para subir.", "error");
        return;
    }

    const archivo = input.files[0];
    const formData = new FormData();
    formData.append("file", archivo);

    try {
        const resp = await fetch(apiUrl(`/documentos/${idDocumento}/digital`), {
            method: "POST",
            body: formData
        });

        if (!resp.ok) {
            const txt = await resp.text();
            console.error("Error al subir archivo digital (status", resp.status, "):", txt);
            mostrarMensajeGlobal("Error al subir el archivo digital.", "error");
            return;
        }

        mostrarMensajeGlobal("Archivo digital subido correctamente.", "ok");
        input.value = "";
        await cargarDocumentos();
    } catch (err) {
        console.error(err);
        mostrarMensajeGlobal("Error de conexión con el servidor al subir el archivo digital.", "error");
    }
}

// ================== DESCARGAR / PREVISUALIZAR DIGITAL ==================
async function descargarDigital(idDocumento) {
    const nombrePersona = prompt(
        "Nombre de la persona que descarga el archivo digital:",
        "Hugo Crocco"
    ) || "Sistema";

    try {
        const resp = await fetch(
            apiUrl(`/documentos/${idDocumento}/descargar?nombrePersona=`) + encodeURIComponent(nombrePersona),
            { method: "GET" }
        );

        if (!resp.ok) {
            const txt = await resp.text();
            console.error("Error al descargar digital:", txt);
            mostrarMensajeGlobal("Error al descargar el archivo digital.", "error");
            return;
        }

        const blob = await resp.blob();
        const url = URL.createObjectURL(blob);

        // 👉 Usar visor modal para PREVISUALIZAR el archivo digital
        abrirVisor(url, "documento-digital-" + idDocumento, "Documento digital");

    } catch (err) {
        console.error(err);
        mostrarMensajeGlobal("Error de conexión con el servidor al descargar el archivo digital.", "error");
    }
}

// ================== RETIRAR MULTIPLE DOCUMENTOS ==================
async function retirarMultiple() {
    const ids = Array.from(carritoDocumentos);
    if (ids.length === 0) {
        mostrarMensajeGlobal("Selecciona al menos un documento para retirar (carrito vacío).", "error");
        return;
    }

    const nombrePersona = prompt("Nombre de la persona que retira los documentos:", "Hugo Crocco");
    if (!nombrePersona) return;

    const motivo = prompt("Motivo del retiro múltiple:", "Revisión técnica");
    if (!motivo) return;

    const body = {
        idsDocumento: ids,   // nombre más común en DTOs
        documentos: ids,     // compatibilidad con la versión anterior
        nombrePersona,
        motivo
    };

    try {
        const resp = await fetch(apiUrl("/documentos/voucher-multiple"), {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(body)
        });

        if (!resp.ok) {
            const txt = await resp.text();
            console.error("Error al generar voucher múltiple (status", resp.status, "):", txt);
            mostrarMensajeGlobal("Error al generar el voucher múltiple.", "error");
            return;
        }

        const blob = await resp.blob();
        const url = URL.createObjectURL(blob);

        abrirVisor(url, "voucher-múltiple.pdf", "Voucher múltiple de retiro");
        mostrarMensajeGlobal(`Voucher múltiple generado para ${ids.length} documento(s).`, "ok");

        carritoDocumentos.clear();
        const checks = document.querySelectorAll("#documentosContainer .chk-doc");
        checks.forEach(chk => { chk.checked = false; });
        actualizarResumenCarrito();

        await cargarDocumentos();
        await cargarRetiros();
    } catch (err) {
        console.error(err);
        mostrarMensajeGlobal("Error de conexión con el servidor al generar el voucher múltiple.", "error");
    }
}

function toggleSeleccionTodos(checkbox) {
    const marcar = checkbox.checked;
    const checks = document.querySelectorAll("#documentosContainer .chk-doc");

    checks.forEach(chk => {
        if (chk.disabled) return;
        chk.checked = marcar;
        const id = Number(chk.value);
        if (!Number.isNaN(id)) {
            if (marcar) {
                carritoDocumentos.add(id);
            } else {
                carritoDocumentos.delete(id);
            }
        }
    });

    actualizarResumenCarrito();
}

function toggleSeleccionDoc(idDocumento, checkbox) {
    if (checkbox.checked) {
        carritoDocumentos.add(idDocumento);
    } else {
        carritoDocumentos.delete(idDocumento);
    }
    actualizarResumenCarrito();
}

function vaciarCarrito() {
    carritoDocumentos.clear();
    const checks = document.querySelectorAll("#documentosContainer .chk-doc");
    checks.forEach(chk => {
        chk.checked = false;
    });
    actualizarResumenCarrito();
}

// ================== VER HISTORIAL DE UN DOCUMENTO ==================
async function verHistorial(idDocumento) {
    const cont = document.getElementById("historialContainer");
    if (!cont) {
        console.warn("No se encontró el contenedor 'historialContainer' en el HTML.");
        return;
    }

    cont.innerHTML = "Cargando historial...";

    try {
        const resp = await fetch(apiUrl(`/historial/documentos/${idDocumento}`));
        if (!resp.ok) {
            const txt = await resp.text();
            console.error("Error al obtener historial:", txt);
            cont.innerHTML = "<p class='texto-sin-registros'>Error al cargar el historial.</p>";
            return;
        }

        const data = await resp.json();

        let html = `
            <div style="margin-bottom:8px;">
                <strong>Documento #${data.idDocumento}</strong><br>
                Código: ${data.codigo || ""} <br>
                Nombre: ${data.nombre || ""} <br>
                Barco: ${data.barco || ""} <br>
                Ubicación: ${data.ubicacion || ""} <br>
                Estado: ${data.estadoDocumento || ""} <br>
                Digital: ${data.tieneDigital ? "Sí" : "No"}
            </div>
        `;

        // Retiros
        html += `<h3 style="font-size:0.9rem; margin-top:8px;">Retiros / Devoluciones</h3>`;
        if (!data.retiros || data.retiros.length === 0) {
            html += `<p class="texto-sin-registros">Este documento no registra retiros.</p>`;
        } else {
            html += `
                <table>
                    <thead>
                        <tr>
                            <th>ID retiro</th>
                            <th>Voucher</th>
                            <th>Persona</th>
                            <th>Fecha retiro</th>
                            <th>Fecha devolución</th>
                            <th>Estado</th>
                        </tr>
                    </thead>
                    <tbody>
            `;
            data.retiros.forEach(r => {
                html += `
                    <tr>
                        <td class="chip-id">#${r.id}</td>
                        <td>${r.codigoVoucher || ""}</td>
                        <td>${r.nombrePersona || ""}</td>
                        <td>${r.fechaRetiro || ""}</td>
                        <td>${r.fechaDevolucion || ""}</td>
                        <td>${r.estado || ""}</td>
                    </tr>
                `;
            });
            html += `</tbody></table>`;
        }

        // Descargas digitales
        html += `<h3 style="font-size:0.9rem; margin-top:10px;">Descargas digitales</h3>`;
        if (!data.descargas || data.descargas.length === 0) {
            html += `<p class="texto-sin-registros">No hay descargas digitales registradas.</p>`;
        } else {
            html += `
                <table>
                    <thead>
                        <tr>
                            <th>ID descarga</th>
                            <th>Persona</th>
                            <th>Fecha descarga</th>
                        </tr>
                    </thead>
                    <tbody>
            `;
            data.descargas.forEach(d => {
                html += `
                    <tr>
                        <td class="chip-id">#${d.id}</td>
                        <td>${d.nombrePersona || ""}</td>
                        <td>${d.fechaDescarga || ""}</td>
                    </tr>
                `;
            });
            html += `</tbody></table>`;
        }

        cont.innerHTML = html;

    } catch (err) {
        console.error(err);
        cont.innerHTML = "<p class='texto-sin-registros'>Error de conexión con el servidor.</p>";
    }
}

// ================== VER TODOS / VER SOLO PRIMEROS ==================
function verTodosLosDocumentos() {
    mostrandoSoloPrimeros = false;
    renderTablaDocumentos(listaDocumentosCompleta);
}

function verSoloPrimeros() {
    mostrandoSoloPrimeros = true;
    renderTablaDocumentos(listaDocumentosCompleta);
}

// ================== INICIO ==================
window.addEventListener("DOMContentLoaded", () => {
    console.log(">>> DOMContentLoaded: inicializando app documental");

    // Mostrar usuario actual en el header (si existe el elemento)
    const spanUsuario = document.getElementById("nombreUsuario");
    if (spanUsuario) {
        fetch(apiUrl("/usuario-actual"))
            .then(resp => {
                if (!resp.ok) {
                    throw new Error("No se pudo obtener el usuario actual");
                }
                return resp.text();
            })
            .then(nombre => {
                spanUsuario.textContent = nombre || "desconocido";
            })
            .catch(err => {
                console.error("Error al cargar usuario actual:", err);
                spanUsuario.textContent = "desconocido";
            });
    }

    // Cargar datos principales
    cargarDocumentos();
    cargarRetiros();

    // Conectar filtros de tipo a la función aplicarFiltrosYRender
    const idsFiltros = ["filtroTipoManual", "filtroTipoPlano", "filtroTipoCertificado"];
    idsFiltros.forEach(id => {
        const cb = document.getElementById(id);
        if (cb) {
            cb.addEventListener("change", aplicarFiltrosYRender);
        }
    });
});