# CLI presentation and item names

The CLI queries the published scanner JSON; it never executes the Ruby scanner.

## Item names

`ItemNamesRepository` exposes only item ID → display name. Its PBS adapter reads
`Name` from `PBS/items.txt` sections and ignores unrelated properties. There is
no current evidence for a general PBS repository, additional item fields, or
other PBS files. Adapt the boundary when an actual consumer needs them.

The file is read-only, UTF-8 (optional BOM). Duplicate item IDs, duplicate or
empty names and malformed sections are rejected, not silently overwritten.
Names are read afresh per invocation, not stored in the scanner JSON or cached
across executions. Missing names and unavailable/invalid name sources will
fall back to item IDs with separate presentation warnings, without changing
scanner status, usability, diagnostics or exit codes.

## Architecture

Application reports own query semantics. Adapters read files. Command-specific
text renderers compose reusable block functions; the text writer owns wrapping.
Renderers never read PBS or infer business availability from stage requirements.
