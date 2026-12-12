const yo = sesion.datos;
if (!yo) { location.replace("/"); throw new Error("Sin sesión"); }
const esAdmin = yo.rol === "ADMIN";
const estado = { servicios: [], empleados: [], franjas: [], empleadoHorario: null };

$("#titulo").textContent = `${yo.nombre}`;
$$("[data-admin]").forEach((el) => el.classList.toggle("oculto", !esAdmin));
const urlPublica = `${location.origin}/reservar.html?negocio=${yo.negocioSlug}`;
$("#enlace-publico").href = urlPublica;
$("#enlace-publico").textContent = "Página pública de reservas ↗";
$("#salir").addEventListener("click", () => { sesion.cerrar(); location.href = "/"; });

$$("nav [data-vista]").forEach((b) => b.addEventListener("click", () => mostrar(b.dataset.vista)));
function mostrar(vista) {
  $$("nav [data-vista]").forEach((b) => b.classList.toggle("activa", b.dataset.vista === vista));
  $$(".vista").forEach((v) => v.classList.toggle("oculto", v.id !== `vista-${vista}`));
  ({ agenda: cargarAgenda, servicios: cargarServicios, equipo: cargarEquipo, clientes: cargarClientes, reportes: cargarReporte, config: cargarConfig })[vista]();
}

$("#ag-fecha").value = hoyISO();
const pasoAgenda = () => ($("#ag-modo").value === "dia" ? 1 : 7);
$("#ag-anterior").addEventListener("click", () => { $("#ag-fecha").value = sumarDias($("#ag-fecha").value, -pasoAgenda()); cargarAgenda(); });
$("#ag-siguiente").addEventListener("click", () => { $("#ag-fecha").value = sumarDias($("#ag-fecha").value, pasoAgenda()); cargarAgenda(); });
$("#ag-hoy").addEventListener("click", () => { $("#ag-fecha").value = hoyISO(); cargarAgenda(); });
["#ag-modo", "#ag-fecha", "#ag-empleado"].forEach((s) => $(s).addEventListener("change", cargarAgenda));

async function cargarAgenda() {
  const desde = $("#ag-fecha").value || hoyISO();
  const hasta = sumarDias(desde, pasoAgenda() - 1);
  const params = new URLSearchParams({ desde, hasta });
  if ($("#ag-empleado").value) params.set("empleadoId", $("#ag-empleado").value);
  try {
    if (esAdmin && !estado.empleados.length) await cargarEmpleadosSelect();
    const citas = await api(`/api/citas?${params}`);
    const porDia = {};
    for (let i = 0; i < pasoAgenda(); i++) porDia[sumarDias(desde, i)] = [];
    citas.forEach((c) => (porDia[c.inicio.slice(0, 10)] ||= []).push(c));
    $("#ag-lista").innerHTML = Object.entries(porDia).map(([dia, lista]) => `
      <div class="dia"><h3>${fechaLarga(dia)} · ${lista.filter((c) => c.estado !== "CANCELADA").length} cita(s)</h3>
      ${lista.length ? `<table><tbody>${lista.map(filaCita).join("")}</tbody></table>` : '<p class="ayuda">Sin citas.</p>'}</div>`).join("");
    $$("#ag-lista [data-estado]").forEach((b) => b.addEventListener("click", () => cambiarEstado(b.dataset.cita, b.dataset.estado)));
  } catch (err) { avisar(err.message, true); }
}

function filaCita(c) {
  const ahora = new Date().toLocaleString("sv-SE", { timeZone: TZ }).replace(" ", "T");
  const empezo = ahora >= c.inicio.slice(0, 16);
  const abierta = c.estado === "RESERVADA" || c.estado === "CONFIRMADA";
  const acciones = [];
  if (c.estado === "RESERVADA") acciones.push(["CONFIRMADA", "Confirmar", "sec"]);
  if (abierta && empezo) acciones.push(["ATENDIDA", "Atendida", ""], ["NO_ASISTIO", "No asistió", "peligro"]);
  if (abierta && !empezo) acciones.push(["CANCELADA", "Cancelar", "sec"]);
  return `<tr>
    <td><b>${hora(c.inicio)}–${hora(c.fin)}</b></td>
    <td>${esc(c.servicioNombre)}<br><span class="ayuda">${esc(c.empleadoNombre)}</span></td>
    <td>${esc(c.clienteNombre)} ${c.clienteMarcado ? '<span class="marca">⚠ marcado</span>' : ""}<br><span class="ayuda">${esc(c.clienteTelefono || c.clienteEmail)}</span></td>
    <td><span class="etiqueta ${c.estado}">${ESTADOS_ES[c.estado]}</span>${c.cancelacionTardia ? '<br><span class="ayuda">tardía</span>' : ""}</td>
    <td>${acciones.map(([e, t, cls]) => `<button class="mini ${cls}" data-cita="${c.id}" data-estado="${e}">${t}</button>`).join(" ")}</td>
  </tr>`;
}

