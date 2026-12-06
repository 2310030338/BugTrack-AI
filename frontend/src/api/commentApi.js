import axiosClient from './axiosClient';

export const commentApi = {
  getByBugId: async (bugId) => {
    const { data } = await axiosClient.get(`/api/bugs/${bugId}/comments`);
    return data;
  },
  createForBug: async (bugId, payload) => {
    const { data } = await axiosClient.post(`/api/bugs/${bugId}/comments`, payload);
    return data;
  },
  remove: async (commentId) => {
    const { data } = await axiosClient.delete(`/api/comments/${commentId}`);
    return data;
  }
};
