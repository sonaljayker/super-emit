#!/bin/sh
set -e

mc alias set local http://minio:9000 "${MINIO_ROOT_USER:-minioadmin}" "${MINIO_ROOT_PASSWORD:-minioadmin}"
mc mb -p local/super-emit-raw || true
mc mb -p local/super-emit-public || true
mc anonymous set download local/super-emit-public || true
echo "MinIO buckets initialized."
