FROM python:3.12-alpine

RUN apk add --no-cache ffmpeg bash

WORKDIR /app
RUN pip install --no-cache-dir boto3 kafka-python-ng

COPY scripts/transcode.sh /app/scripts/transcode.sh
COPY src/worker.py /app/src/worker.py
RUN chmod +x /app/scripts/transcode.sh

RUN adduser -D -H worker && mkdir -p /tmp/work && chown -R worker:worker /tmp/work
USER worker

ENTRYPOINT ["python3", "/app/src/worker.py"]
