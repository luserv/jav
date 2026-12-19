<script>
  import { ESTADOS, fecha } from './api.js';
  let { cambios } = $props();
</script>

<ol class="historial">
  {#each cambios as c}
    <li>
      <strong>{ESTADOS[c.estado]}</strong>
      <span class="ayuda">{fecha(c.fecha)}{c.autor ? ` · ${c.autor}` : ''}</span>
      {#if c.nota}<p>{c.nota}</p>{/if}
    </li>
  {/each}
</ol>