async function cambiarEstado(id, estadoNuevo) {
  try { await api(`/api/citas/${id}/estado`, { method: "PATCH", body: JSON.stringify({ estado: estadoNuevo }) }); avisar("Cita actualizada"); cargarAgenda(); }
  catch (err) { avisar(err.message, true); }
}

async function cargarEmpleadosSelect() {
  estado.empleados = await api("/api/empleados");
  const actual = $("#ag-empleado").value;
  $("#ag-empleado").innerHTML = '<option value="">Todos</option>' + estado.empleados.map((e) => `<option value="${e.id}">${esc(e.nombre)}</option>`).join("");
  $("#ag-empleado").value = actual;
}

async function cargarServicios() {
  try {
    estado.servicios = await api("/api/servicios");
    $("#tabla-servicios").innerHTML = estado.servicios.map((s) => `<tr>
      <td>${esc(s.nombre)}</td><td>${s.duracionMinutos} min</td><td>${pesos(s.precio)}</td>
      <td>${s.activo ? "Activo" : "Inactivo"}</td><td><button class="mini sec" data-editar="${s.id}">Editar</button></td></tr>`).join("") || '<tr><td colspan="5">Crea tu primer servicio.</td></tr>';
    $$("#tabla-servicios [data-editar]").forEach((b) => b.addEventListener("click", () => {
      const s = estado.servicios.find((x) => x.id == b.dataset.editar);
      const f = $("#form-servicio");
      f.id.value = s.id; f.nombre.value = s.nombre; f.duracionMinutos.value = s.duracionMinutos; f.precio.value = s.precio; f.activo.checked = s.activo;
      $("#titulo-servicio").textContent = `Editar ${s.nombre}`;
    }));
  } catch (err) { avisar(err.message, true); }
}
$("#form-servicio").addEventListener("reset", () => { $("#titulo-servicio").textContent = "Nuevo servicio"; $("#form-servicio").id.value = ""; });
$("#form-servicio").addEventListener("submit", async (e) => {
  e.preventDefault();
  const f = e.target;
  const cuerpo = { nombre: f.nombre.value, duracionMinutos: Number(f.duracionMinutos.value), precio: Number(f.precio.value), activo: f.activo.checked };
  try {
    await api(f.id.value ? `/api/servicios/${f.id.value}` : "/api/servicios", { method: f.id.value ? "PUT" : "POST", body: JSON.stringify(cuerpo) });
    avisar("Servicio guardado"); f.reset(); cargarServicios();
  } catch (err) { avisar(err.message, true); }
});

$("#fr-dia").innerHTML = DIAS.map((d) => `<option value="${d}">${DIAS_ES[d]}</option>`).join("");

async function cargarEquipo() {
  try {
    [estado.servicios, estado.empleados] = await Promise.all([api("/api/servicios"), api("/api/empleados")]);
    pintarServiciosEmpleado([]);
    $("#tabla-equipo").innerHTML = estado.empleados.map((e) => `<tr>
      <td>${esc(e.nombre)}</td><td>${esc(e.email || "—")}</td><td>${e.activo ? "Activo" : "Inactivo"}</td>
      <td><button class="mini sec" data-editar="${e.id}">Editar</button> <button class="mini" data-horario="${e.id}">Horario</button></td></tr>`).join("") || '<tr><td colspan="4">Agrega a tu equipo.</td></tr>';
    $$("#tabla-equipo [data-editar]").forEach((b) => b.addEventListener("click", () => editarEmpleado(b.dataset.editar)));
    $$("#tabla-equipo [data-horario]").forEach((b) => b.addEventListener("click", () => abrirHorario(b.dataset.horario)));
  } catch (err) { avisar(err.message, true); }
}

function pintarServiciosEmpleado(seleccion) {
  $("#emp-servicios").innerHTML = estado.servicios.filter((s) => s.activo).map((s) => `
    <label><input type="checkbox" value="${s.id}" ${seleccion.includes(s.id) ? "checked" : ""} style="display:inline;width:auto"> ${esc(s.nombre)}</label>`).join("") || '<p class="ayuda">Primero crea servicios.</p>';
}

