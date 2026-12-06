import axiosClient from './axiosClient';

export const projectApi = {
  getAll: async () => {
    const { data } = await axiosClient.get('/api/projects');
    return data;
  },
  getById: async (id) => {
    const { data } = await axiosClient.get(`/api/projects/${id}`);
    return data;
  },
  create: async (payload) => {
    const { data } = await axiosClient.post('/api/projects', payload);
    return data;
  },
  update: async (id, payload) => {
    const { data } = await axiosClient.put(`/api/projects/${id}`, payload);
    return data;
  },
  remove: async (id) => {
    const { data } = await axiosClient.delete(`/api/projects/${id}`);
    return data;
  }
};
