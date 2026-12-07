import { UserManager, WebStorageStateStore } from "oidc-client-ts";

// Cognito OAuth2 Authorization Code + PKCE. Ninguna contraseña pasa por React.
const publicOrigin =
  import.meta.env.VITE_PUBLIC_ORIGIN || window.location.origin;
export const cognitoManager = new UserManager({
  authority: import.meta.env.VITE_COGNITO_AUTHORITY,
  client_id: import.meta.env.VITE_COGNITO_CLIENT_ID,
  redirect_uri: `${publicOrigin}/auth/callback`,
  post_logout_redirect_uri: `${publicOrigin}/`,
  response_type: "code",
  scope: "openid email profile",
  userStore: new WebStorageStateStore({ store: window.sessionStorage }),
  automaticSilentRenew: false,
});

export function sessionFromUser(user) {
  if (!user || user.expired || !user.access_token) return null;
  // Decodificación únicamente para la navegación visual; Spring Security vuelve a verificar el JWT.
  const encodedPayload = user.access_token.split(".")[1];
  const normalizedPayload = encodedPayload
    .replace(/-/g, "+")
    .replace(/_/g, "/");
  const tokenClaims = JSON.parse(atob(normalizedPayload));
  const groups = tokenClaims["cognito:groups"] || [];
  if (!groups.includes("MEMBER") && !groups.includes("ADMIN")) return null;
  return {
    sub: tokenClaims.sub,
    name: user.profile.name || user.profile.email || "Miembro",
    email: user.profile.email || "",
    role: groups.includes("ADMIN") ? "admin" : "member",
  };
}

export async function beginLogin() {
  await cognitoManager.signinRedirect();
}

export async function beginRegistration() {
  await cognitoManager.signinRedirect({
    extraQueryParams: { screen_hint: "signup" },
  });
}

let pendingCallback = null;
export async function completeLogin() {
  if (!pendingCallback)
    pendingCallback = cognitoManager.signinRedirectCallback();
  const authenticatedUser = await pendingCallback;
  return sessionFromUser(authenticatedUser);
}

export async function logoutFromCognito() {
  await cognitoManager.removeUser();
  const cognitoDomain = import.meta.env.VITE_COGNITO_DOMAIN;
  if (!cognitoDomain)
    throw new Error(
      "Falta configurar VITE_COGNITO_DOMAIN para el cierre de sesión.",
    );

  const logoutUrl = new URL(`${cognitoDomain.replace(/\/$/, "")}/logout`);
  logoutUrl.searchParams.set(
    "client_id",
    import.meta.env.VITE_COGNITO_CLIENT_ID,
  );

  logoutUrl.searchParams.set("logout_uri", `${publicOrigin}/`);
  window.location.assign(logoutUrl.toString());
}

export async function currentSession() {
  return sessionFromUser(await cognitoManager.getUser());
}
