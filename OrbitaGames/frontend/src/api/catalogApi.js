import { httpClient } from "./http.js";

export const catalogApi = {

  async listProducts() {
    return (await httpClient.get("/api/products")).data;
  },
  
  async product(productId) {
    return (await httpClient.get(`/api/products/${productId}`)).data;
  },

  async categories() {
    return (await httpClient.get("/api/categories")).data;
  },

  async priceTiers() {
    return (await httpClient.get("/api/price-tiers")).data;
  },

  async createProduct(product) {
    return (await httpClient.post("/api/admin/products", product)).data;
  },

  async updateProduct(productId, product) {
    return (await httpClient.put(`/api/admin/products/${productId}`, product))
      .data;
  },
  
  async deleteProduct(productId) {
    await httpClient.delete(`/api/admin/products/${productId}`);
  },

  async createCategory(name) {
    return (await httpClient.post("/api/admin/categories", { name })).data;
  },

  async updateCategory(categoryId, name) {
    return (
      await httpClient.put(`/api/admin/categories/${categoryId}`, { name })
    ).data;
  },

  async deleteCategory(categoryId) {
    await httpClient.delete(`/api/admin/categories/${categoryId}`);
  },

  async updatePriceTier(tierCode, amount) {
    return (
      await httpClient.put(`/api/admin/price-tiers/${tierCode}`, { amount })
    ).data;
  },

  async adjustStock(productId, delta) {
    return (
      await httpClient.post(`/api/admin/products/${productId}/stock`, { delta })
    ).data;
  },

  async reserve(productId, quantity) {
    return (await httpClient.post("/api/reservations", { productId, quantity }))
      .data;
  },

  async adjustReservation(reservationId, quantity) {
    return (
      await httpClient.put(`/api/reservations/${reservationId}`, { quantity })
    ).data;
  },

  async releaseReservation(reservationId) {
    await httpClient.delete(`/api/reservations/${reservationId}`);
  },
  
};
