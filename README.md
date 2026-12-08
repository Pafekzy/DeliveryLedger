<img src="assets/logo.svg" alt="DeliveryLedger logo" width="100">

# DeliveryLedger

DeliveryLedger is a Kotlin/JVM command-line tracker for project tasks, owners, deadlines and blockers. It stores records locally and exports a spreadsheet-ready CSV. The same code targets Windows, macOS and Linux. The project is an independent portfolio demonstration inspired by the Kotlin Professional Certificate by JetBrains.

## Run with Docker

```sh
docker build -t deliveryledger .
docker volume create deliveryledger-data
docker run --rm -v deliveryledger-data:/data deliveryledger add "Review scope" --owner Ada --priority high
docker run --rm -v deliveryledger-data:/data deliveryledger list
docker run --rm -v deliveryledger-data:/data deliveryledger summary
```

## Build and verify

With Java 21, Gradle 8.14.3 and Python 3.12 installed:

```sh
gradle --no-daemon installDist
python tests/integration.py
```

Run `build/install/deliveryledger/bin/deliveryledger` on macOS or Linux and `build\install\deliveryledger\bin\deliveryledger.bat` on Windows. Pass `help` to see all commands. The test harness also accepts `java -jar path/to/deliveryledger.jar` as trailing arguments if you compiled a standalone JAR with the Kotlin compiler.

## Example workflow

```text
deliveryledger add "Confirm sprint scope" --owner Ada --due 2027-01-12 --priority high
deliveryledger list --owner Ada --status TODO
deliveryledger list --priority HIGH --due-by 2027-01-12
deliveryledger move <id> IN_PROGRESS
deliveryledger edit <id> --note "Waiting for stakeholder feedback"
deliveryledger list --overdue
deliveryledger move <id> DONE
deliveryledger summary
deliveryledger export > tasks.csv
```

Combine list filters to narrow results. `--due-by` includes tasks due on the specified date and skips tasks without a deadline.

Use the full ID printed by `add` or a unique hexadecimal prefix of eight or more characters. Clear a deadline with `edit <id> --due none`. Deletion requires `remove <id> --confirm`.

The default store is `~/.deliveryledger/tasks.tsv`. Set `DELIVERYLEDGER_FILE` to override the path. Back up the store file to retain the full ledger. Base64 encoding protects record structure and provides no encryption. Choose a local filesystem that supports atomic replacement. The application serializes writers using a companion lock file. Exit codes are 0 for success, 1 for an I/O failure, and 2 for invalid input or unreadable ledger content.

[Acceptance criteria](docs/backlog.md)
