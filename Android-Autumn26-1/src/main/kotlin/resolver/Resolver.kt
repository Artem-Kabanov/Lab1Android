package resolver

import model.Player
import model.Position
import model.Team

class Resolver(private val players: List<Player>) : IResolver {
    override fun getCountWithoutAgency(): Int = players.count { it.agency == null }

    override fun getBestScorerDefender(): Pair<String, Int> = players
        .filter { it.position == Position.DEFENDER }
        .sortedWith(compareByDescending<Player> { it.goals }.thenBy { it.name })
        .firstOrNull()?.let { it.name to it.goals } ?: ("" to 0)

    override fun getTheExpensiveGermanPlayerPosition(): String = players
        .filter { it.nationality.equals("Germany", ignoreCase = true) }
        .maxWithOrNull(compareBy<Player> { it.transferCost }.thenBy { it.name })
        ?.position?.russianName.orEmpty()

    override fun getTheRudestTeam(): Team = players
        .groupBy { it.team }
        .maxWithOrNull(compareBy<Map.Entry<Team, List<Player>>> { (_, members) ->
            members.map { it.redCards }.average()
        }.thenBy { it.key.name })
        ?.key ?: error("Cannot pick a team from an empty player list")

    override fun getAverageTransferCostByPosition(): Map<Position, Double> = players
        .groupBy { it.position }
        .mapValues { (_, members) -> members.map { it.transferCost }.average() }
        .toList()
        .sortedWith(compareByDescending<Pair<Position, Double>> { it.second }.thenBy { it.first.name })
        .toMap(linkedMapOf())

    override fun getMostValuablePlayers(): List<Player> = players
        .sortedWith(compareByDescending<Player> { it.goals + 2L * it.assists }.thenBy { it.name })
        .take(3)

    override fun getMostPopularAgencyByCountry(): Map<String, String> = players
        .filter { it.agency != null }
        .groupBy { it.nationality }
        .mapValues { (_, members) ->
            members.groupingBy { it.agency!! }.eachCount().entries
                .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                .first().key
        }

    override fun getGoalsShareByMedianCost(): Pair<Double, Double> {
        if (players.isEmpty()) return 0.0 to 0.0
        val costs = players.map { it.transferCost }.sorted()
        val median = if (costs.size % 2 == 1) costs[costs.size / 2].toDouble()
                     else costs[costs.size / 2 - 1] / 2.0 + costs[costs.size / 2] / 2.0
        val totalGoals = players.sumOf { it.goals.toLong() }
        if (totalGoals == 0L) return 0.0 to 0.0
        val cheaperGoals = players.filter { it.transferCost <= median }.sumOf { it.goals.toLong() }
        val cheapShare = cheaperGoals.toDouble() / totalGoals
        return cheapShare to (1.0 - cheapShare)
    }
}
