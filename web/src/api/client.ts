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
  commentCount: number;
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

export interface ChannelDto {
  id: string;
  ownerUserId: string;
  handle: string;
  name: string;
  description?: string;
  avatarUrl?: string;
  bannerUrl?: string;
  subscriberCount: number;
  videoCount: number;
  verified: boolean;
}

export interface ReactionSummaryDto {
  likeCount: number;
  dislikeCount: number;
  userReaction: 'LIKE' | 'DISLIKE' | 'NONE';
}

export interface SubscriptionStatusDto {
  subscribed: boolean;
  subscriberCount: number;
}

export interface CommentDto {
  id: string;
  videoId: string;
  userId: string;
  authorName: string;
  authorAvatarUrl?: string;
  parentCommentId?: string;
  body: string;
  likeCount: number;
  createdAt: string;
  replies: CommentDto[];
}

export interface PlaylistDto {
  id: string;
  ownerUserId: string;
  title: string;
  description?: string;
  visibility: string;
  itemCount: number;
  createdAt: string;
}

export interface PlaylistDetailDto {
  playlist: PlaylistDto;
  videos: VideoDto[];
}

export interface WatchHistoryItemDto {
  video: VideoDto;
  progressSeconds: number;
  watchedAt: string;
}

export interface SearchResponse {
  videos: VideoDto[];
  channels: ChannelDto[];
}

export interface ApiResponse<T> {
  success: boolean;
  data: T;
}
