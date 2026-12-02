import { useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import { api, ApiResponse, ChannelDto, SubscriptionStatusDto, VideoDto } from '../api/client';
import { VideoCard } from '../components/VideoCard';

export function ChannelPage() {
  const { handleOrId } = useParams();
  const [channel, setChannel] = useState<ChannelDto | null>(null);
  const [videos, setVideos] = useState<VideoDto[]>([]);
  const [subStatus, setSubStatus] = useState<SubscriptionStatusDto>({ subscribed: false, subscriberCount: 0 });
  const [error, setError] = useState<string | null>(null);
  const isLoggedIn = Boolean(localStorage.getItem('super_emit_token'));

  useEffect(() => {
    if (!handleOrId) return;
    setError(null);
    api
      .get<ApiResponse<ChannelDto>>(`/channels/${handleOrId}`)
      .then((res) => {
        const ch = res.data.data;
        setChannel(ch);
        api
          .get<ApiResponse<VideoDto[]>>(`/channels/${ch.id}/videos`)
          .then((vRes) => setVideos(vRes.data.data))
          .catch(() => setVideos([]));
        api
          .get<ApiResponse<SubscriptionStatusDto>>(`/channels/${ch.id}/subscription`)
          .then((sRes) => setSubStatus(sRes.data.data))
          .catch(() => undefined);
      })
      .catch(() => setError('Channel not found.'));
  }, [handleOrId]);

  const handleToggleSubscribe = async () => {
    if (!channel || !isLoggedIn) return;
    const res = subStatus.subscribed
      ? await api.delete<ApiResponse<SubscriptionStatusDto>>(`/channels/${channel.id}/subscribe`)
      : await api.post<ApiResponse<SubscriptionStatusDto>>(`/channels/${channel.id}/subscribe`);
    setSubStatus(res.data.data);
  };

  if (error) return <p style={{ color: '#f87171' }}>{error}</p>;
  if (!channel) return <p>Loading channel...</p>;

  return (
    <div>
      <div style={{ background: '#1a1a1a', padding: 20, borderRadius: 10, marginBottom: 24, display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
        <div>
          <h2 style={{ margin: 0 }}>{channel.name}</h2>
          <div style={{ color: '#aaa', fontSize: 14, marginTop: 4 }}>
            @{channel.handle} • {subStatus.subscriberCount} subscribers
          </div>
          {channel.description && <p style={{ color: '#ccc', marginTop: 8, marginBottom: 0 }}>{channel.description}</p>}
        </div>
        {isLoggedIn && (
          <button
            onClick={handleToggleSubscribe}
            style={{
              padding: '8px 18px',
              borderRadius: 20,
              border: 'none',
              cursor: 'pointer',
              fontWeight: 600,
              background: subStatus.subscribed ? '#333' : '#ef4444',
              color: '#fff',
            }}
          >
            {subStatus.subscribed ? 'Subscribed' : 'Subscribe'}
          </button>
        )}
      </div>

      <h3 style={{ marginBottom: 14 }}>Videos</h3>
      {videos.length === 0 ? (
        <p style={{ color: '#aaa' }}>No published videos on this channel yet.</p>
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
