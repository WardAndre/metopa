#!/usr/bin/env bash

set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/.."

readonly TEST_DATABASE="metopa_test"

if [[ "$#" -gt 1 ]]; then
    echo "Usage: $0 [TestClass]" >&2
    exit 1
fi

if [[ "$#" -eq 1 ]]; then
    if [[ ! "$1" =~ ^[a-zA-Z_][a-zA-Z0-9_.]*$ ]]; then
        echo "Invalid test class name." >&2
        exit 1
    fi
fi

echo "Checking PostgreSQL availability..."

docker compose exec -T postgres sh -ec '
    pg_isready -U "$POSTGRES_USER" -d postgres
'

DEVELOPMENT_DATABASE=$(
    docker compose exec -T postgres sh -ec '
        printf "%s" "$POSTGRES_DB"
    '
)

if [[ "$DEVELOPMENT_DATABASE" != "metopa" ]]; then
    echo "Unexpected development database." >&2
    exit 1
fi

if [[ "$TEST_DATABASE" == "$DEVELOPMENT_DATABASE" ]]; then
    echo "Test database must differ from development database." >&2
    exit 1
fi

DB_USER=$(
    docker compose exec -T postgres sh -ec '
        printf "%s" "$POSTGRES_USER"
    '
)

DB_PASSWORD=$(
    docker compose exec -T postgres sh -ec '
        printf "%s" "$POSTGRES_PASSWORD"
    '
)

if [[ -z "$DB_USER" || -z "$DB_PASSWORD" ]]; then
    echo "PostgreSQL credentials are unavailable." >&2
    exit 1
fi

echo "Recreating dedicated test database: $TEST_DATABASE"

docker compose exec -T postgres sh -ec '
    if [ "$POSTGRES_DB" != "metopa" ]; then
        echo "Unexpected development database." >&2
        exit 1
    fi

    dropdb \
        --if-exists \
        --maintenance-db=postgres \
        -U "$POSTGRES_USER" \
        metopa_test

    createdb \
        --maintenance-db=postgres \
        -U "$POSTGRES_USER" \
        metopa_test
'

export SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5432/$TEST_DATABASE"
export SPRING_DATASOURCE_USERNAME="$DB_USER"
export SPRING_DATASOURCE_PASSWORD="$DB_PASSWORD"

export SPRING_DOCKER_COMPOSE_ENABLED=false

echo "Test database ready: $TEST_DATABASE"

if [[ "$#" -eq 1 ]]; then
    echo "Running test class: $1"

    exec ./mvnw clean test "-Dtest=$1"
fi

echo "Running complete backend verification..."

exec ./mvnw clean verify
