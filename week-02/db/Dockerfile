FROM postgres:16

# Package the init script so PostgreSQL does not execute it across a macOS bind mount.
COPY --chmod=0644 init/10-roles-and-schemas.sh /docker-entrypoint-initdb.d/
