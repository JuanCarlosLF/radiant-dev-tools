# CLI presentation and item names

The CLI queries the published scanner JSON; it never executes the Ruby scanner.

## Quick start

Run from the `radiant-devtools` workspace, not from the installation directory:

```text
radiant --help
radiant scan
radiant scan --map 999
radiant scan --details
radiant scan --map 999 --details
```

The two optional flags may be combined in either order, once each. `--map`
requires a positive integer. Extra positional arguments, missing/invalid values
and repeated options are usage errors (exit 2). `scan --help` is not supported;
use the global `--help`. Help syntax and parsing consume the same `CommandSpec`.

The normal report prioritizes finding names, quantities, requirement names and
notes, with secondary event and stage labels. Findings remain independent even
when item IDs, quantities or events match. `--details` adds coordinates, page and
command indexes and available raw metadata **inside every applicable finding and
diagnostic block**, including every related location of duplicate-soul warnings.
It is not a separate appendix or a second query.

Global output preserves the informational unique soul-event count `x/108`.
Filtered output shows only the selected map's soul summary, including the
existing no-name/no-souls fallback. No page is chosen as representative.

Text is Spanish except for preserved source notes/messages and content headings.
No colors or terminal control sequences are needed. Default width is 76; a valid
`COLUMNS` environment value selects a width clamped to 24–120 columns. Text wraps
without truncation. Internal `TextStyle` is also injectable for layout tests;
there is no new width flag or output format.

## Workspace paths

Composition injects paths from caller CWD, following the existing launcher
convention:

| Data | Path relative to the workspace |
|---|---|
| Published scan | `artifacts/scan-results.json` |
| Stage/capability labels | `catalogs/progression.json` |
| Item names in the parent game repository | `../PBS/items.txt` |

The parent PBS is read-only. No root auto-discovery, global configuration changes
or install-directory assumptions are introduced. File readers accept explicit
paths, so tests and a future explicit configuration need not depend on CWD.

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

PBS is not loaded when the queried report has no item findings. The progression
adapter reads names only from the existing catalog; it does not interpret
unlocks or calculate availability. Missing/invalid catalog labels likewise fall
back to IDs with a presentation warning. Scanner diagnostic messages are not
rewritten or translated.

## Architecture

Application reports own query semantics. Adapters read files. Command-specific
text renderers compose reusable block functions; the text writer owns wrapping.
Renderers never read PBS or infer business availability from stage requirements.

Adapter packages follow functionality (`items`, `progression`, `scan`); class
names identify the source technology (`PbsItemNamesRepository`,
`JsonProgressionNamesReader`). Workspace paths are composition configuration in
`cli/configuration`, not an adapter or a generic file subsystem.

```text
application/items/ItemNamesRepository
                    ↑ implemented by
adapter/items/PbsItemNamesRepository

adapter/progression/JsonProgressionNamesReader
adapter/scan/JsonScanResultsRepository + ScanResultReader
                    ↓
cli/presentation/PrepareScanPresentation
                    ↓
cli/scan/presentation/ScanReportTextRenderer
                    ↓ reusable functions
cli/presentation/components + text/TextWriter
```

`PrepareScanPresentation` combines the unchanged report and lookup labels in
memory. `GetScanReport` retains all item fields required for display and remains
the owner of filtering, soul counts and duplicate warnings. The renderer only
partitions those occurrences visually by map and content.

## Failure behavior

- Published scanner `failed`: show available findings, mark unusable, exit 1.
- Invalid scanner JSON/schema: data error on stderr, exit 1.
- Invalid command usage: stderr, exit 2.
- Missing/unreadable scanner artifact: existing actionable stderr guidance or
  I/O error, exit 3.
- Name-enrichment failures: visible presentation warnings in the report, ID
  fallback, no additional scanner warning/error counts or exit-code changes.

No command in this feature modifies scanner JSON, PBS or the progression
catalog. Item-name enrichment reflects the current PBS, which may have changed
since the scanner artifact was generated; this is not a frozen catalog snapshot.
