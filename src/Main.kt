package ledger

import java.io.IOException
import java.io.PrintStream
import java.nio.file.Path
import java.time.Clock
import java.time.DateTimeException
import java.time.LocalDate
import java.util.UUID
import kotlin.system.exitProcess

private const val HELP = """DeliveryLedger
  add TITLE [--owner NAME] [--due YYYY-MM-DD] [--priority LOW|NORMAL|HIGH] [--note TEXT]
  list [--status STATUS] [--owner NAME] [--search TEXT] [--priority PRIORITY] [--due-by DATE] [--overdue]
  show ID
  move ID TODO|IN_PROGRESS|BLOCKED|DONE
  edit ID [--title TITLE] [--owner NAME] [--due DATE|none] [--priority PRIORITY] [--note TEXT]
  remove ID --confirm
  summary
  export
  help
  version

Set DELIVERYLEDGER_FILE to choose the ledger path. The default is ~/.deliveryledger/tasks.tsv.
Full UUIDs and unique prefixes of at least 8 hexadecimal characters are accepted."""

fun main(args: Array<String>) {
    exitProcess(run(args.toList(), {
        val path = System.getenv("DELIVERYLEDGER_FILE")?.takeIf(String::isNotBlank)
        Store(path?.let(Path::of) ?: Path.of(System.getProperty("user.home"), ".deliveryledger", "tasks.tsv"))
    }))
}

internal fun run(
    args: List<String>,
    store: () -> Store,
    output: PrintStream = PrintStream(System.out, true, Charsets.UTF_8),
    errors: PrintStream = PrintStream(System.err, true, Charsets.UTF_8),
    clock: Clock = Clock.systemDefaultZone()
): Int {
    val command = args.firstOrNull() ?: "help"
    val arguments = args.drop(1)
    val today = LocalDate.now(clock)
    return try {
        when (command) {
            "help", "--help", "-h" -> { exact(arguments, 0); output.println(HELP) }
            "version", "--version" -> { exact(arguments, 0); output.println("DeliveryLedger 1.0.0") }
            "add" -> {
                val title = positional(arguments).trim()
                val options = options(arguments.drop(1), setOf("owner", "due", "priority", "note"))
                val task = Task(UUID.randomUUID(), title, options["owner"].orEmpty().trim(),
                    options["due"]?.let(LocalDate::parse),
                    options["priority"]?.let { choice<Priority>(it) } ?: Priority.NORMAL,
                    note = options["note"].orEmpty())
                store().change { it + task }
                output.println(task.id)
            }
            "list" -> {
                val options = options(arguments, setOf("status", "owner", "search", "priority", "due-by"), setOf("overdue"))
                val status = options["status"]?.let { choice<Status>(it) }
                val priority = options["priority"]?.let { choice<Priority>(it) }
                val dueBy = options["due-by"]?.let(LocalDate::parse)
                store().read().filter { task ->
                    (status == null || task.status == status) &&
                        (priority == null || task.priority == priority) &&
                        (dueBy == null || task.due?.let { !it.isAfter(dueBy) } == true) &&
                        (options["owner"]?.let { task.owner.equals(it, ignoreCase = true) } ?: true) &&
                        (options["search"]?.let { task.title.contains(it, true) || task.note.contains(it, true) } ?: true) &&
                        ("overdue" !in options || task.overdue(today))
                }.ordered().forEach { output.println(row(it, today)) }
            }
            "show" -> {
                exact(arguments, 1)
                val task = find(store().read(), arguments[0])
                output.println(row(task, today))
                if (task.note.isNotEmpty()) output.println(task.note)
            }
            "move" -> {
                exact(arguments, 2)
                val status = choice<Status>(arguments[1])
                store().change { tasks -> replace(tasks, arguments[0]) { it.copy(status = status) } }
            }
            "edit" -> {
                val id = positional(arguments)
                val options = options(arguments.drop(1), setOf("title", "owner", "due", "priority", "note"))
                require(options.isNotEmpty()) { "Supply at least one field to edit." }
                store().change { tasks -> replace(tasks, id) { task ->
                    task.copy(title = options["title"]?.trim() ?: task.title,
                        owner = options["owner"]?.trim() ?: task.owner,
                        due = if ("due" in options) options.getValue("due").takeUnless { it == "none" }?.let(LocalDate::parse) else task.due,
                        priority = options["priority"]?.let { choice<Priority>(it) } ?: task.priority,
                        note = options["note"] ?: task.note)
                } }
            }
            "remove" -> {
                exact(arguments, 2)
                require(arguments[1] == "--confirm") { "Pass --confirm to remove a task." }
                store().change { tasks -> tasks - find(tasks, arguments[0]) }
            }
            "summary" -> {
                exact(arguments, 0)
                val tasks = store().read()
                output.println("Total: " + tasks.size)
                Status.entries.forEach { status -> output.println(status.name + ": " + tasks.count { it.status == status }) }
                output.println("Overdue: " + tasks.count { it.overdue(today) })
            }
            "export" -> {
                exact(arguments, 0)
                val tasks = store().read().ordered()
                output.println("id,title,owner,due,priority,status,note")
                tasks.forEach { task ->
                    output.println(listOf(task.id.toString(), task.title, task.owner, task.due?.toString().orEmpty(),
                        task.priority.name, task.status.name, task.note).joinToString(",", transform = ::csvCell))
                }
            }
            else -> throw IllegalArgumentException("Unknown command. Run help for usage.")
        }
        0
    } catch (error: IllegalArgumentException) {
        errors.println("Error: " + error.message)
        2
    } catch (_: DateTimeException) {
        errors.println("Error: supply a valid ISO date (YYYY-MM-DD).")
        2
    } catch (error: IOException) {
        errors.println("Storage error: " + error.message)
        1
    }
}