function editarEmpleado(id) {
  const e = estado.empleados.find((x) => x.id == id);
  const f = $("#form-empleado");
  f.id.value = e.id; f.nombre.value = e.nombre; f.email.value = e.email || ""; f.email.disabled = !!e.email; f.password.value = ""; f.activo.checked = e.activo;
  pintarServiciosEmpleado(e.servicioIds);
  $("#titulo-empleado").textContent = `Editar ${e.nombre}`;
}
$("#form-empleado").addEventListener("reset", () => { $("#titulo-empleado").textContent = "Nuevo empleado"; $("#form-empleado").id.value = ""; $("#form-empleado").email.disabled = false; setTimeout(() => pintarServiciosEmpleado([]), 0); });
$("#form-empleado").addEventListener("submit", async (ev) => {
  ev.preventDefault();
  const f = ev.target;
  const cuerpo = {
    nombre: f.nombre.value, activo: f.activo.checked,
    servicioIds: $$("#emp-servicios input:checked").map((c) => Number(c.value)),
    email: f.email.disabled ? null : f.email.value || null,
    password: f.password.value || null,
  };
  try {
    await api(f.id.value ? `/api/empleados/${f.id.value}` : "/api/empleados", { method: f.id.value ? "PUT" : "POST", body: JSON.stringify(cuerpo) });
    avisar("Empleado guardado"); f.reset(); estado.empleados = []; cargarEquipo();
  } catch (err) { avisar(err.message, true); }
});

async function abrirHorario(id) {
  estado.empleadoHorario = estado.empleados.find((x) => x.id == id);
  $("#panel-horario").classList.remove("oculto");
  $("#titulo-horario").textContent = `Horario de ${estado.empleadoHorario.nombre}`;
  try {
    const [franjas, libres] = await Promise.all([api(`/api/empleados/${id}/horario`), api(`/api/empleados/${id}/dias-libres`)]);
    estado.franjas = franjas.map((f) => ({ dia: f.dia, inicio: f.inicio.slice(0, 5), fin: f.fin.slice(0, 5) }));
    pintarFranjas();
    $("#tabla-libres").innerHTML = libres.map((d) => `<tr><td>${fechaLarga(d.fecha)}</td><td>${esc(d.motivo || "")}</td><td><button class="mini peligro" data-libre="${d.id}">Quitar</button></td></tr>`).join("") || '<tr><td colspan="3">Sin días libres próximos.</td></tr>';
    $$("#tabla-libres [data-libre]").forEach((b) => b.addEventListener("click", async () => {
      try { await api(`/api/empleados/dias-libres/${b.dataset.libre}`, { method: "DELETE" }); abrirHorario(id); } catch (err) { avisar(err.message, true); }
    }));
    $("#panel-horario").scrollIntoView({ behavior: "smooth" });
  } catch (err) { avisar(err.message, true); }
}

function pintarFranjas() {
  estado.franjas.sort((a, b) => DIAS.indexOf(a.dia) - DIAS.indexOf(b.dia) || a.inicio.localeCompare(b.inicio));
  $("#tabla-franjas").innerHTML = estado.franjas.map((f, i) => `<tr><td>${DIAS_ES[f.dia]}</td><td>${f.inicio}</td><td>${f.fin}</td><td><button class="mini sec" data-quitar="${i}">Quitar</button></td></tr>`).join("") || '<tr><td colspan="4">Sin franjas.</td></tr>';
  $$("#tabla-franjas [data-quitar]").forEach((b) => b.addEventListener("click", () => { estado.franjas.splice(Number(b.dataset.quitar), 1); pintarFranjas(); }));
}
$("#fr-agregar").addEventListener("click", () => {
  const f = { dia: $("#fr-dia").value, inicio: $("#fr-inicio").value, fin: $("#fr-fin").value };
  if (!f.inicio || !f.fin || f.fin <= f.inicio) return avisar("La franja debe terminar después de iniciar", true);
  estado.franjas.push(f); pintarFranjas();
});
$("#fr-guardar").addEventListener("click", async () => {
  try {
    await api(`/api/empleados/${estado.empleadoHorario.id}/horario`, { method: "PUT", body: JSON.stringify({ franjas: estado.franjas }) });
    avisar("Horario guardado");
  } catch (err) { avisar(err.message, true); }
});
$("#dl-agregar").addEventListener("click", async () => {
  if (!$("#dl-fecha").value) return avisar("Elige una fecha", true);
  try {
    await api(`/api/empleados/${estado.empleadoHorario.id}/dias-libres`, { method: "POST", body: JSON.stringify({ fecha: $("#dl-fecha").value, motivo: $("#dl-motivo").value || null }) });
    $("#dl-motivo").value = ""; abrirHorario(estado.empleadoHorario.id);
  } catch (err) { avisar(err.message, true); }
});

