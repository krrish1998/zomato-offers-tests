#!/usr/bin/env bash
set -euo pipefail
docker rm -f mockserver >/dev/null 2>&1 || true
docker run -d --name mockserver -p 1080:1080 mockserver/mockserver:latest
echo "MockServer running at http://localhost:1080"
