<script>
  import Enviar from './Enviar.svelte';
  import Consultar from './Consultar.svelte';

  const vistas = { enviar: 'Enviar trámite', consultar: 'Consultar', funcionarios: 'Funcionarios' };

  // Entra ID returns to "/" with the answer in the hash.
  const vuelveDelLogin = /[#&](code|error)=/.test(location.hash);
  let vista = $state(vuelveDelLogin ? 'funcionarios' : 'enviar');
</script>

<header>
  <div class="ancho">
    <p class="marca">Trámites ciudadanos</p>
    <nav aria-label="Secciones">
      {#each Object.entries(vistas) as [id, texto] (id)}
        <button type="button" aria-current={vista === id ? 'page' : undefined} onclick={() => (vista = id)}>{texto}</button>
      {/each}
    </nav>
  </div>
</header>

<p class="aviso"><span class="ancho">Proyecto de demostración. No ingreses datos personales reales.</span></p>

<main class="ancho">
  {#if vista === 'enviar'}
    <Enviar />
  {:else if vista === 'consultar'}
    <Consultar />
  {:else}
    {#await import('./Funcionarios.svelte') then { default: Funcionarios }}
      <Funcionarios />
    {:catch}
      <p class="error" role="alert">No se pudo cargar esta sección. Recarga la página.</p>
    {/await}
  {/if}
</main>
