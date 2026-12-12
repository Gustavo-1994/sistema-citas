async function pintarFranjasDisponibles({ slug, servicioId, empleadoId, fecha, contenedor, alElegir }) {
  contenedor.innerHTML = '<p class="ayuda">Buscando horarios…</p>';
  const params = new URLSearchParams({ servicioId, fecha });
  if (empleadoId) params.set("empleadoId", empleadoId);
  try {
    const d = await api(`/api/public/negocios/${slug}/disponibilidad?${params}`, { publico: true });
    const conCupo = d.empleados.filter((e) => e.inicios.length);
    if (!conCupo.length) { contenedor.innerHTML = '<p class="ayuda">No hay horarios disponibles ese día. Prueba otra fecha.</p>'; return; }
    contenedor.innerHTML = conCupo.map((e) => `<h3>${esc(e.empleadoNombre)}</h3><div class="slots">${e.inicios
      .map((i) => `<button type="button" data-empleado="${e.empleadoId}" data-inicio="${i}">${hora(i)}</button>`).join("")}</div>`).join("");
    $$("[data-inicio]", contenedor).forEach((b) => b.addEventListener("click", () => {
      $$("[data-inicio]", contenedor).forEach((x) => x.classList.toggle("sel", x === b));
      alElegir({ empleadoId: Number(b.dataset.empleado), inicio: b.dataset.inicio });
    }));
  } catch (err) { contenedor.innerHTML = `<p class="ayuda">${esc(err.message)}</p>`; }
}
