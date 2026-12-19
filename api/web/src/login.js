import { InteractionRequiredAuthError, PublicClientApplication } from '@azure/msal-browser';
import { api } from './api.js';

let msal;
let scopes;

/** Finishes a login redirect, if there is one, and returns the signed-in account or null. */
export async function iniciar() {
  if (!msal) {
    const { clientId, authority } = await api('/api/config');
    scopes = [`${clientId}/access_as_user`];
    const app = new PublicClientApplication({
      auth: { clientId, authority, redirectUri: `${location.origin}/` }
    });
    await app.initialize();
    const respuesta = await app.handleRedirectPromise();
    if (respuesta) app.setActiveAccount(respuesta.account);
    msal = app;
  }
  return msal.getActiveAccount();
}

export const entrar = () => msal.loginRedirect({ scopes });
export const salir = () => msal.logoutRedirect();

export async function token() {
  try {
    return (await msal.acquireTokenSilent({ scopes })).accessToken;
  } catch (error) {
    if (!(error instanceof InteractionRequiredAuthError)) throw error;
    await msal.acquireTokenRedirect({ scopes });
  }
}
