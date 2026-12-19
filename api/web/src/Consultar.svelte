<script>
  import { api, ESTADOS, TIPOS } from './api.js';
  import Historial from './Historial.svelte';

  let codigo = $state('');
  let tramite = $state(null);
  let error = $state('');

  async function consultar(e) {
    e.preventDefault();
    error = '';
    tramite = null;
    try {
      tramite = await api('/api/tramites/consulta', { body: { codigo } });
    } catch (err) {
      error = err.status === 404
        ? 'No hay ningún trámite con ese código. Revisa que esté completo.'
        : 'No se pudo consultar. Inténtalo de nuevo en unos minutos.';
    }
  }
</script>

<h1>Consultar un trámite</h1>
<form onsubmit={consultar}>
  <label for="codigo">Código de seguimiento</label>
  <input id="codigo" class="mono" bind:value={codigo} required maxlength="40" autocomplete="off" placeholder="XXXXX-XXXXX-XXXXX-XXXXX" />
  <button>Consultar</button>
</form>

{#if error}<p class="error" role="alert">{error}</p>{/if}
{#if tramite}
  <section class="resultado" role="status">
    <h2>{TIPOS[tramite.tipo]}: <span class="estado {tramite.estado}">{ESTADOS[tramite.estado]}</span></h2>
    <Historial cambios={tramite.historial} />
  </section>
{/if}
