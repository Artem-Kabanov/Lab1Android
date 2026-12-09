package model

// Players are kept outside the primary constructor to avoid recursive data-class equals/hashCode.
data class Team(val name: String, val city: String) {
    val players: MutableList<Player> = mutableListOf()

    val totalTransferCost: Long by lazy { players.sumOf { it.transferCost } }
    val averageRedCards: Double by lazy { players.map { it.redCards }.average().takeUnless { it.isNaN() } ?: 0.0 }
}
