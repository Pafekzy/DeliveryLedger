import csv
from concurrent.futures import ThreadPoolExecutor
import io
import os
from pathlib import Path
import re
import shlex
import subprocess
import sys
import tempfile

ROOT = Path(__file__).resolve().parent.parent
COMMAND = sys.argv[1:] or [
    "java", "-cp", str(ROOT / "build/install/deliveryledger/lib/*"), "ledger.MainKt"
]

with tempfile.TemporaryDirectory(prefix="deliveryledger-test-") as directory:
    path = Path(directory) / "nested" / "test.tsv"
    env = dict(os.environ, DELIVERYLEDGER_FILE=str(path), JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8")

    def invoke(*args, code=0):
        result = subprocess.run(
            [*COMMAND, *args], env=env, capture_output=True, encoding="utf-8", timeout=30
        )
        assert result.returncode == code, (args, result.returncode, result.stdout, result.stderr)
        return (result.stdout if code == 0 else result.stderr).strip()

    # Default help
    assert "DeliveryLedger" in invoke(*shlex.split(""), code=0)
    # Help flag
    assert "add TITLE" in invoke(*shlex.split("--help"), code=0)
    # Version flag
    assert "1.0.0" in invoke(*shlex.split("--version"), code=0)
    # Unknown command
    assert "Unknown command" in invoke(*shlex.split("bogus"), code=2)
    # Extra arguments
    assert "Wrong number" in invoke(*shlex.split("summary extra"), code=2)
    # Missing title
    assert "Missing required" in invoke(*shlex.split("add"), code=2)
    # Unknown option
    assert "Unknown option" in invoke(*shlex.split("list --foo"), code=2)
    # Duplicate options
    assert "Duplicate option" in invoke(*shlex.split("list --owner Ada --owner Ben"), code=2)
    # Missing option values
    assert "Missing value" in invoke(*shlex.split("add Task --owner --note"), code=2)
    # Invalid dates
    assert "valid ISO date" in invoke(*shlex.split("add Task --due 2025-02-29"), code=2)
    # Invalid priorities
    assert "Choose one" in invoke(*shlex.split("add Task --priority urgent"), code=2)
    # Invalid status filter
    assert "Choose one" in invoke(*shlex.split("list --status late"), code=2)
    # Blank titles
    assert "Title must" in invoke(*shlex.split("add '   '"), code=2)
    # Title length limit
    assert "Title must" in invoke(*shlex.split("add xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx"), code=2)
    # Owner length limit
    assert "Owner must" in invoke(*shlex.split("add Task --owner xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx"), code=2)
    # Control character validation
    assert "control characters" in invoke(*shlex.split("add 'line\nbreak'"), code=2)
    # Empty ledger summary
    assert "Total: 0" in invoke(*shlex.split("summary"), code=0)
    # Empty CSV header
    assert "id,title,owner,due,priority,status,note" in invoke(*shlex.split("export"), code=0)
    # Short ID validation
    assert "at least 8" in invoke(*shlex.split("show 123"), code=2)
    # Unknown ID lookup
    assert "Task not found" in invoke(*shlex.split("show 00000000"), code=2)
    # Deletion confirmation
    assert "Pass --confirm" in invoke(*shlex.split("remove 00000000 nope"), code=2)

    # Task creation returns a UUID
    task = invoke("add", "Café planning", "--owner", "Ada", "--due", "2000-01-01", "--note", 'Waiting for "review"')
    assert re.fullmatch(r'[0-9a-f-]{36}', task)

    # Default status and priority
    assert 'TODO | NORMAL' in invoke('show', task)

    # Unicode task fields round-trip
    assert 'Café planning' in invoke('show', task)

    # Unique ID prefix lookup
    assert task in invoke('show', task[:8].upper())

    # Owner filter ignores case
    assert task in invoke('list', '--owner', 'ADA')

    # Owner filter excludes nonmatches
    assert task not in invoke('list', '--owner', 'Ben')

    # Search includes task notes
    assert task in invoke('list', '--search', 'waiting')

    # Past deadlines are overdue
    assert '[OVERDUE]' in invoke('list', '--overdue')

    # Priority sorting
    high = invoke("add", "=check", "--priority", "high")
    assert invoke('list').splitlines()[0].startswith(high)

    # Priority filters are case-insensitive and exclude other priorities.
    assert invoke("list", "--priority", "hIgH").splitlines()[0].startswith(high)
    assert task not in invoke("list", "--priority", "high")
    assert "Choose one" in invoke("list", "--priority", "urgent", code=2)

    # Deadline filters include the cutoff and exclude undated tasks.
    deadline_rows = invoke("list", "--due-by", "2000-01-01")
    assert task in deadline_rows and high not in deadline_rows
    assert task not in invoke("list", "--due-by", "1999-12-31")
    assert task in invoke("list", "--due-by", "2000-01-01", "--priority", "normal", "--owner", "Ada")
    assert not invoke("list", "--due-by", "2000-01-01", "--priority", "high")
    assert "valid ISO date" in invoke("list", "--due-by", "2025-02-29", code=2)

    # CSV escapes quotation marks
    exported = list(csv.DictReader(io.StringIO(invoke("export"))))
    assert exported[1]['note'] == 'Waiting for "review"'

    # CSV guards spreadsheet formulas
    assert exported[0]['title'] == "'=check"

    # Edit updates the title
    invoke("edit", task, "--title", "Scope revised", "--owner", "Ben", "--due", "none")
    assert 'Scope revised' in invoke('show', task)

    # Edit updates the owner
    assert task in invoke('list', '--owner', 'Ben')

    # Clear due date
    assert task not in invoke('list', '--overdue')

    # Edit requires at least one change
    assert 'at least one' in invoke('edit', task, code=2)

    # Move into blocked status
    invoke("move", task, "blocked")
    assert task in invoke('list', '--status', 'BLOCKED')

    # Summary includes blocked count
    assert 'BLOCKED: 1' in invoke('summary')

    # Completed items stay out of overdue results
    invoke("edit", task, "--due", "2000-01-01")
    invoke("move", task, "done")
    assert task not in invoke('list', '--overdue')

    # Completed items appear last
    assert invoke('list').splitlines()[-1].startswith(task)

    # Confirmed removal persists
    invoke("remove", task, "--confirm")
    assert 'Total: 1' in invoke('summary')

    # Concurrent writes retain all tasks
    with ThreadPoolExecutor(max_workers=4) as pool:
        list(pool.map(lambda value: invoke("add", f"Concurrent {value}"), range(8)))
    original = path.read_bytes()
    assert 'Total: 9' in invoke('summary')

    # Duplicate IDs invalidate a ledger
    header, row, *_ = path.read_text(encoding="utf-8").splitlines()
    path.write_text(f"{header}\n{row}\n{row}\n", encoding="utf-8")
    assert 'Invalid ledger row' in invoke('list', code=2)

    # Unknown ledger format is rejected
    path.write_text("unknown\n", encoding="utf-8")
    assert 'Unrecognised ledger format' in invoke('list', code=2)

    # Failed mutations preserve ledger bytes
    path.write_bytes(original)
    invoke("edit", high, "--title", " ", code=2)
    assert path.read_bytes() == original

    # Ambiguous prefixes require more characters
    fields = row.split("\t")
    first = "\t".join(["12345678-0000-4000-8000-000000000000", *fields[1:]])
    second = "\t".join(["12345678-0000-4000-8000-000000000001", *fields[1:]])
    path.write_text(f"{header}\n{first}\n{second}\n", encoding="utf-8")
    assert 'Ambiguous task ID' in invoke('show', '12345678', code=2)

print("Passed 54 acceptance checks.")
