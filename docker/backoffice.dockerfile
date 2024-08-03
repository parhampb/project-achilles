FROM nginx:1.27-alpine

COPY --from=nginx-context backoffice.conf /etc/nginx/conf.d/default.conf

COPY . /var/www/kortexium/build/web


