import { httpClient } from "./http.js";

export const usersApi = {

  async me() {
    return (await httpClient.get("/api/profile/me")).data;
  },

  async updateMe(profile) {
    return (await httpClient.put("/api/profile/me", profile)).data;
  },

  async list() {
    return (await httpClient.get("/api/admin/users")).data;
  },

  async create(profile) {
    return (await httpClient.post("/api/admin/users", profile)).data;
  },

  async update(profileId, profile) {
    return (await httpClient.put(`/api/admin/users/${profileId}`, profile))
      .data;
  },

  async delete(profileId) {
    await httpClient.delete(`/api/admin/users/${profileId}`);
  },
  
};