private fun positional(args: List<String>): String {
    require(args.isNotEmpty()) { "Missing required argument. Run help for usage." }
    return args.first()
}

private fun exact(args: List<String>, count: Int) {
    require(args.size == count) { "Wrong number of arguments. Run help for usage." }
}

private fun options(args: List<String>, values: Set<String>, flags: Set<String> = emptySet()): Map<String, String> {
    val options = linkedMapOf<String, String>()
    var index = 0
    while (index < args.size) {
        val token = args[index++]
        val name = token.removePrefix("--")
        require(token.startsWith("--") && (name in values || name in flags)) { "Unknown option: " + token }
        require(name !in options) { "Duplicate option: " + token }
        if (name in flags) {
            options[name] = ""
        } else {
            require(index < args.size && !args[index].startsWith("--")) { "Missing value for " + token }
            options[name] = args[index++]
        }
    }
    return options
}

private inline fun <reified T : Enum<T>> choice(value: String): T =
    enumValues<T>().firstOrNull { it.name.equals(value, ignoreCase = true) }
        ?: throw IllegalArgumentException("Choose one of " + enumValues<T>().joinToString { it.name } + ".")

private fun find(tasks: List<Task>, id: String): Task {
    require(Regex("[0-9a-fA-F]{8,32}|[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}").matches(id)) {
        "Expected a UUID or a hexadecimal prefix of at least 8 characters."
    }
    val needle = id.replace("-", "")
    val matches = tasks.filter { it.id.toString().replace("-", "").startsWith(needle, ignoreCase = true) }
    require(matches.isNotEmpty()) { "Task not found." }
    require(matches.size == 1) { "Ambiguous task ID. Supply more characters." }
    return matches.single()
}

private fun replace(tasks: List<Task>, id: String, update: (Task) -> Task): List<Task> {
    val found = find(tasks, id)
    return tasks.map { if (it.id == found.id) update(it) else it }
}

private fun row(task: Task, today: LocalDate): String {
    val overdue = if (task.overdue(today)) " [OVERDUE]" else ""
    return listOf(task.id, task.status, task.priority, task.due ?: "—",
        task.owner.ifBlank { "Unassigned" }, task.title + overdue).joinToString(" | ")
}
