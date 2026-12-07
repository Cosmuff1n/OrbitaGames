import { httpClient } from "./http.js";

export const ordersApi = {

  async checkout(checkout, authenticated) {
    const endpoint = authenticated ? "/api/orders" : "/api/orders/guest";
    return (await httpClient.post(endpoint, checkout)).data;
  },

  async mine() {
    return (await httpClient.get("/api/orders/mine")).data;
  },
  
  async adminList() {
    return (await httpClient.get("/api/admin/orders")).data;
  },

  async order(orderId) {
    return (await httpClient.get(`/api/orders/${orderId}`)).data;
  },
  
};
