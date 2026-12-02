import { useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import { api, ApiResponse } from '../api/client';
import { HlsPlayer } from '../player/HlsPlayer';

interface LiveStreamDto {
  id: string;
  title: string;
  status: string;
  playbackUrl?: string;
  concurrentViewers: number;
}

export function LiveStreamPage() {
  const { channelHandle } = useParams();
  const [stream, setStream] = useState<LiveStreamDto | null>(null);
  const [messages, setMessages] = useState<string[]>([]);
  const [draft, setDraft] = useState('');

  useEffect(() => {
    if (!channelHandle) return;
    api
      .get<ApiResponse<LiveStreamDto>>(`/live/${channelHandle}`)
      .then((res) => setStream(res.data.data))
      .catch(() => setStream(null));
  }, [channelHandle]);

  const handleSend = () => {
    if (!draft.trim()) return;
    setMessages((prev) => [...prev, `You: ${draft.trim()}`]);
    setDraft('');
  };

  if (!stream) return <p style={{ color: '#aaa' }}>No live stream found for @{channelHandle}.</p>;

  return (
    <div style={{ display: 'grid', gridTemplateColumns: '1fr 320px', gap: 16 }}>
      <div>
        {stream.status === 'LIVE' && stream.playbackUrl ? (
          <HlsPlayer src={stream.playbackUrl} />
        ) : (
          <div style={{ padding: 48, background: '#1a1a1a', borderRadius: 8, textAlign: 'center' }}>
            Stream status: <strong>{stream.status}</strong>
          </div>
        )}
        <h2 style={{ marginTop: 12 }}>{stream.title}</h2>
      </div>
      <aside style={{ background: '#181818', borderRadius: 8, padding: 12, display: 'flex', flexDirection: 'column', height: 480 }}>
        <h3 style={{ margin: '0 0 8px' }}>Live Chat</h3>
        <div style={{ flex: 1, overflowY: 'auto', display: 'flex', flexDirection: 'column', gap: 6, fontSize: 13 }}>
          {messages.map((m, idx) => (
            <div key={idx}>{m}</div>
          ))}
        </div>
        <div style={{ display: 'flex', gap: 6, marginTop: 8 }}>
          <input
            value={draft}
            onChange={(e) => setDraft(e.target.value)}
            placeholder="Say something..."
            style={{ flex: 1, padding: 8, background: '#111', color: '#fff', border: '1px solid #333', borderRadius: 4 }}
          />
          <button onClick={handleSend} style={{ padding: '8px 12px', background: '#ef4444', color: '#fff', border: 'none', borderRadius: 4 }}>
            Send
          </button>
        </div>
      </aside>
    </div>
  );
}
