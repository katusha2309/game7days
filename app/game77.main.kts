enum class ActionType(val title: String) {
    TRAIN("интенсивная тренировка (энергия -2, готовность +15/+18)"),
    BUY("купить дорогой спортпит (бюджет -30, готовность +20)"),
    REST("отдохнуть и поспать (энергия +4, бонус за свежесть)")
}

class Player {
    var ready: Int = 0
        private set
    var budget: Int = 100
        private set
    var energy: Int = 10
        private set
    var isAlive: Boolean = true
        private set

    private var lastAction: ActionType? = null
    var sameActionStreak: Int = 0
        private set
    var burnoutCount: Int = 0
        private set

    init {
        println("игрок создан. бюджет: $budget, энергия: $energy, готовность: $ready")
    }

    fun registerAction(action: ActionType) {
        if (lastAction == action) sameActionStreak++ else sameActionStreak = 0
        lastAction = action
    }

    fun applyBurnoutIfNeeded(): String {
        if (sameActionStreak >= 1) {
            burnoutCount = burnoutCount + 1
            addReady(-8)
            addEnergy(-1)
            return "ВЫГОРАНИЕ! Однообразие убивает мотивацию. (-8 готовности, -1 энергия)"
        }
        return ""
    }
    fun addReady(amount: Int){
        ready = ready+amount
        if (ready<0) ready = 0
    }
    fun addBudget(amount: Int){
        budget = budget+amount
        if (budget<0) {
            budget = 0
            isAlive = false
        }
    }
    fun addEnergy(amount:Int){
        energy = energy+amount
        if (energy<0) {
            energy = 0
            isAlive = false
        }
    }
    fun restAndRecover(): String{
        addEnergy(4)
        if (energy >=8) {
            addReady(3)
            return "отдых с пользой! (+4 энергии, +3 готовности за свежесть)"
        }
        return "отдохнули. (+4 энергии)"
    }

    override fun toString(): String{
        return "готовность:$ready, энергия:$energy, бюджет:$budget"
    }
}

data class DayLog(
    val day: Int,
    val actionName: String,
    val readyBefore: Int,
    val readyAfter: Int,
    val budgetSpent: Int,
    val energySpent: Int
){
    fun getReadyDiff(): Int = readyAfter - readyBefore

    override fun toString(): String{
        return "день $day:$actionName (готовность $readyBefore -> $readyAfter)"
    }
}

abstract class GameEvent(val name: String) {
    abstract fun applyEvent(player: Player): String
}

class FixedEvent(
    name: String,
    val readyBonus: Int,
    val energyBonus: Int,
    val budgetBonus: Int
) : GameEvent(name) {
    override fun applyEvent(player: Player): String {
        player.addReady(readyBonus)
        player.addEnergy(energyBonus)
        player.addBudget(budgetBonus)
        return "событие: $name (готовность: $readyBonus, энергия: $energyBonus, бюджет: $budgetBonus)"
    }

    override fun toString(): String {
        return "FixedEvent($name)"
    }
}

class ConditionalEvent(name: String) : GameEvent(name) {
    override fun applyEvent(player: Player): String {
        return if (player.energy < 4) {
            player.addReady(-10)
            "событие: $name. вы слишком устали. (-10 готовности)"
        } else if (player.budget > 60) {
            player.addReady(10)
            player.addBudget(-10)
            "событие: $name. есть деньги на тренера. (+10 готовности, -10 бюджета)"
        } else {
            "событие: $name. прошло без последствий."
        }
    }

    override fun toString(): String {
        return "ConditionalEvent($name)"
    }
}

class RecoveryEvent(name: String) : GameEvent(name) {
    override fun applyEvent(player: Player): String {
        return if (player.energy >= 8) {
            player.addReady(5)
            "событие: $name. крепкий сон дал силы. (+5 готовности)"
        } else if (player.energy < 4) {
            player.addReady(-5)
            "событие: $name. недосып, тело не восстановилось. (-5 готовности)"
        } else {
            "событие: $name. сон был обычным."
        }
    }

    override fun toString(): String {
        return "RecoveryEvent($name)"
    }
}

