import charts.Variant2Charts
import model.Position
import parser.CsvParser
import report.report
import resolver.Resolver

fun main() {
    val resource = requireNotNull(object {}.javaClass.getResourceAsStream("/fakePlayersDirty.csv"))
    val result = CsvParser.parse(resource)
    val players = result.players
    val resolver = Resolver(players)
    println("Прочитано игроков: ${players.size}; пропущено строк: ${result.skippedCount}")
    println("1. Без агентства: ${resolver.getCountWithoutAgency()}")
    println("2. Лучший защитник: ${resolver.getBestScorerDefender()}")
    println("3. Позиция самого дорогого немца: ${resolver.getTheExpensiveGermanPlayerPosition()}")
    println("4. Команда с максимумом удалений: ${resolver.getTheRudestTeam()}")
    println("5. Средняя стоимость по позициям: ${resolver.getAverageTransferCostByPosition()}")
    println("6. Топ-3 полезных игроков: ${resolver.getMostValuablePlayers().map { it.name }}")
    println("7. Популярные агентства по странам: ${resolver.getMostPopularAgencyByCountry()}")
    println("8. Доли голов по медиане: ${resolver.getGoalsShareByMedianCost()}")
    println(report {
        metric("Без агентства") { players.count { it.agency == null } }
        section("Атаки") { metric("Всего голов") { players.sumOf { it.goals } } }
        metric("Нападающие") { players.count { it.position == Position.FORWARD } }
    })
    Variant2Charts.save(players)
    println("Графики сохранены в build/charts/")
}
