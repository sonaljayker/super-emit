#!/usr/bin/env bash
set -euo pipefail

INPUT_FILE="$1"
OUTPUT_DIR="$2"

mkdir -p "$OUTPUT_DIR"

# Probe video duration and whether audio stream exists
DURATION=$(ffprobe -v error -show_entries format=duration -of default=noprint_wrappers=1:nokey=1 "$INPUT_FILE" | awk '{printf "%d", $1}')
HAS_AUDIO=$(ffprobe -v error -select_streams a:0 -show_entries stream=codec_type -of csv=p=0 "$INPUT_FILE" || true)

# Generate poster thumbnail
ffmpeg -y -ss 00:00:01 -i "$INPUT_FILE" -frames:v 1 -q:v 2 "$OUTPUT_DIR/thumb.jpg" || true

# Transcode 720p & 360p adaptive HLS (closed 2s GOP, 4s segments)
if [ -n "$HAS_AUDIO" ]; then
  ffmpeg -y -i "$INPUT_FILE" \
    -filter_complex "[v:0]split=2[v1][v2];[v1]scale=w=1280:h=720:force_original_aspect_ratio=decrease,pad=ceil(iw/2)*2:ceil(ih/2)*2[v1out];[v2]scale=w=640:h=360:force_original_aspect_ratio=decrease,pad=ceil(iw/2)*2:ceil(ih/2)*2[v2out]" \
    -map "[v1out]" -c:v:0 libx264 -preset veryfast -profile:v main -g 60 -keyint_min 60 -sc_threshold 0 -b:v:0 2800k -maxrate:v:0 2996k -bufsize:v:0 4200k \
    -map "[v2out]" -c:v:1 libx264 -preset veryfast -profile:v main -g 60 -keyint_min 60 -sc_threshold 0 -b:v:1 800k -maxrate:v:1 856k -bufsize:v:1 1200k \
    -map a:0 -c:a:0 aac -ac 2 -b:a:0 128k \
    -map a:0 -c:a:1 aac -ac 2 -b:a:1 64k \
    -f hls -var_stream_map "v:0,a:0,name:720p v:1,a:1,name:360p" \
    -hls_time 4 -hls_playlist_type vod \
    -hls_segment_filename "$OUTPUT_DIR/%v/segment_%03d.ts" \
    -master_pl_name "master.m3u8" \
    "$OUTPUT_DIR/%v/index.m3u8"
else
  ffmpeg -y -i "$INPUT_FILE" \
    -filter_complex "[v:0]split=2[v1][v2];[v1]scale=w=1280:h=720:force_original_aspect_ratio=decrease,pad=ceil(iw/2)*2:ceil(ih/2)*2[v1out];[v2]scale=w=640:h=360:force_original_aspect_ratio=decrease,pad=ceil(iw/2)*2:ceil(ih/2)*2[v2out]" \
    -map "[v1out]" -c:v:0 libx264 -preset veryfast -profile:v main -g 60 -keyint_min 60 -sc_threshold 0 -b:v:0 2800k -maxrate:v:0 2996k -bufsize:v:0 4200k \
    -map "[v2out]" -c:v:1 libx264 -preset veryfast -profile:v main -g 60 -keyint_min 60 -sc_threshold 0 -b:v:1 800k -maxrate:v:1 856k -bufsize:v:1 1200k \
    -f hls -var_stream_map "v:0,name:720p v:1,name:360p" \
    -hls_time 4 -hls_playlist_type vod \
    -hls_segment_filename "$OUTPUT_DIR/%v/segment_%03d.ts" \
    -master_pl_name "master.m3u8" \
    "$OUTPUT_DIR/%v/index.m3u8"
fi

echo "DURATION=$DURATION"
