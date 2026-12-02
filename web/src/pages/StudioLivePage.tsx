import { FormEvent, useState } from 'react';
import { api, ApiResponse } from '../api/client';

export function StudioLivePage() {
  const [channelId, setChannelId] = useState('');
  const [title, setTitle] = useState('');
  const [result, setResult] = useState<{ ingestEndpoint: string; streamKey: string } | null>(null);

  const handleCreate = async (e: FormEvent) => {
    e.preventDefault();
    const res = await api.post<ApiResponse<{ session: { ingestEndpoint: string }; streamKey: string }>>('/live/sessions', {
      channelId,
      title,
    });
    setResult({
      ingestEndpoint: res.data.data.session.ingestEndpoint,
      streamKey: res.data.data.streamKey,
    });
  };

  return (
    <div style={{ maxWidth: 520, margin: '0 auto' }}>
      <h2>Studio Live Setup</h2>
      <form onSubmit={handleCreate} style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
        <input
          placeholder="Channel ID (UUID)"
          value={channelId}
          onChange={(e) => setChannelId(e.target.value)}
          required
          style={{ padding: 10, background: '#1a1a1a', color: '#fff', border: '1px solid #333', borderRadius: 6 }}
        />
        <input
          placeholder="Stream Title"
          value={title}
          onChange={(e) => setTitle(e.target.value)}
          required
          style={{ padding: 10, background: '#1a1a1a', color: '#fff', border: '1px solid #333', borderRadius: 6 }}
        />
        <button type="submit" style={{ padding: '10px 16px', background: '#ef4444', color: '#fff', border: 'none', borderRadius: 6 }}>
          Create Live Session
        </button>
      </form>
      {result && (
        <div style={{ marginTop: 16, padding: 12, background: '#1a1a1a', borderRadius: 8, fontSize: 13 }}>
          <div><strong>RTMP URL:</strong> {result.ingestEndpoint}</div>
          <div style={{ marginTop: 6 }}><strong>Stream Key (shown once):</strong> <code>{result.streamKey}</code></div>
        </div>
      )}
    </div>
  );
}
