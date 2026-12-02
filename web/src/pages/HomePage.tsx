import { useEffect, useState } from 'react';
import { api, ApiResponse, VideoDto } from '../api/client';
import { VideoCard } from '../components/VideoCard';

export function HomePage() {
  const [videos, setVideos] = useState<VideoDto[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api
      .get<ApiResponse<VideoDto[]>>('/feed/home')
      .then((res) => setVideos(res.data.data))
      .catch(() => setVideos([]))
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <p>Loading feed...</p>;

  return (
    <div>
      <h2 style={{ marginBottom: 16 }}>Home Feed</h2>
      {videos.length === 0 ? (
        <p style={{ color: '#aaa' }}>No published videos yet. Upload a video in Studio Upload.</p>
      ) : (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(280px, 1fr))', gap: 16 }}>
          {videos.map((v) => (
            <VideoCard key={v.id} video={v} />
          ))}
        </div>
      )}
    </div>
  );
}
