FROM azul/zulu-openjdk-alpine:19.0.1-19.30.11 as packager
ENV JAVA_MINIMAL=/opt/jre
RUN apk add --no-cache binutils # See https://github.com/docker-library/openjdk/issues/351
# Identify required modules using jdeps e.g. `jdeps --list-deps app-0.1.0-local.jar`
RUN $JAVA_HOME/bin/jlink \
    --verbose \
    --add-modules java.base,java.compiler,java.desktop,java.instrument,java.logging,java.management,java.naming,java.security.jgss,java.security.sasl,java.sql,java.xml,jdk.unsupported,jdk.crypto.ec \
    --compress 2 \
    --strip-debug \
    --no-header-files \
    --no-man-pages \
    --output "$JAVA_MINIMAL"

# Combine a minimal base image (Alpine), with minimal JRE and the single jar application
FROM alpine:3.17 as runtime
ENV PATH="$PATH:/opt/jre/bin"

# Add custom user and setup home directory
RUN adduser -s /bin/true -u 1000 -D -h /app app \
  && chown -R "app" "/app" \
  && chmod 700 "/app"
WORKDIR /app

COPY --chown=app:app --from=packager /opt/jre /opt/jre

ADD --chown=app:app ./data-ingest.tar .

CMD ./data-ingest/bin/webapi
