package com.ethica.marketplace;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// There were ZERO tests anywhere in this project before this file — worth
// being upfront about that rather than letting a CI pipeline's green
// checkmark imply more confidence than it should. This is a deliberately
// minimal smoke test, not comprehensive coverage.
//
// What it actually verifies: every bean wires up, every repository binds to
// a real schema, and all 7 Flyway migrations apply cleanly — against a REAL
// MySQL instance (see .github/workflows/ci.yml's service container), not an
// in-memory stand-in. That matters here specifically because this schema
// uses MySQL-specific types (ENUM columns) that an H2-as-MySQL-substitute
// would paper over or fail to replicate faithfully, giving a false sense of
// safety. Runs with the "dev" profile (the default — see application.yml),
// which is also why AdminBootstrapRunner creates a throwaway admin account
// during this test run; harmless, just a side effect of reusing dev config
// rather than inventing a fourth profile just for CI.
//
// What this does NOT verify: business logic, authorization rules, edge
// cases, or any specific endpoint's behavior — see the README's "Testing"
// note for what's still missing and worth adding (service-layer unit tests
// with mocked repositories, and MockMvc-based controller tests would be the
// next two layers to build out, in that order of priority).
@SpringBootTest
class MarketplaceApplicationTests {

    @Test
    void contextLoads() {
        // Intentionally empty — @SpringBootTest + @Test is the whole test.
        // If the context fails to start (bad wiring, a missing bean, a
        // migration that doesn't apply, a misconfigured property), this
        // fails with a clear stack trace pointing at the actual cause,
        // which is exactly what a smoke test is for.
    }
}
