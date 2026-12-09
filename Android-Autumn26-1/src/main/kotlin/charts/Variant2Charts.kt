package charts

import model.Player
import model.Position
import org.jfree.chart.ChartFactory
import org.jfree.chart.ChartUtils
import org.jfree.chart.plot.PlotOrientation
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer
import org.jfree.data.category.DefaultCategoryDataset
import org.jfree.data.xy.XYSeries
import org.jfree.data.xy.XYSeriesCollection
import java.awt.BasicStroke
import java.awt.Color
import java.io.File

object Variant2Charts {
    fun save(players: List<Player>, directory: File = File("build/charts")) {
        directory.mkdirs()
        saveTopTeams(players, File(directory, "variant2-top10-teams.png"))
        saveForwards(players, File(directory, "variant2-forwards.png"))
    }

    fun saveTopTeams(players: List<Player>, destination: File) {
        val dataset = DefaultCategoryDataset()
        players.groupBy { it.team }
            .mapValues { (_, members) -> members.sumOf { it.transferCost } }
            .entries.sortedByDescending { it.value }.take(10)
            .reversed() // JFreeChart horizontal bars appear bottom-to-top in dataset order.
            .forEach { (team, cost) -> dataset.addValue(cost, "Стоимость", "${team.name} (${team.city})") }
        val chart = ChartFactory.createBarChart(
            "Топ-10 команд по стоимости состава", "Команда", "Трансферная стоимость",
            dataset, PlotOrientation.HORIZONTAL, false, true, false
        )
        ChartUtils.saveChartAsPNG(destination, chart, 1200, 700)
    }

    fun saveForwards(players: List<Player>, destination: File) {
        val forwards = players.filter { it.position == Position.FORWARD }.sortedBy { it.transferCost }
        val dots = XYSeries("Нападающие", false, true)
        forwards.forEach { dots.add(it.transferCost.toDouble(), it.goals.toDouble()) }
        val dataset = XYSeriesCollection(dots)
        val chart = ChartFactory.createScatterPlot(
            "Цена и результативность нападающих", "Трансферная стоимость", "Голы", dataset
        )
        val plot = chart.xyPlot
        val maxYellow = forwards.maxOfOrNull { it.yellowCards }?.coerceAtLeast(1) ?: 1
        plot.renderer = object : XYLineAndShapeRenderer(false, true) {
            override fun getItemPaint(row: Int, column: Int): java.awt.Paint {
                val ratio = forwards[column].yellowCards.toFloat() / maxYellow
                return Color(40 + (200 * ratio).toInt(), 110 - (65 * ratio).toInt(), 210 - (165 * ratio).toInt())
            }
        }
        val trend = XYSeries("Скользящее среднее", false, true)
        val window = minOf(7, forwards.size)
        if (window > 0) {
            forwards.windowed(window).forEach { group ->
                trend.add(group.map { it.transferCost.toDouble() }.average(), group.map { it.goals.toDouble() }.average())
            }
        }
        plot.setDataset(1, XYSeriesCollection(trend))
        plot.setRenderer(1, XYLineAndShapeRenderer(true, false).apply {
            setSeriesPaint(0, Color(25, 80, 160))
            setSeriesStroke(0, BasicStroke(3f))
        })
        chart.addSubtitle(org.jfree.chart.title.TextTitle("Цвет точек: от синего (мало жёлтых карточек) к красному (много); окно = $window"))
        ChartUtils.saveChartAsPNG(destination, chart, 1200, 700)
    }
}
