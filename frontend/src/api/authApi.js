import axiosClient from './axiosClient';

export const authApi = {
  login: async (payload) => {
    const { data } = await axiosClient.post('/api/auth/login', payload);
    return data;
  },
  register: async (payload) => {
    const { data } = await axiosClient.post('/api/auth/register', payload);
    return data;
  }
};
