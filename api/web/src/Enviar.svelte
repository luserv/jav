<script>
  import { api, TIPOS } from './api.js';

  const vacio = { tipo: '', nombre: '', cedula: '', descripcion: '' };
  let datos = $state({ ...vacio });
  let codigo = $state('');
  let error = $state('');
  let enviando = $state(false);

  async function enviar(e) {
    e.preventDefault();
    error = '';
    enviando = true;
    try {
      codigo = (await api('/api/tramites', { body: datos })).codigo;
      datos = { ...vacio };
    } catch (err) {
      error = err.status === 400
        ? 'Revisa los datos. El número de cédula debe ser válido.'
        : 'No se pudo enviar el trámite. Inténtalo de nuevo en unos minutos.';
    } finally {
      enviando = false;
    }
  }
</script>

{#if codigo}
  <section class="listo" role="status">
    <h1>Trámite recibido</h1>
    <p>Este es tu código de seguimiento:</p>
    <p class="codigo">{codigo}</p>
    <p><strong>Guárdalo ahora.</strong> No se vuelve a mostrar y no se puede recuperar. Quien lo tenga puede ver el estado de tu trámite.</p>
    <button type="button" onclick={() => (codigo = '')}>Enviar otro trámite</button>
  </section>
{:else}
  <h1>Enviar un trámite</h1>
  <p class="intro">No necesitas una cuenta. Al enviarlo recibirás un código para consultar su estado.</p>
  <form onsubmit={enviar}>
    <label for="tipo">Tipo de trámite</label>
    <select id="tipo" bind:value={datos.tipo} required>
      <option value="" disabled>Elige una opción</option>
      {#each Object.entries(TIPOS) as [id, texto] (id)}<option value={id}>{texto}</option>{/each}
    </select>

    <label for="nombre">Nombres y apellidos</label>
    <input id="nombre" bind:value={datos.nombre} required maxlength="150" autocomplete="name" />

    <label for="cedula">Número de cédula</label>
    <input id="cedula" bind:value={datos.cedula} required pattern={'[0-9]{10}'} maxlength="10" inputmode="numeric" autocomplete="off" title="10 dígitos, sin guion" aria-describedby="ayuda-cedula" />
    <p class="ayuda" id="ayuda-cedula">10 dígitos, sin guion. Se guarda cifrada.</p>

    <label for="descripcion">Qué necesitas</label>
    <textarea id="descripcion" bind:value={datos.descripcion} required maxlength="2000" rows="6"></textarea>

    {#if error}<p class="error" role="alert">{error}</p>{/if}
    <button disabled={enviando}>{enviando ? 'Enviando…' : 'Enviar trámite'}</button>
  </form>
{/if}
