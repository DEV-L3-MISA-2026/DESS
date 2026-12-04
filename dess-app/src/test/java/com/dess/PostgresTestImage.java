package com.dess;

/**
 * Fixed PostgreSQL image used by every Testcontainers test.
 *
 * <p>The image is pinned to one major version so a local run and CI use the
 * same database. Change it here only; the tests must not each choose their
 * own tag.</p>
 */
public final class PostgresTestImage
{
    /** PostgreSQL image for the container tests. */
    public static final String NAME = "postgres:17-alpine";

    private PostgresTestImage()
    {
    }
}
