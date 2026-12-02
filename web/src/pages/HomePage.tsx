import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, ApiResponse, VideoDto } from '../api/client';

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
            <Link
              key={v.id}
              to={`/watch/${v.id}`}
              style={{ textDecoration: 'none', color: 'inherit', background: '#1a1a1a', borderRadius: 8, overflow: 'hidden' }}
            >
              <div style={{ height: 160, background: '#272727', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                {v.thumbnailUrl ? (
                  <img src={v.thumbnailUrl} alt={v.title} style={{ width: '100%', height: '100%', objectFit: 'cover' }} />
                ) : (
                  <span style={{ color: '#888' }}>{v.status}</span>
                )}
              </div>
              <div style={{ padding: 12 }}>
                <div style={{ fontWeight: 600 }}>{v.title}</div>
                <div style={{ fontSize: 12, color: '#aaa', marginTop: 4 }}>{v.viewCount} views</div>
              </div>
            </Link>
          ))}
        </div>
      )}
    </div>
  );
}
