import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, ApiResponse, ChannelDto, VideoDto } from '../api/client';
import { VideoCard } from '../components/VideoCard';

export function SubscriptionsPage() {
  const [channels, setChannels] = useState<ChannelDto[]>([]);
  const [videos, setVideos] = useState<VideoDto[]>([]);
  const [loading, setLoading] = useState(true);
  const isLoggedIn = Boolean(localStorage.getItem('super_emit_token'));

  useEffect(() => {
    if (!isLoggedIn) {
      setLoading(false);
      return;
    }
    Promise.all([
      api.get<ApiResponse<ChannelDto[]>>('/subscriptions/mine').then((r) => r.data.data).catch(() => []),
      api.get<ApiResponse<VideoDto[]>>('/feed/subscriptions').then((r) => r.data.data).catch(() => []),
    ])
      .then(([chans, vids]) => {
        setChannels(chans);
        setVideos(vids);
      })
      .finally(() => setLoading(false));
  }, [isLoggedIn]);

  if (!isLoggedIn) {
    return (
      <p style={{ color: '#aaa' }}>
        Please <Link to="/login" style={{ color: '#ef4444' }}>sign in</Link> to view your subscriptions.
      </p>
    );
  }

  if (loading) return <p>Loading subscriptions...</p>;

  return (
    <div>
      <h2 style={{ marginBottom: 16 }}>Subscriptions</h2>
      {channels.length > 0 && (
        <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', marginBottom: 24 }}>
          {channels.map((c) => (
            <Link
              key={c.id}
              to={`/c/${c.handle}`}
              style={{ padding: '6px 14px', background: '#1a1a1a', border: '1px solid #333', borderRadius: 18, color: '#f1f1f1', textDecoration: 'none', fontSize: 14 }}
            >
              {c.name} (@{c.handle})
            </Link>
          ))}
        </div>
      )}
      {videos.length === 0 ? (
        <p style={{ color: '#aaa' }}>No videos from your subscribed channels yet.</p>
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
