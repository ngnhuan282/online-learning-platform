#!/bin/bash
# Normal Compose startup keeps the demo install. The migration runner lets Flyway go first.
if [ "${MYSQL_SEED_ON_INIT:-true}" = "true" ]; then
  MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql --protocol=socket --default-character-set=utf8mb4 -uroot < /seed/seed-data.sql
fi
