package parser

import model.Player
import model.Position
import model.Team
import java.io.InputStream
import java.io.File

// The number of skipped rows excludes the header and blank physical lines.
data class ParseResult(val players: List<Player>, val skippedCount: Int)

object CsvParser {
    fun parse(file: File): ParseResult = file.bufferedReader().use { parseLines(it.lineSequence()) }
    fun parse(input: InputStream): ParseResult = input.bufferedReader().use { parseLines(it.lineSequence()) }
    fun parseLines(lines: Sequence<String>): ParseResult {
        val teams = mutableMapOf<Pair<String, String>, Team>()
        val players = mutableListOf<Player>()
        var skipped = 0
        lines.drop(1).filter { it.isNotBlank() }.forEach { line ->
            // The supplied files use semicolons; split retains empty trailing cells.
            val fields = line.split(';').map(String::trim)
            if (fields.size != 12) { skipped++; return@forEach }
            val name = fields[0]
            val teamName = fields[1]
            val city = fields[2]
            val rawPosition = fields[3]
            val nationality = fields[4]
            val rawAgency = fields[5]
            val position = Position.fromCsvTokenOrNull(rawPosition)
            if (listOf(name, teamName, city, nationality).any(String::isBlank) || position == null) {
                skipped++; return@forEach
            }
            val cost = fields[6].toLongOrNull()
            val matches = fields[7].toIntOrNull()
            val goals = fields[8].toIntOrNull()
            val assists = fields[9].toIntOrNull()
            val yellow = fields[10].toIntOrNull()
            val red = fields[11].toIntOrNull()
            if (cost == null || matches == null || goals == null || assists == null || yellow == null || red == null ||
                cost < 0 || matches < 0 || goals < 0 || assists < 0 || yellow < 0 || red < 0
            ) { skipped++; return@forEach }
            val team = teams.getOrPut(teamName to city) { Team(teamName, city) }
            val player = Player(name, team, position, nationality, rawAgency.ifBlank { null },
                cost, matches, goals, assists, yellow, red)
            players.add(player)
            team.players.add(player)
        }
        return ParseResult(players, skipped)
    }

    // Stream rows one at a time without creating a list of every player.
    fun firstCardlessExpensivePlayer(file: File): Player? = file.useLines { lines ->
        val teams = mutableMapOf<Pair<String, String>, Team>()
        lines.drop(1).mapNotNull { line ->
            val f = line.split(';').map(String::trim)
            if (f.size != 12) return@mapNotNull null
            val position = Position.fromCsvTokenOrNull(f[3]) ?: return@mapNotNull null
            if (listOf(f[0], f[1], f[2], f[4]).any(String::isBlank)) return@mapNotNull null
            val values = (6..11).map { f[it].toLongOrNull() ?: return@mapNotNull null }
            if (values.any { it < 0 } || values.drop(1).any { it > Int.MAX_VALUE }) return@mapNotNull null
            if (values[0] <= 50_000_000 || values[1] < 25 || values[4] != 0L || values[5] != 0L) return@mapNotNull null
            val team = teams.getOrPut(f[1] to f[2]) { Team(f[1], f[2]) }
            Player(f[0], team, position, f[4], f[5].ifBlank { null }, values[0],
                values[1].toInt(), values[2].toInt(), values[3].toInt(), values[4].toInt(), values[5].toInt())
        }.firstOrNull()
    }
}
