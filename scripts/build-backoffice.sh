#!/usr/bin/env bash
set -eox pipefail

(cd backoffice && \
  flutter build web \
    --dart-define=API_BASE_URL='https://example.com' \
    --dart-define=USE_FAKE_AUTH='false' \
    --dart-define=AUTH0_DOMAIN='your-tenant.auth0.com' \
    --dart-define=AUTH0_CLIENT_ID='your-auth0-client-id' \
    --dart-define=AUTH0_REDIRECT_URL='https://example.com/backoffice/' \
    --base-href='/backoffice/' \
    --release \
)

docker build -f ./docker/backoffice.dockerfile \
  -t backoffice:latest \
  --build-context nginx-context=./docker/nginx \
  ./backoffice/build/web
