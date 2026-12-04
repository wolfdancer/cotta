# Review profile

<!--
Copy this file to `.claude/review-profile.md` in your repo and fill in the sections that apply. Every section is optional. A section left empty (only comments) or removed falls back to its default. The skills ignore HTML comments, so the guidance below never becomes an instruction. Write each section as plain instructions; the skills pass them on or follow them as written.
-->

## Review

<!--
Instructions for the Codex reviewer, sent with every Codex review `review-with-codex` starts. Default: only the generic instructions plus `AGENTS.md`, which Codex reads on its own. So keep this to what `AGENTS.md` doesn't already say, such as:
- What the project is and how its code is laid out, when that isn't obvious from the tree.
- Which specs or docs govern which code. For example: "files under `src/app/importers/<name>/` are specified by `openspec/specs/<name>*/spec.md`, with `_` in the dir name written as `-` in the spec name."
- The module boundaries to split a large review along, when the directory tree doesn't show them.
- Docs to read for domain context.
- What counts as BLOCKING here, beyond bugs and spec violations.
-->

## Validate

<!--
The commands `review-loop` runs before every commit; all must pass. Default: the test command `CLAUDE.md` or `AGENTS.md` names, else the obvious one for the stack. For example:
- `uv run pytest`
- `uv run ruff check` on the changed Python files, when there are any
-->

Run on Java 8. The Gradle 4.6 wrapper does not run on newer Java, and `core` still uses `sun.misc.Cleaner`:

- `JAVA_HOME=$(/usr/libexec/java_home -v 1.8) ./gradlew --no-daemon :cotta:test :cotta-asserts:test :cotta-testbase:test`

The `cotta-ftp` tests are left out: they fail on master too, because their test FTP server on port 8021 closes the connection during setup. Run them when a change touches `ftp/`, and expect those failures until that is fixed.

## Sensitive data

<!--
What `review-loop`'s pre-push scan looks for beyond secrets (API keys, tokens, private keys, passwords, connection strings, `.env` contents), which it always checks. Default: any data policy in `AGENTS.md` or `CLAUDE.md`. Say:
- What real data looks like in this repo, and where it comes from (data folders, exports, private documents).
- What isn't a hit: public identifiers, names already used in committed fixtures.
- The placeholders to swap a hit for, in the style of the repo's fixtures (`Jane Example`, suffix `1234`, amount `1,234.56`).
- Any file types to treat like binaries: stop and ask before committing them.
-->