fun main() {
    val player = Player()
    val history = ArrayList<DayLog>()

    val events = listOf(
        FixedEvent("хороший сон", 0, 3, 0),
        FixedEvent("скидка в магазине", 0, 0, 20),
        FixedEvent("порвал очки для плавания", 0, 0, -15),
        FixedEvent("мотивационное видео", 5, -1, 0),
        ConditionalEvent("проверка пульса"),
        ConditionalEvent("приглашение на сборы"),
        ConditionalEvent("разговор с тренером"),
        ConditionalEvent("соревновательный стресс"),
        RecoveryEvent("восстановительный сон")
    )

    println("=== 7 ДНЕЙ ДО СОРЕВНОВАНИЙ ПО ПЛАВАНИЮ ===")
    println("цель: 100 готовности. Бюджет или энергия = 0 -> поражение.")
    println("правило 1: одно действие 2 дня подряд -> ВЫГОРАНИЕ (-8 готовности, -1 энергия)")
    println("правило 2: отдых при энергии >= 8 даёт +3 готовности")
    println("правило 3: тренировка при энергии >= 8 даёт +18 вместо +15")
    println()

    var day = 1
    while (day <= 7 && player.isAlive && player.ready < 100) {
        println("--- ДЕНЬ $day ---")
        println(player)
        println("1. ${ActionType.TRAIN.title}")
        println("2. ${ActionType.BUY.title}")
        println("3. ${ActionType.REST.title}")
        print("выберите действие (1-3): ")

        val input = readlnOrNull()
        var choice = 0
        if (input == "1") choice = 1
        else if (input == "2") choice = 2
        else if (input == "3") choice = 3

        val readyBefore = player.ready
        val budgetBefore = player.budget
        val energyBefore = player.energy
        var actionName = "пропуск дня"

        when (choice) {
            1 -> {
                actionName = ActionType.TRAIN.title
                if (player.energy >= 2) {
                    val energyBeforeTrain = player.energy
                    player.addEnergy(-2)
                    if (player.energy < 3) {
                        player.addReady(-5)
                        println("ПЕРЕТРЕНИРОВАННОСТЬ! (-5 готовности)")
                    } else if (energyBeforeTrain >= 8) {
                        player.addReady(18)
                        println("свежая тренировка. (+18 готовности)")
                    } else {
                        player.addReady(15)
                        println("отличная тренировка. (+15 готовности)")
                    }
                    player.registerAction(ActionType.TRAIN)
                } else {
                    println("не хватает энергии на тренировку (нужно 2).")
                }
            }
            2 -> {
                actionName = ActionType.BUY.title
                if (player.budget >= 30) {
                    player.addBudget(-30)
                    player.addReady(20)
                    println("купили спортпит. (+20 готовности)")
                    player.registerAction(ActionType.BUY)
                } else {
                    println("не хватает бюджета (нужно 30).")
                }
            }
            3 -> {
                actionName = ActionType.REST.title
                println(player.restAndRecover())
                player.registerAction(ActionType.REST)
            }
            else -> println("неверный выбор. день пропал.")
        }

        if (!player.isAlive) break

        val currentEvent = events.random()

        val burnoutText = player.applyBurnoutIfNeeded()
        if (burnoutText != "") println(burnoutText)

        if (!player.isAlive) break

        history.add(
            DayLog(
                day = day,
                actionName = actionName,
                readyBefore = readyBefore,
                readyAfter = player.ready,
                budgetSpent = budgetBefore - player.budget,
                energySpent = energyBefore - player.energy
            )
        )

        println()
        day = day + 1
    }

    println("========================================")
    if (player.ready >= 100) {
        println("ПОБЕДА! вы набрали ${player.ready} очков готовности и выиграли заплыв!")
    } else if (!player.isAlive) {
        println("ПОРАЖЕНИЕ. закончились силы или деньги. вы не дошли до старта.")
    } else {
        println("ПОРАЖЕНИЕ. время вышло. готовность: ${player.ready} из 100.")
    }

    if (history.size > 0) {
        println()
        println("--- СТАТИСТИКА ---")

        var bestDay = history[0]
        var worstDay = history[0]
        var totalBudgetSpent = 0
        var totalEnergySpent = 0

        for (i in 0 until history.size) {
            val record = history[i]
            if (record.getReadyDiff() > bestDay.getReadyDiff()) bestDay = record
            if (record.getReadyDiff() < worstDay.getReadyDiff()) worstDay = record
            totalBudgetSpent = totalBudgetSpent + record.budgetSpent
            totalEnergySpent = totalEnergySpent + record.energySpent
            println(record)
        }
//
        println("лучший день: ${bestDay.day} (прирост готовности: ${bestDay.getReadyDiff()})")
        println("худший день: ${worstDay.day} (прирост готовности: ${worstDay.getReadyDiff()})")
        println("всего потрачено бюджета: $totalBudgetSpent")
        println("всего потрачено энергии: $totalEnergySpent")
        println("срабатываний выгорания: ${player.burnoutCount}")
    }
}

