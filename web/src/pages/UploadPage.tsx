import { FormEvent, useState } from 'react';
import axios from 'axios';
import { useNavigate } from 'react-router-dom';
import { api, ApiResponse } from '../api/client';

export function UploadPage() {
  const navigate = useNavigate();
  const [channelId, setChannelId] = useState('');
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [file, setFile] = useState<File | null>(null);
  const [progress, setProgress] = useState(0);
  const [statusMsg, setStatusMsg] = useState('');

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!file || !channelId || !title) return;

    try {
      setStatusMsg('Initiating upload...');
      const initRes = await api.post<ApiResponse<{ videoId: string; uploadUrl: string }>>('/videos/uploads/initiate', {
        channelId,
        title,
        description,
        filename: file.name,
        contentType: file.type || 'video/mp4',
      });

      const { videoId, uploadUrl } = initRes.data.data;
      setStatusMsg('Uploading binary to storage...');
      await axios.put(uploadUrl, file, {
        headers: { 'Content-Type': file.type || 'video/mp4' },
        onUploadProgress: (evt) => {
          if (evt.total) setProgress(Math.round((evt.loaded * 100) / evt.total));
        },
      });

      setStatusMsg('Finalizing and queueing transcode...');
      await api.post(`/videos/${videoId}/uploads/complete`);
      navigate(`/watch/${videoId}`);
    } catch {
      setStatusMsg('Upload failed. Ensure you are logged in and own the channel.');
    }
  };

  return (
    <form onSubmit={handleSubmit} style={{ maxWidth: 520, margin: '0 auto', display: 'flex', flexDirection: 'column', gap: 12 }}>
      <h2>Upload Video</h2>
      <input
        placeholder="Channel ID (UUID)"
        value={channelId}
        onChange={(e) => setChannelId(e.target.value)}
        required
        style={{ padding: 10, background: '#1a1a1a', color: '#fff', border: '1px solid #333', borderRadius: 6 }}
      />
      <input
        placeholder="Video Title"
        value={title}
        onChange={(e) => setTitle(e.target.value)}
        required
        style={{ padding: 10, background: '#1a1a1a', color: '#fff', border: '1px solid #333', borderRadius: 6 }}
      />
      <textarea
        placeholder="Description"
        value={description}
        onChange={(e) => setDescription(e.target.value)}
        rows={3}
        style={{ padding: 10, background: '#1a1a1a', color: '#fff', border: '1px solid #333', borderRadius: 6 }}
      />
      <input type="file" accept="video/*" onChange={(e) => setFile(e.target.files?.[0] ?? null)} required />
      {progress > 0 && <div>Progress: {progress}%</div>}
      {statusMsg && <div style={{ color: '#93c5fd' }}>{statusMsg}</div>}
      <button type="submit" style={{ padding: '10px 16px', background: '#ef4444', color: '#fff', border: 'none', borderRadius: 6, cursor: 'pointer' }}>
        Upload
      </button>
    </form>
  );
}
