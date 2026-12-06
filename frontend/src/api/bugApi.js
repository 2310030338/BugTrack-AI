import axiosClient from './axiosClient';

export const bugApi = {
  getAll: async (filters = {}) => {
    const params = {};
    Object.entries(filters).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') {
        params[key] = value;
      }
    });
    const { data } = await axiosClient.get('/api/bugs', { params });
    return data;
  },
  getById: async (id) => {
    const { data } = await axiosClient.get(`/api/bugs/${id}`);
    return data;
  },
  create: async (payload) => {
    const { data } = await axiosClient.post('/api/bugs', payload);
    return data;
  },
  update: async (id, payload) => {
    const { data } = await axiosClient.put(`/api/bugs/${id}`, payload);
    return data;
  },
  remove: async (id) => {
    const { data } = await axiosClient.delete(`/api/bugs/${id}`);
    return data;
  },
  assign: async (bugId, developerId) => {
    const { data } = await axiosClient.put(`/api/bugs/${bugId}/assign/${developerId}`);
    return data;
  },
  updateStatus: async (bugId, status) => {
    const { data } = await axiosClient.put(`/api/bugs/${bugId}/status`, { status });
    return data;
  },
  suggestTriage: async (payload) => {
    const { data } = await axiosClient.post('/api/bugs/triage', payload);
    return data;
  }
};
