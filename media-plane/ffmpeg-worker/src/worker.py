import json
import os
import shutil
import subprocess
from pathlib import Path

import boto3
from kafka import KafkaConsumer, KafkaProducer

KAFKA_BOOTSTRAP = os.getenv("KAFKA_BOOTSTRAP_SERVERS", "localhost:9092")
S3_ENDPOINT = os.getenv("S3_ENDPOINT", "http://localhost:9000")
S3_PUBLIC_BASE = os.getenv("S3_PUBLIC_BASE_URL", S3_ENDPOINT)
S3_ACCESS_KEY = os.getenv("S3_ACCESS_KEY", "minioadmin")
S3_SECRET_KEY = os.getenv("S3_SECRET_KEY", "minioadmin")
RAW_BUCKET = os.getenv("RAW_BUCKET", "super-emit-raw")
PUBLIC_BUCKET = os.getenv("PUBLIC_BUCKET", "super-emit-public")


def main() -> None:
    s3 = boto3.client(
        "s3",
        endpoint_url=S3_ENDPOINT,
        aws_access_key_id=S3_ACCESS_KEY,
        aws_secret_access_key=S3_SECRET_KEY,
    )
    consumer = KafkaConsumer(
        "media.vod.jobs",
        bootstrap_servers=KAFKA_BOOTSTRAP,
        group_id="super-emit-ffmpeg-worker",
        value_deserializer=lambda m: json.loads(m.decode("utf-8")),
        auto_offset_reset="earliest",
    )
    producer = KafkaProducer(
        bootstrap_servers=KAFKA_BOOTSTRAP,
        value_serializer=lambda v: json.dumps(v).encode("utf-8"),
    )

    for msg in consumer:
        payload = msg.value
        video_id = payload["videoId"]
        raw_key = payload["rawStorageKey"]
        work_dir = Path(f"/tmp/work/{video_id}")
        work_dir.mkdir(parents=True, exist_ok=True)
        input_path = work_dir / "input.mp4"
        out_dir = work_dir / "out"

        try:
            s3.download_file(RAW_BUCKET, raw_key, str(input_path))
            proc = subprocess.run(
                ["/app/scripts/transcode.sh", str(input_path), str(out_dir)],
                check=True,
                capture_output=True,
                text=True,
            )
            duration = 0
            for line in proc.stdout.splitlines():
                if line.startswith("DURATION="):
                    duration = int(line.split("=", 1)[1] or "0")

            prefix = f"processed/{video_id}"
            for file_path in out_dir.rglob("*"):
                if file_path.is_file():
                    rel = file_path.relative_to(out_dir).as_posix()
                    content_type = (
                        "application/vnd.apple.mpegurl" if rel.endswith(".m3u8")
                        else "video/mp2t" if rel.endswith(".ts")
                        else "image/jpeg" if rel.endswith(".jpg")
                        else "application/octet-stream"
                    )
                    s3.upload_file(
                        str(file_path),
                        PUBLIC_BUCKET,
                        f"{prefix}/{rel}",
                        ExtraArgs={"ContentType": content_type},
                    )

            base_url = f"{S3_PUBLIC_BASE}/{PUBLIC_BUCKET}/{prefix}"
            event = {
                "videoId": video_id,
                "success": True,
                "hlsMasterUrl": f"{base_url}/master.m3u8",
                "thumbnailUrl": f"{base_url}/thumb.jpg",
                "durationSeconds": duration,
                "renditions": [
                    {"resolution": "720p", "width": 1280, "height": 720, "bitrateBps": 2800000, "playlistUrl": f"{base_url}/720p/index.m3u8"},
                    {"resolution": "360p", "width": 640, "height": 360, "bitrateBps": 800000, "playlistUrl": f"{base_url}/360p/index.m3u8"},
                ],
                "errorMessage": None,
            }
            producer.send("media.vod.events", value=event)
            producer.flush()
        except Exception as exc:
            producer.send("media.vod.events", value={
                "videoId": video_id,
                "success": False,
                "errorMessage": str(exc),
            })
            producer.flush()
        finally:
            shutil.rmtree(work_dir, ignore_errors=True)


if __name__ == "__main__":
    main()
