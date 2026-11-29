#!/usr/bin/env sh
set -eu

mc alias set lwflowminio "${S3_ENDPOINT:-http://minio:9000}" "${S3_ACCESS_KEY:-lwflowminio}" "${S3_SECRET_KEY:-change_me_minio_secret}"
mc mb -p "lwflowminio/${S3_BUCKET:-lwflow-artifacts}" || true
mc anonymous set none "lwflowminio/${S3_BUCKET:-lwflow-artifacts}"
echo "Bucket ${S3_BUCKET:-lwflow-artifacts} initialized with private policy."
