package ledger

import java.time.LocalDate
import java.util.UUID

enum class Status { TODO, IN_PROGRESS, BLOCKED, DONE }
enum class Priority { LOW, NORMAL, HIGH }

data class Task(
    val id: UUID,
    val title: String,
    val owner: String,
    val due: LocalDate?,
    val priority: Priority,
    val status: Status = Status.TODO,
    val note: String = ""
) {
    init {
        require(title.isNotBlank() && title.length <= 120) { "Title must contain 1–120 characters." }
        require(owner.length <= 80) { "Owner must contain at most 80 characters." }
        require(note.length <= 2000) { "Note must contain at most 2,000 characters." }
        require(listOf(title, owner, note).none { field -> field.any(Char::isISOControl) }) {
            "Text fields cannot contain control characters."
        }
    }

    fun overdue(today: LocalDate) = status != Status.DONE && due?.isBefore(today) == true
}

fun List<Task>.ordered() = sortedWith(
    compareBy<Task> { it.status == Status.DONE }
        .thenByDescending { it.priority }
        .thenBy { it.due ?: LocalDate.MAX }
        .thenBy { it.id }
)

fun csvCell(text: String): String {
    val safe = if (text.trimStart().firstOrNull() in listOf('=', '+', '-', '@')) "'" + text else text
    return "\"" + safe.replace("\"", "\"\"") + "\""
}
