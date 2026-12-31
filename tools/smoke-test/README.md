# Disposable Paper smoke test

Run this only on a disposable server. The test temporarily rewrites EzGenerators configuration, creates test player records and performs economy transactions.

Build with Java 25 and Maven using

    bash tools/smoke-test/build.sh

Install the generated EzGenerators JAR and target/EzGeneratorsSmokeTest.jar on Paper with Vault, EzEconomy and PlaceholderAPI. Start the server and look for `SMOKE TEST PASSED` in the console. A failure is logged with its stack trace.

Repeat with `storage.type` set to `file`, `sqlite` and `mysql` in plugins/EzGenerators/config.yml. Configure mysql.yml for a disposable database before testing MySQL. Restart between storage modes.

For the optional WorldGuard check, install WorldEdit and WorldGuard and create a region named `test` covering the world spawn plus 100 blocks vertically. The test also checks a position at x=20000, z=20000 outside that region.

The test covers service registration, menu rendering, permission and XP checks, placeholder expansion, ownership, scope restrictions, mine profiles, storage round trips and Vault transactions.