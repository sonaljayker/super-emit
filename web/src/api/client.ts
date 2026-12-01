import axios from 'axios';

export const api = axios.create({
  baseURL: '/api/v1',
  withCredentials: true,
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('super_emit_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

export interface VideoDto {
  id: string;
  channelId: string;
  title: string;
  description?: string;
  status: string;
  visibility: string;
  hlsMasterUrl?: string;
  thumbnailUrl?: string;
  durationSeconds?: number;
  viewCount: number;
  likeCount: number;
  tags: string[];
  publishedAt?: string;
  createdAt: string;
}

export interface RenditionDto {
  resolution: string;
  width: number;
  height: number;
  bitrateBps: number;
  playlistUrl: string;
}

export interface ApiResponse<T> {
  success: boolean;
  data: T;
}