async function cargarClientes() {
  try {
    const clientes = await api("/api/clientes");
    $("#tabla-clientes").innerHTML = clientes.map((c) => `<tr>
      <td>${esc(c.nombre)} ${c.marcado ? '<span class="marca">⚠ marcado</span>' : ""}</td><td>${esc(c.email)}</td><td>${esc(c.telefono || "—")}</td>
      <td>${c.inasistencias}</td>
      <td><input type="checkbox" data-cliente="${c.id}" ${c.exigeConfirmacion ? "checked" : ""} ${esAdmin ? "" : "disabled"} style="width:auto"></td></tr>`).join("") || '<tr><td colspan="5">Aún no hay clientes.</td></tr>';
    $$("#tabla-clientes [data-cliente]").forEach((c) => c.addEventListener("change", async () => {
      try { await api(`/api/clientes/${c.dataset.cliente}/exigir-confirmacion`, { method: "PATCH", body: JSON.stringify({ exige: c.checked }) }); avisar("Cliente actualizado"); }
      catch (err) { c.checked = !c.checked; avisar(err.message, true); }
    }));
  } catch (err) { avisar(err.message, true); }
}

$("#rp-hasta").value = hoyISO();
$("#rp-desde").value = sumarDias(hoyISO(), -30);
$("#rp-generar").addEventListener("click", cargarReporte);
async function cargarReporte() {
  try {
    const r = await api(`/api/reportes?desde=${$("#rp-desde").value}&hasta=${$("#rp-hasta").value}`);
    const max = Math.max(1, ...r.serviciosMasPedidos.map((s) => s.cantidad));
    $("#rp-resultado").innerHTML = `
      <div class="kpis">
        <div class="kpi"><b>${r.totalCitas}</b><span>Citas en el periodo</span></div>
        <div class="kpi"><b>${r.porEstado.ATENDIDA}</b><span>Atendidas</span></div>
        <div class="kpi"><b>${r.inasistencias}</b><span>Inasistencias</span></div>
        <div class="kpi"><b>${r.tasaInasistencia}%</b><span>Tasa de inasistencia</span></div>
        <div class="kpi"><b>${r.cancelacionesTardias}</b><span>Cancelaciones tardías</span></div>
      </div>
      <h3>Servicios más pedidos</h3>
      <table><tbody>${r.serviciosMasPedidos.map((s) => `<tr><td style="width:35%">${esc(s.servicio)}</td><td><div class="barra-h" style="width:${(s.cantidad / max) * 100}%"></div></td><td style="width:60px">${s.cantidad}</td></tr>`).join("") || '<tr><td>Sin datos.</td></tr>'}</tbody></table>
      <h3>Clientes marcados por inasistencias</h3>
      <table><tbody>${r.clientesMarcados.map((c) => `<tr><td>${esc(c.nombre)}</td><td>${esc(c.email)}</td><td>${c.inasistencias} inasistencias</td></tr>`).join("") || '<tr><td>Ninguno.</td></tr>'}</tbody></table>`;
  } catch (err) { avisar(err.message, true); }
}

async function cargarConfig() {
  try {
    const n = await api("/api/negocio");
    const f = $("#form-config");
    ["nombre", "telefono", "direccion", "anticipacionMinimaHoras", "horasCancelacionGratis", "intervaloSlotsMin", "limiteInasistencias"].forEach((k) => (f[k].value = n[k] ?? ""));
  } catch (err) { avisar(err.message, true); }
}
$("#form-config").addEventListener("submit", async (e) => {
  e.preventDefault();
  const d = datosForm(e.target);
  ["anticipacionMinimaHoras", "horasCancelacionGratis", "intervaloSlotsMin", "limiteInasistencias"].forEach((k) => (d[k] = Number(d[k])));
  try { await api("/api/negocio", { method: "PUT", body: JSON.stringify(d) }); avisar("Configuración guardada"); }
  catch (err) { avisar(err.message, true); }
});

cargarAgenda();
