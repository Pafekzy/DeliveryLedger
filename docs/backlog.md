# DeliveryLedger acceptance backlog

These entries describe the acceptance criteria for the project. The first 46 correspond to the integration harness. The repository’s issue tracker carries the corresponding acceptance criteria.

### 1. Default help

Run `the input in tests/integration.py`. Expect exit code 0 and output containing DeliveryLedger.

### 2. Help flag

Run `--help`. Expect exit code 0 and output containing add TITLE.

### 3. Version flag

Run `--version`. Expect exit code 0 and output containing 1.0.0.

### 4. Unknown command

Run `bogus`. Expect exit code 2 and output containing Unknown command.

### 5. Extra arguments

Run `summary extra`. Expect exit code 2 and output containing Wrong number.

### 6. Missing title

Run `add`. Expect exit code 2 and output containing Missing required.

### 7. Unknown option

Run `list --foo`. Expect exit code 2 and output containing Unknown option.

### 8. Duplicate options

Run `list --owner Ada --owner Ben`. Expect exit code 2 and output containing Duplicate option.

### 9. Missing option values

Run `add Task --owner --note`. Expect exit code 2 and output containing Missing value.

### 10. Invalid dates

Run `add Task --due 2025-02-29`. Expect exit code 2 and output containing valid ISO date.

### 11. Invalid priorities

Run `add Task --priority urgent`. Expect exit code 2 and output containing Choose one.

### 12. Invalid status filter

Run `list --status late`. Expect exit code 2 and output containing Choose one.

### 13. Blank titles

Run `add '   '`. Expect exit code 2 and output containing Title must.

### 14. Title length limit

Run `the input in tests/integration.py`. Expect exit code 2 and output containing Title must.

### 15. Owner length limit

Run `add Task --owner xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx`. Expect exit code 2 and output containing Owner must.

### 16. Control character validation

Run `add 'line
break'`. Expect exit code 2 and output containing control characters.

### 17. Empty ledger summary

Run `summary`. Expect exit code 0 and output containing Total: 0.

### 18. Empty CSV header

Run `export`. Expect exit code 0 and output containing id,title,owner,due,priority,status,note.

### 19. Short ID validation

Run `show 123`. Expect exit code 2 and output containing at least 8.

### 20. Unknown ID lookup

Run `show 00000000`. Expect exit code 2 and output containing Task not found.

### 21. Deletion confirmation

Run `remove 00000000 nope`. Expect exit code 2 and output containing Pass --confirm.

### 22. Task creation returns a UUID

Verify the “Task creation returns a UUID” scenario in tests/integration.py against the installed application.

### 23. Default status and priority

Verify the “Default status and priority” scenario in tests/integration.py against the installed application.

### 24. Unicode task fields round-trip

Verify the “Unicode task fields round-trip” scenario in tests/integration.py against the installed application.

### 25. Unique ID prefix lookup

Verify the “Unique ID prefix lookup” scenario in tests/integration.py against the installed application.

### 26. Owner filter ignores case

Verify the “Owner filter ignores case” scenario in tests/integration.py against the installed application.

### 27. Owner filter excludes nonmatches

Verify the “Owner filter excludes nonmatches” scenario in tests/integration.py against the installed application.

### 28. Search includes task notes

Verify the “Search includes task notes” scenario in tests/integration.py against the installed application.

### 29. Past deadlines are overdue

Verify the “Past deadlines are overdue” scenario in tests/integration.py against the installed application.

### 30. Priority sorting

Verify the “Priority sorting” scenario in tests/integration.py against the installed application.

### 31. CSV escapes quotation marks

Verify the “CSV escapes quotation marks” scenario in tests/integration.py against the installed application.

### 32. CSV guards spreadsheet formulas

Verify the “CSV guards spreadsheet formulas” scenario in tests/integration.py against the installed application.

### 33. Edit updates the title

Verify the “Edit updates the title” scenario in tests/integration.py against the installed application.

### 34. Edit updates the owner

Verify the “Edit updates the owner” scenario in tests/integration.py against the installed application.

### 35. Clear due date

Verify the “Clear due date” scenario in tests/integration.py against the installed application.

### 36. Edit requires at least one change

Verify the “Edit requires at least one change” scenario in tests/integration.py against the installed application.

### 37. Move into blocked status

Verify the “Move into blocked status” scenario in tests/integration.py against the installed application.

### 38. Summary includes blocked count

Verify the “Summary includes blocked count” scenario in tests/integration.py against the installed application.

### 39. Completed items stay out of overdue results

Verify the “Completed items stay out of overdue results” scenario in tests/integration.py against the installed application.

### 40. Completed items appear last

Verify the “Completed items appear last” scenario in tests/integration.py against the installed application.

### 41. Confirmed removal persists

Verify the “Confirmed removal persists” scenario in tests/integration.py against the installed application.

### 42. Concurrent writes retain all tasks

Verify the “Concurrent writes retain all tasks” scenario in tests/integration.py against the installed application.

### 43. Duplicate IDs invalidate a ledger

Verify the “Duplicate IDs invalidate a ledger” scenario in tests/integration.py against the installed application.

### 44. Unknown ledger format is rejected

Verify the “Unknown ledger format is rejected” scenario in tests/integration.py against the installed application.

### 45. Failed mutations preserve ledger bytes

Verify the “Failed mutations preserve ledger bytes” scenario in tests/integration.py against the installed application.

### 46. Ambiguous prefixes require more characters

Verify the “Ambiguous prefixes require more characters” scenario in tests/integration.py against the installed application.

### 47. Draw and document the project logo

Include a scalable SVG with an accessible title and show it in the README.

### 48. Build an installable JVM distribution

The Gradle application build provides a launcher and runtime dependencies.

### 49. Configure cross-platform GitHub Actions checks

The matrix runs the acceptance suite on Windows, Linux and macOS.

### 50. Package a non-root container

Build the Docker image and verify that a task survives across containers sharing a named volume.

### 51. Write a deployment and operations guide

Document build commands, storage locations, backup and exit codes.
