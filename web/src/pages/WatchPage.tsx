import { useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import { api, ApiResponse, RenditionDto, VideoDto } from '../api/client';
import { HlsPlayer } from '../player/HlsPlayer';

interface VideoDetail {
  video: VideoDto;
  renditions: RenditionDto[];
}

export function WatchPage() {
  const { videoId } = useParams();
  const [detail, setDetail] = useState<VideoDetail | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!videoId) return;
    api
      .get<ApiResponse<VideoDetail>>(`/videos/${videoId}`)
      .then((res) => setDetail(res.data.data))
      .catch(() => setError('Video not found or failed to load.'));
  }, [videoId]);

  if (error) return <p style={{ color: '#f87171' }}>{error}</p>;
  if (!detail) return <p>Loading video...</p>;

  const { video } = detail;

  return (
    <div style={{ maxWidth: 960, margin: '0 auto' }}>
      {video.hlsMasterUrl ? (
        <HlsPlayer src={video.hlsMasterUrl} poster={video.thumbnailUrl} />
      ) : (
        <div style={{ padding: 48, background: '#1a1a1a', borderRadius: 8, textAlign: 'center' }}>
          Video status: <strong>{video.status}</strong>
        </div>
      )}
      <h1 style={{ fontSize: 22, marginTop: 16 }}>{video.title}</h1>
      <p style={{ color: '#aaa', whiteSpace: 'pre-wrap' }}>{video.description}</p>
    </div>
  );
}
