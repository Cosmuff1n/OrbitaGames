import axios from "axios";
import { cognitoManager } from "../auth/cognito.js";

export const httpClient = axios.create({
  baseURL: import.meta.env.VITE_BFF_URL || window.location.origin,
  timeout: 12000,
});

httpClient.interceptors.request.use(async (requestConfig) => {
  const currentUser = await cognitoManager.getUser();
  if (currentUser && !currentUser.expired && currentUser.access_token) {
    requestConfig.headers.Authorization = `Bearer ${currentUser.access_token}`;
  }
  return requestConfig;
});

export function apiErrorMessage(caughtException) {
  const serverMessage = caughtException.response?.data?.message;
  if (serverMessage) return serverMessage;
  if (caughtException.code === "ECONNABORTED")
    return "El servidor agotó el tiempo de respuesta.";
  return "No pudimos conectar con la tienda. Verifica el BFF.";
}

// En errores de autenticación, limpiar únicamente la sesión de cliente; la autorización siempre vive en el BFF.
httpClient.interceptors.response.use(
  (response) => response,
  async (caughtException) => {
    if (caughtException.response?.status === 401) {
      await cognitoManager.removeUser();
      window.dispatchEvent(new Event("orbita:session-expired"));
    }
    return Promise.reject(caughtException);
  },
);
