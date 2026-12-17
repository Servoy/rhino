# Project Context — Servoy Rhino / DLTK JavaScript engine

This repo is **`org.eclipse.dltk.javascript.rhino`** — Servoy's fork of the Mozilla Rhino
JavaScript engine (MPL 2.0), built as a single Eclipse/OSGi bundle and used as the scripting
engine by the Servoy client and developer. It is NOT the Servoy Developer IDE.

## SDD variant

This repo uses the **sdd-java-plain-next** shared skill (plain Java pipeline, current Java test rules). The
bundle is packaged by Maven + Tycho as an `eclipse-plugin` (exports via `META-INF/MANIFEST.MF`), but the code is
developed and tested as plain Java with the upstream Gradle build: no test fragments, no PDE test runner.

## Stack (facts an SDD run needs)

| Aspect | Value |
|--------|-------|
| Java version | 21 (Servoy fork uses Java 16+ features; the gradle build compiles with `release = 21`) |
| Build (bundle) | Maven (`mvn`, Tycho) — the bundle Servoy ships; it runs no tests |
| Packaging | `eclipse-plugin` (single OSGi bundle `org.eclipse.dltk.javascript.rhino`) |
| Tests | JUnit 5 (Jupiter), run with the upstream Gradle build: `./gradlew :rhino:test :tests:test -PservoyTests` (see Testing) |

## Read AGENTS.md first

The repo-root `AGENTS.md` is authoritative and detailed — read it before working. It covers:
the Maven build of the bundle and the gradle test run, module layout (`rhino`, `rhino-tools`,
`tests`), spotless formatting after every change, JUnit-5-for-new-tests, the Rhino architecture
(TokenStream → Parser → IRFactory → Codegen/Interpreter), and the **Bundle-Version bump rule**
(qualifier bump once per Servoy release; keep `pom.xml` and `META-INF/MANIFEST.MF` in sync).

## SDD-relevant notes

- Public API = the bundle's `Export-Package`; changing it affects `servoy_shared` and the client.
- Mostly upstream Rhino code — keep Servoy patches surgical; a huge diff on an upstream file
  usually means unintended reformatting. Let spotless handle formatting.
- New tests: see Testing below.

## Testing

- **Two kinds of tests.** Almost all test classes are the upstream Mozilla suite (`rhino`, `tests`, `rhino-*`
  modules). They follow Mozilla's conventions and are not triaged for this fork: do not change, move or
  "fix" them. The current Java test rules apply to the tests Servoy adds.
- **A Servoy test** carries `@Tag("servoy")` on its class, is JUnit 5 (Jupiter), and sits in the module and
  the package of the class it tests (e.g. `rhino/src/test/java/org/mozilla/javascript/NonExportedModuleMethodTest`
  tests `org.mozilla.javascript.MemberBox`). A test that needs the whole engine and the external test
  scripts goes in `tests`, as upstream does.
- **How the build finds them:** `-PservoyTests` makes Gradle run only the tests tagged `servoy`
  (`includeTags 'servoy'` in `buildSrc/src/main/groovy/rhino.java-conventions.gradle`). They are selected by
  that tag, not by package or name. Jenkins runs `./gradlew :rhino:test :tests:test -PservoyTests`; a
  Servoy test without the tag never runs in CI.
- **Run locally:** `./gradlew :rhino:test :tests:test -PservoyTests` (one class: add
  `--tests '<fully qualified class>'`). The full upstream suite: `./gradlew :tests:test` (many failures
  that are known divergences of the fork).
- **Reflection only as the last resort** (the SDD skill has the full rules): test through the public API,
  or make the member package-private (visibility only) with a short `// Servoy:` comment saying why, and
  call it from the test in the same package. A one-line change in an upstream file is acceptable; keep it
  that small (example: `MemberBox.searchAccessibleMethod`).
- **Formatting:** Servoy test files and Servoy changes are formatted by spotless (`./gradlew spotlessApply`
  on the module), like the upstream code.
