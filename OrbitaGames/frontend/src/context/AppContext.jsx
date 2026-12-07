import { createContext, useContext, useEffect, useRef, useState } from "react";
import { catalogApi } from "../api/catalogApi.js";
import { ordersApi } from "../api/ordersApi.js";
import { usersApi } from "../api/usersApi.js";
import { apiErrorMessage } from "../api/http.js";
import {
  beginLogin,
  beginRegistration,
  completeLogin,
  currentSession,
  logoutFromCognito,
} from "../auth/cognito.js";

const StoreContext = createContext(null);
const CART_STORAGE_KEY = "orbita-games-cart-v3";

function restoreCart() {
  try {
    const parsed = JSON.parse(
      window.localStorage.getItem(CART_STORAGE_KEY) || "[]",
    );
    return Array.isArray(parsed)
      ? parsed.filter(
          (line) =>
            Number.isInteger(line.productId) && Number.isInteger(line.quantity),
        )
      : [];
  } catch (caughtException) {
    return [];
  }
}

// El backend es fuente única de productos, usuarios y pedidos; únicamente el carrito es local.
export function AppProvider({ children }) {
  const [data, setData] = useState({
    products: [],
    categories: [],
    categoryRecords: [],
    priceTiers: [],
    users: [],
    orders: [],
    cart: restoreCart(),
    lastOrderId: null,
  });
  
  const [session, setSession] = useState(null);
  const [sessionLoaded, setSessionLoaded] = useState(false);
  const [catalogLoading, setCatalogLoading] = useState(true);
  const [notice, setNotice] = useState(null);
  const [reservationClock, setReservationClock] = useState(Date.now());
  const lastCheckoutKey = useRef(null);

  useEffect(() => {
    window.localStorage.setItem(CART_STORAGE_KEY, JSON.stringify(data.cart));
  }, [data.cart]);
  useEffect(() => {
    const interval = window.setInterval(
      () => setReservationClock(Date.now()),
      1000,
    );
    return () => window.clearInterval(interval);
  }, []);
  useEffect(() => {
    const handleExpiredSession = () => {
      setSession(null);
      setNotice({
        type: "danger",
        text: "Tu sesión expiró. Vuelve a iniciar sesión.",
      });
    };
    window.addEventListener("orbita:session-expired", handleExpiredSession);
    currentSession()
      .then((currentUser) => {
        setSession(currentUser);
        setSessionLoaded(true);
      })
      .catch((caughtException) => {
        setNotice({ type: "danger", text: "No se pudo recuperar la sesión." });
        setSessionLoaded(true);
      });
    return () =>
      window.removeEventListener(
        "orbita:session-expired",
        handleExpiredSession,
      );
  }, []);

  async function refreshCatalog() {
    try {
      const [products, categoryRecords, priceTiers] = await Promise.all([
        catalogApi.listProducts(),
        catalogApi.categories(),
        catalogApi.priceTiers(),
      ]);
      setData((current) => ({
        ...current,
        products,
        categories: categoryRecords.map((category) => category.name),
        categoryRecords,
        priceTiers,
      }));
      setCatalogLoading(false);
      return true;
    } catch (caughtException) {
      setCatalogLoading(false);
      setNotice({ type: "danger", text: apiErrorMessage(caughtException) });
      return false;
    }
  }
  useEffect(() => {
    refreshCatalog();
    const catalogPolling = window.setInterval(() => {
      refreshCatalog();
    }, 5000);
    return () => window.clearInterval(catalogPolling);
  }, []);

  async function refreshOrders(activeSession = session) {
    if (!activeSession) return;
    try {
      const orders =
        activeSession.role === "admin"
          ? await ordersApi.adminList()
          : await ordersApi.mine();
      setData((current) => ({ ...current, orders }));
    } catch (caughtException) {
      setNotice({ type: "danger", text: apiErrorMessage(caughtException) });
    }
  }
  async function refreshUsers() {
    try {
      const users = await usersApi.list();
      setData((current) => ({ ...current, users }));
    } catch (caughtException) {
      setNotice({ type: "danger", text: apiErrorMessage(caughtException) });
    }
  }
  useEffect(() => {
    if (session?.role === "admin") {
      refreshOrders(session);
      refreshUsers();
    } else if (session?.role === "member") refreshOrders(session);
  }, [session?.sub]);

  function showSuccess(message) {
    setNotice({ type: "success", text: message });
  }
  function showError(caughtException) {
    setNotice({ type: "danger", text: apiErrorMessage(caughtException) });
  }

  async function performAdmin(operation, message, refresh = refreshCatalog) {
    try {
      const result = await operation();
      if (refresh) await refresh();
      showSuccess(message);
      return result;
    } catch (caughtException) {
      showError(caughtException);
      return null;
    }
  }

  // Solamente los invitados usan carrito sin reserva. Los miembros solicitan reserva real al agregar.
  async function addToCart(productId, quantity = 1) {
    const product = data.products.find(
      (candidate) => candidate.id === Number(productId),
    );
    const requestedQuantity = Number(quantity);
    if (
      !product ||
      !Number.isInteger(requestedQuantity) ||
      requestedQuantity < 1
    ) {
      setNotice({ type: "danger", text: "Producto o cantidad inválida." });
      return false;
    }
    const existing = data.cart.find(
      (line) => line.productId === Number(productId),
    );
    const finalQuantity = requestedQuantity + (existing?.quantity || 0);
    if (!session && finalQuantity > product.stock) {
      setNotice({ type: "danger", text: "Stock insuficiente." });
      return false;
    }
    try {
      const reservation = session
        ? existing?.reservationId && Date.parse(existing.expiresAt) > Date.now()
          ? await catalogApi.adjustReservation(
              existing.reservationId,
              finalQuantity,
            )
          : await catalogApi.reserve(product.id, finalQuantity)
        : null;
      setData((current) => ({
        ...current,
        cart: [
          ...current.cart.filter((line) => line.productId !== product.id),
          {
            productId: product.id,
            quantity: finalQuantity,
            reservationId: reservation?.reservationId || null,
            expiresAt: reservation?.expiresAt || null,
          },
        ],
      }));
      showSuccess(
        session
          ? "Cantidad reservada temporalmente."
          : "Producto agregado al carrito.",
      );
      return true;
    } catch (caughtException) {
      showError(caughtException);
      return false;
    }
  }

  async function changeCartQuantity(productId, quantity) {
    const requestedQuantity = Number(quantity);
    if (!Number.isInteger(requestedQuantity) || requestedQuantity < 0)
      return false;
    const existing = data.cart.find(
      (line) => line.productId === Number(productId),
    );
    if (!existing) return false;
    if (requestedQuantity === 0) return removeFromCart(productId);
    const product = data.products.find(
      (candidate) => candidate.id === Number(productId),
    );
    if (!session && requestedQuantity > (product?.stock || 0)) {
      setNotice({ type: "danger", text: "Stock insuficiente." });
      return false;
    }
    try {
      const reservation = session
        ? existing.reservationId && Date.parse(existing.expiresAt) > Date.now()
          ? await catalogApi.adjustReservation(
              existing.reservationId,
              requestedQuantity,
            )
          : await catalogApi.reserve(productId, requestedQuantity)
        : null;
      setData((current) => ({
        ...current,
        cart: current.cart.map((line) =>
          line.productId === Number(productId)
            ? {
                ...line,
                quantity: requestedQuantity,
                reservationId: reservation?.reservationId || null,
                expiresAt: reservation?.expiresAt || null,
              }
            : line,
        ),
      }));
      showSuccess("Cantidad actualizada.");
      return true;
    } catch (caughtException) {
      showError(caughtException);
      return false;
    }
  }
  async function removeFromCart(productId) {
    const existing = data.cart.find(
      (line) => line.productId === Number(productId),
    );
    try {
      if (session && existing?.reservationId)
        await catalogApi.releaseReservation(existing.reservationId);
      setData((current) => ({
        ...current,
        cart: current.cart.filter(
          (line) => line.productId !== Number(productId),
        ),
      }));
      showSuccess("Producto retirado.");
      return true;
    } catch (caughtException) {
      showError(caughtException);
      return false;
    }
  }
  async function clearCart() {
    try {
      if (session) {
        for (const line of data.cart)
          if (line.reservationId)
            await catalogApi.releaseReservation(line.reservationId);
      }
      setData((current) => ({ ...current, cart: [] }));
      showSuccess("Carrito vaciado.");
      return true;
    } catch (caughtException) {
      showError(caughtException);
      return false;
    }
  }

  async function checkout(customer, simulateFailure) {
    const idempotencyKey = lastCheckoutKey.current || crypto.randomUUID();
    lastCheckoutKey.current = idempotencyKey;
    try {
      const lines = data.cart.map((line) => ({
        productId: line.productId,
        quantity: line.quantity,
        reservationId: session ? line.reservationId : null,
      }));
      if (
        session &&
        data.cart.some(
          (line) =>
            !line.reservationId || Date.parse(line.expiresAt) <= Date.now(),
        )
      ) {
        setNotice({
          type: "danger",
          text: "Una reserva venció. Actualiza el carrito para continuar.",
        });
        return null;
      }
      const order = await ordersApi.checkout(
        { idempotencyKey, customer, lines, simulateFailure },
        Boolean(session),
      );
      setData((current) => ({
        ...current,
        orders: [
          order,
          ...current.orders.filter((existing) => existing.id !== order.id),
        ],
        cart:
          order.status === "pagado"
            ? []
            : order.status === "rechazado" && session
              ? current.cart.map((cartLine) => ({
                  ...cartLine,
                  reservationId: null,
                  expiresAt: null,
                }))
              : current.cart,
        lastOrderId: order.id,
      }));
      if (order.status !== "pendiente") lastCheckoutKey.current = null;
      await refreshCatalog();
      return order;
    } catch (caughtException) {
      // Fallo explícito de validación: el siguiente intento es una nueva intención de compra.
      // Ante fallas de red o resultados inciertos, conservar la clave para evitar doble venta.
      if (caughtException.response && caughtException.response.status < 500)
        lastCheckoutKey.current = null;
      showError(caughtException);
      return null;
    }
  }

  async function finishLogin() {
    const currentUser = await completeLogin();
    setSession(currentUser);
    setSessionLoaded(true);
    if (currentUser?.email) {
      try {
        await usersApi.updateMe({
          name: currentUser.name,
          email: currentUser.email,
        });
      } catch (caughtException) {
        setNotice({
          type: "danger",
          text: `Inicio de sesión correcto; perfil pendiente: ${apiErrorMessage(caughtException)}`,
        });
      }
    }
    return currentUser;
  }
  async function logout() {
    setSession(null);
    setData((current) => ({ ...current, cart: [], orders: [], users: [] }));
    await logoutFromCognito();
  }
  const value = {
    data,
    session,
    sessionLoaded,
    catalogLoading,
    reservationClock,
    login: beginLogin,
    register: beginRegistration,
    finishLogin,
    logout,
    addToCart,
    changeCartQuantity,
    removeFromCart,
    clearCart,
    checkout,
    refreshCatalog,
    refreshOrders,
    refreshUsers,
    performAdmin,
    notice,
    clearNotice: () => setNotice(null),
  };
  return (
    <StoreContext.Provider value={value}>{children}</StoreContext.Provider>
  );
}
export function useApp() {
  const context = useContext(StoreContext);
  if (!context) throw new Error("useApp requiere AppProvider.");
  return context;
}
