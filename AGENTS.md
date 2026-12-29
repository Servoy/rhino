# Rhino

Rhino is an open source (MPL 2.0) JavaScript engine, implemented in Java 11. Upstream, the build system used is gradle,
via the gradle wrapper (`./gradlew`). There are no external dependencies, except for JUnit for unit tests.

**Servoy fork note:** In this Servoy fork the bundle Servoy ships is built with **Maven (`mvn`, Tycho)** and packaged
as an Eclipse/OSGi bundle (see `META-INF/MANIFEST.MF`); that build runs no tests. The tests run with the upstream
**gradle** build (Java 21, `options.release = 21`): Jenkins runs the Servoy tests with
`./gradlew :rhino:test :tests:test -PservoyTests` (see "Tests" below).

> **Eclipse MCP tools run only through Code Mode.** Call them from inside the `execute` tool using
> bracket notation (e.g. `await tools["eclipse-ide"].runJUnitTests({ ... })`), never as a plain
> `eclipse-ide_*` tool, and never fall back to the built-in `edit`/`write` for workspace files —
> use `tools["eclipse-coder"]` for edits.

## Useful commands

1. Build (Servoy): `mvn` (Maven) — this is how Servoy builds the project.
2. Run the Servoy tests: `./gradlew :rhino:test :tests:test -PservoyTests` (one class: add
   `--tests '<fully qualified class>'`).
3. Upstream gradle commands:
   - Run the full upstream suite: `./gradlew :tests:test` (not triaged for the fork: many known failures)
   - Format code: `./gradlew spotlessApply` (on a module: `./gradlew :rhino:spotlessApply`)
   - `./gradlew test` / `build` over all modules also compiles `rhino-kotlin`, which may fail locally
     ("release version 21 not supported"); name the modules instead.

## Rules and code style

- Important: try to follow the existing code style and patterns.
- Be restrained in regard to writing code comments.
- Always add unit tests for any new feature or bug fixes (see "Tests" below).
- New test classes should be written using JUnit 5. Migrating existing (upstream) tests from JUnit 4 to JUnit 5 is
  not a goal though, unless explicitly requested.
- Code style is enforced via spotless. After every change, reformat the code.
- **Bundle versioning:** When making changes, ask the user whether the `Bundle-Version` in `META-INF/MANIFEST.MF` should be incremented. The version bump happens once per Servoy release cycle (e.g., once for 2026.6, once for 2026.9). If no bump has occurred yet on the current branch for the current release and there are code changes, the qualifier should be incremented (e.g., `1.9.1.s1` -> `1.9.1.s2`). **Important:** the version in `pom.xml` must always be kept in sync with `META-INF/MANIFEST.MF` — update both when bumping.

## Tests

- Almost all test classes are the upstream Mozilla suite. They follow Mozilla's conventions and are not triaged for this
  fork: do not change, move or "fix" them.
- A test Servoy adds carries `@Tag("servoy")` on its class, is JUnit 5 (Jupiter), and sits in the module and the package
  of the class it tests (e.g. `rhino/src/test/java/org/mozilla/javascript/NonExportedModuleMethodTest` tests
  `org.mozilla.javascript.MemberBox`). A test that needs the whole engine and the external test scripts goes in `tests`.
- `-PservoyTests` runs only the tests tagged `servoy` (`includeTags 'servoy'` in
  `buildSrc/src/main/groovy/rhino.java-conventions.gradle`): they are selected by that tag, not by package or name.
  Jenkins runs `./gradlew :rhino:test :tests:test -PservoyTests`; a Servoy test without the tag never runs in CI.
- Reflection only as the last resort: test through the public API (example: `NonExportedModuleMethodTest` goes through
  `MemberBox.invoke`, not through the private `searchAccessibleMethod`). If the public API cannot reach the member,
  make it package-private (visibility only) with a short `// Servoy:` comment, and call it from the test in the same
  package. Keep such a change in an upstream file to one line.

## Jira API

For anything Jira — reading, creating, updating, commenting on, linking, searching (JQL),
assigning or transitioning issues — load the **`servoy-jira`** skill (global opencode skill)
and follow its instructions. It holds the connection details (base URL, `ATLASSIAN_AUTH_BASIC`
auth), the per-OS command recipes and the ADF templates. Always load the skill first rather
than hand-rolling the REST calls.

## Code organization

The code base is organized in multiple modules. Most changes will go into the `rhino` or `tests` modules. Refer to
README.md for the full list.

- `rhino`: The primary codebase necessary and sufficient to run JavaScript code
- `rhino-tools`: Contains the shell, debugger, and the "Global" object, which many tests and other Rhino-based tools use
- `tests`: The tests that depend on all of Rhino and also the external tests, including the Mozilla legacy test scripts
  and the test262 tests

## Architecture

Rhino follows a classical architecture:

- [TokenStream](rhino/src/main/java/org/mozilla/javascript/TokenStream.java) is the lexer
- [Parser](rhino/src/main/java/org/mozilla/javascript/Parser.java) is the parser, which produces an AST modeled by the
  subclasses of [AstNode](rhino/src/main/java/org/mozilla/javascript/ast/AstNode.java)
- the [IRFactory](rhino/src/main/java/org/mozilla/javascript/IRFactory.java) will generate a tree IR, modeled
  by [Node](rhino/src/main/java/org/mozilla/javascript/Node.java)
- there are two backends:
    - one which generates java classes, in [Codegen](rhino/src/main/java/org/mozilla/javascript/optimizer/Codegen.java);
    - and one which generates a bytecode for [Interpreter](rhino/src/main/java/org/mozilla/javascript/Interpreter.java),
      in [CodeGenerator](rhino/src/main/java/org/mozilla/javascript/CodeGenerator.java).

[ScriptRuntime](rhino/src/main/java/org/mozilla/javascript/ScriptRuntime.java) is the main class for all runtime
methods, shared between compiled classes and interpreter.

Builtins such as `Object` or `Array` are implemented in
[NativeObject](rhino/src/main/java/org/mozilla/javascript/NativeObject.java),
[NativeArray](rhino/src/main/java/org/mozilla/javascript/NativeArray.java), etc.
