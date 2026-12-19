export const TIPOS = { SOLICITUD: 'Solicitud', PERMISO: 'Permiso', RECLAMO: 'Reclamo' };
export const ESTADOS = {
  RECIBIDO: 'Recibido',
  EN_REVISION: 'En revisión',
  APROBADO: 'Aprobado',
  RECHAZADO: 'Rechazado'
};

export const fecha = (iso) =>
  new Date(iso).toLocaleString('es-EC', { dateStyle: 'long', timeStyle: 'short' });

/** Calls the API. Throws an Error with the HTTP status in `status`. */
export async function api(ruta, { body, token } = {}) {
  const res = await fetch(ruta, {
    method: body ? 'POST' : 'GET',
    headers: {
      ...(body && { 'Content-Type': 'application/json' }),
      ...(token && { Authorization: `Bearer ${token}` })
    },
    body: body && JSON.stringify(body)
  });
  if (!res.ok) throw Object.assign(new Error(`HTTP ${res.status}`), { status: res.status });
  return res.json();
}
