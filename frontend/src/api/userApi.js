import axiosClient from './axiosClient';

export const userApi = {
  getAll: async () => {
    const { data } = await axiosClient.get('/api/users');
    return data;
  },
  getById: async (id) => {
    const { data } = await axiosClient.get(`/api/users/${id}`);
    return data;
  },
  create: async (payload) => {
    const { data } = await axiosClient.post('/api/users', payload);
    return data;
  },
  update: async (id, payload) => {
    const { data } = await axiosClient.put(`/api/users/${id}`, payload);
    return data;
  },
  remove: async (id) => {
    const { data } = await axiosClient.delete(`/api/users/${id}`);
    return data;
  }
};
