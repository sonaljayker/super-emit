import { useEffect, useState } from 'react';
import { api, ApiResponse, VideoDto } from '../api/client';
import { VideoCard } from '../components/VideoCard';

export function TrendingPage() {
  const [videos, setVideos] = useState<VideoDto[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api
      .get<ApiResponse<VideoDto[]>>('/feed/trending')
      .then((res) => setVideos(res.data.data))
      .catch(() => setVideos([]))
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <p>Loading trending videos...</p>;

  return (
    <div>
      <h2 style={{ marginBottom: 16 }}>Trending</h2>
      {videos.length === 0 ? (
        <p style={{ color: '#aaa' }}>No trending videos yet.</p>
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
