<script>
  import { api, ESTADOS, fecha, TIPOS } from './api.js';
  import { entrar, iniciar, salir, token } from './login.js';
  import Historial from './Historial.svelte';

  const POR_PAGINA = 20;

  let cuenta = $state(null);
  let cargando = $state(true);
  let lista = $state([]);
  let filtro = $state('');
  let pagina = $state(0);
  let actual = $state(null);
  let nota = $state('');
  let error = $state('');

  const esAdmin = $derived(cuenta?.idTokenClaims?.roles?.includes('ADMIN'));
  const siguientes = $derived(
    !actual ? []
      : actual.estado === 'RECIBIDO' ? [['EN_REVISION', 'Pasar a revisión']]
      : actual.estado === 'EN_REVISION' ? [['APROBADO', 'Aprobar'], ['RECHAZADO', 'Rechazar']]
      : esAdmin ? [['EN_REVISION', 'Reabrir']] : []
  );

  async function intentar(accion) {
    error = '';
    try {
      await accion();
    } catch (err) {
      error = err.status === 403 ? 'Tu cuenta no tiene el rol de funcionario.'
        : err.status === 409 ? 'Otra persona cambió este trámite. Ábrelo de nuevo para ver su estado.'
        : 'No se pudo completar la acción. Inténtalo de nuevo.';
    }
  }

  const cargar = () => intentar(async () => {
    const q = new URLSearchParams({ pagina, ...(filtro && { estado: filtro }) });
    lista = await api(`/api/tramites?${q}`, { token: await token() });
  });

  const abrir = (id) => intentar(async () => {
    actual = await api(`/api/tramites/${id}`, { token: await token() });
    nota = '';
  });

  const cambiar = (estado) => {
    if (estado === 'RECHAZADO' && !nota.trim()) {
      error = 'Escribe en la nota el motivo del rechazo.';
      return;
    }
    return intentar(async () => {
      actual = await api(`/api/tramites/${actual.id}/estado`, { token: await token(), body: { estado, nota } });
      nota = '';
    });
  };

  function volver() {
    actual = null;
    cargar();
  }

  function ir(n) {
    pagina = n;
    cargar();
  }

  intentar(async () => {
    try {
      cuenta = await iniciar();
    } finally {
      cargando = false;
    }
    if (cuenta) await cargar();
  });
</script>

{#if cargando}
  <p role="status">Cargando…</p>
{:else if !cuenta}
  <h1>Funcionarios</h1>
  <p class="intro">Entra con tu cuenta institucional de Microsoft.</p>
  <button type="button" onclick={() => intentar(entrar)}>Iniciar sesión</button>
{:else if actual}
  <button type="button" class="enlace" onclick={volver}>Volver a la lista</button>
  <h1>{TIPOS[actual.tipo]} n.º {actual.id} <span class="estado {actual.estado}">{ESTADOS[actual.estado]}</span></h1>
  <dl>
    <dt>Nombre</dt><dd>{actual.nombre}</dd>
    <dt>Cédula</dt><dd>{actual.cedula}</dd>
    <dt>Solicitud</dt><dd class="texto">{actual.descripcion}</dd>
  </dl>
  {#if siguientes.length}
    <label for="nota">Nota para el ciudadano</label>
    <textarea id="nota" bind:value={nota} maxlength="500" rows="3"></textarea>
    <div class="acciones">
      {#each siguientes as [estado, texto] (estado)}
        <button type="button" class:peligro={estado === 'RECHAZADO'} onclick={() => cambiar(estado)}>{texto}</button>
      {/each}
    </div>
  {/if}
  <h2>Historial</h2>
  <Historial cambios={actual.historial} />
{:else}
  <div class="titulo">
    <h1>Trámites</h1>
    <button type="button" class="enlace" onclick={salir}>Cerrar sesión</button>
  </div>
  <label for="filtro">Estado</label>
  <select id="filtro" bind:value={filtro} onchange={() => ir(0)}>
    <option value="">Todos</option>
    {#each Object.entries(ESTADOS) as [id, texto] (id)}<option value={id}>{texto}</option>{/each}
  </select>
  {#if lista.length}
    <div class="tabla">
      <table>
        <thead><tr><th>N.º</th><th>Tipo</th><th>Nombre</th><th>Recibido</th><th>Estado</th></tr></thead>
        <tbody>
          {#each lista as t (t.id)}
            <tr>
              <td><button type="button" class="enlace" onclick={() => abrir(t.id)} aria-label={`Abrir trámite ${t.id}`}>{t.id}</button></td>
              <td>{TIPOS[t.tipo]}</td>
              <td>{t.nombre}</td>
              <td>{fecha(t.creado)}</td>
              <td><span class="estado {t.estado}">{ESTADOS[t.estado]}</span></td>
            </tr>
          {/each}
        </tbody>
      </table>
    </div>
  {:else if !error}
    <p>No hay trámites para mostrar.</p>
  {/if}
  <div class="acciones">
    {#if pagina > 0}<button type="button" onclick={() => ir(pagina - 1)}>Anterior</button>{/if}
    {#if lista.length === POR_PAGINA}<button type="button" onclick={() => ir(pagina + 1)}>Siguiente</button>{/if}
  </div>
{/if}

{#if error}<p class="error" role="alert">{error}</p>{/if}
