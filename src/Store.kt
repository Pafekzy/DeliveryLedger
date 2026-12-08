package ledger

import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.time.LocalDate
import java.util.Base64
import java.util.UUID

class Store(path: Path) {
    private val file = path.toAbsolutePath().normalize()
    private val directory = file.parent
    private val lockFile = directory.resolve(file.fileName.toString() + ".lock")

    fun read(): List<Task> {
        if (Files.notExists(file)) return emptyList()
        return Files.newBufferedReader(file).use { reader ->
            require(reader.readLine() == "deliveryledger-v1") { "Unrecognised ledger format." }
            val ids = mutableSetOf<UUID>()
            reader.lineSequence().mapIndexed { index, line ->
                try {
                    val fields = line.split('\t')
                    require(fields.size == 7)
                    val id = UUID.fromString(fields[0])
                    require(ids.add(id))
                    Task(id, decode(fields[1]), decode(fields[2]),
                        fields[3].takeIf(String::isNotEmpty)?.let(LocalDate::parse),
                        Priority.valueOf(fields[4]), Status.valueOf(fields[5]), decode(fields[6]))
                } catch (error: IllegalArgumentException) {
                    throw IllegalArgumentException("Invalid ledger row " + (index + 2) + ".", error)
                } catch (error: java.time.DateTimeException) {
                    throw IllegalArgumentException("Invalid date in ledger row " + (index + 2) + ".", error)
                }
            }.toList()
        }
    }

    fun change(update: (List<Task>) -> List<Task>) {
        Files.createDirectories(directory)
        FileChannel.open(lockFile, StandardOpenOption.CREATE, StandardOpenOption.WRITE).use { channel ->
            channel.lock().use {
                val tasks = update(read())
                val temp = Files.createTempFile(directory, "ledger-", ".tmp")
                try {
                    Files.newBufferedWriter(temp).use { writer ->
                        writer.appendLine("deliveryledger-v1")
                        tasks.forEach { task ->
                            writer.appendLine(listOf(task.id, encode(task.title), encode(task.owner),
                                task.due ?: "", task.priority, task.status, encode(task.note)).joinToString("\t"))
                        }
                    }
                    FileChannel.open(temp, StandardOpenOption.WRITE).use { it.force(true) }
                    Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
                } finally {
                    Files.deleteIfExists(temp)
                }
            }
        }
    }

    private fun encode(value: String) = Base64.getEncoder().encodeToString(value.toByteArray(Charsets.UTF_8))
    private fun decode(value: String) = Base64.getDecoder().decode(value).toString(Charsets.UTF_8)
}
