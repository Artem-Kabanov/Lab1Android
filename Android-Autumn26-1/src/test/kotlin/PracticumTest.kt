import kotlin.test.*
import model.*
import parser.*
import resolver.*
import filter.PlayerFilter

class PracticumTest {
    private fun p(name: String, team: Team, pos: Position, country: String, agency: String?,
                  cost: Long, goals: Int, assists: Int, red: Int = 0) =
        Player(name, team, pos, country, agency, cost, 30, goals, assists, 0, red)

    @Test fun `parser cleans and rejects rows`() {
        val header = "Name;Team;City;Position;Nationality;Agency;Transfer cost;Participations;Goals;Assists;Yellow cards;Red cards"
        val rows = sequenceOf(header,
            " Anna ; Club ; City ; fOrWaRd ; Germany ;  ; 100 ; 25 ; 2 ; 3 ; 0 ; 0",
            "Bob;Club;City;DEFENDER;Brazil;Agent;bad;20;1;0;0;0",
            "C;Club;City;wrong;Brazil;Agent;1;20;1;0;0;0",
            "D;;City;MIDFIELD;Brazil;Agent;1;20;1;0;0;0",
            "E;Club;City;MIDFIELD;Brazil;Agent;1;20;;0;0;0")
        val parsed = CsvParser.parseLines(rows)
        assertEquals(1, parsed.players.size)
        assertEquals(4, parsed.skippedCount)
        assertEquals("Anna", parsed.players.single().name)
        assertNull(parsed.players.single().agency)
        assertEquals(Position.FORWARD, parsed.players.single().position)
        assertEquals(1, parsed.players.single().team.players.size)
        assertEquals(Position.DEFENDER, Position.fromCsvTokenOrNull("  deFenDer  "))
        assertNull(Position.fromCsvTokenOrNull("unknown"))
    }

    @Test fun `all eight resolver queries`() {
        val a = Team("Alpha", "A")
        val b = Team("Beta", "B")
        val players = listOf(
            p("Zoe", a, Position.DEFENDER, "Germany", null, 10, 4, 1, 2),
            p("Amy", b, Position.FORWARD, "Germany", "Top", 30, 3, 3, 1),
            p("Bob", b, Position.DEFENDER, "France", "Best", 20, 2, 2, 1)
        )
        val r = Resolver(players)
        assertEquals(1, r.getCountWithoutAgency())
        assertEquals("Zoe" to 4, r.getBestScorerDefender())
        assertEquals("нападающий", r.getTheExpensiveGermanPlayerPosition())
        assertEquals(a, r.getTheRudestTeam())
        assertEquals(listOf(Position.FORWARD, Position.DEFENDER), r.getAverageTransferCostByPosition().keys.toList())
        assertEquals(30.0, r.getAverageTransferCostByPosition().getValue(Position.FORWARD))
        assertEquals(listOf("Amy", "Bob", "Zoe"), r.getMostValuablePlayers().map { it.name })
        assertEquals(mapOf("Germany" to "Top", "France" to "Best"), r.getMostPopularAgencyByCountry())
        assertEquals(6.0 / 9.0, r.getGoalsShareByMedianCost().first, 1e-9)
        assertEquals(3.0 / 9.0, r.getGoalsShareByMedianCost().second, 1e-9)
    }

    @Test fun `alphabetical tie breaking and even median`() {
        val t = Team("T", "C")
        val r = Resolver(listOf(
            p("B", t, Position.DEFENDER, "France", "Zulu", 10, 1, 1),
            p("A", t, Position.DEFENDER, "France", "Alpha", 20, 1, 1)
        ))
        assertEquals("A" to 1, r.getBestScorerDefender())
        assertEquals(listOf("A", "B"), r.getMostValuablePlayers().map { it.name })
        assertEquals("Alpha", r.getMostPopularAgencyByCountry().getValue("France"))
        assertEquals(0.5 to 0.5, r.getGoalsShareByMedianCost())
    }

    @Test fun `filter composition`() {
        val player = p("A", Team("T", "C"), Position.FORWARD, "Germany", null, 10, 2, 1)
        val f = PlayerFilter.And(PlayerFilter.ByPosition(Position.FORWARD), PlayerFilter.CheaperThan(20))
        assertTrue(f.matches(player))
        assertFalse(PlayerFilter.Not(f).matches(player))
        assertTrue(PlayerFilter.Or(PlayerFilter.Not(f), f).matches(player))
    }

    @Test fun `clean dataset parses without missing mandatory values`() {
        val stream = requireNotNull(javaClass.classLoader.getResourceAsStream("fakePlayers.csv"))
        val parsed = CsvParser.parse(stream)
        assertEquals(250, parsed.players.size)
        assertEquals(0, parsed.skippedCount)
    }
}
