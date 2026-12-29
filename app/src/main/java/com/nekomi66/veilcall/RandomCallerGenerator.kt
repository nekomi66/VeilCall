package com.nekomi66.veilcall

import kotlin.random.Random

enum class RandomCallerCategory(val label: String) {
    WORK("职场领导"),
    DELIVERY("快递外卖"),
    FAMILY("家人亲友"),
    LANDLINE("陌生座机")
}

data class GeneratedCaller(
    val name: String,
    val number: String,
    val category: RandomCallerCategory
)

object RandomCallerGenerator {

    private val workNames = listOf(
        "张总",
        "李经理",
        "王总监",
        "陈主管",
        "刘副总",
        "周主任",
        "赵部长",
        "孙经理",
        "吴总监",
        "郑老师"
    )

    private val deliveryNames = listOf(
        "顺丰快递",
        "京东物流",
        "美团骑手",
        "饿了么骑手",
        "中通快递",
        "圆通速递",
        "韵达快递",
        "菜鸟驿站",
        "闪送员",
        "盒马配送"
    )

    private val familyNames = listOf(
        "妈妈",
        "爸爸",
        "姐姐",
        "哥哥",
        "妹妹",
        "弟弟",
        "姑姑",
        "舅舅",
        "老婆",
        "老公"
    )

    private val landlineEntries = listOf(
        "北京来电" to "010",
        "上海来电" to "021",
        "广州来电" to "020",
        "深圳来电" to "0755"
    )

    private val mobilePrefixes = listOf("138", "139", "186", "150", "158")

    fun generate(category: RandomCallerCategory? = null): GeneratedCaller {
        val resolvedCategory = category ?: RandomCallerCategory.entries.random()
        return when (resolvedCategory) {
            RandomCallerCategory.WORK -> GeneratedCaller(
                name = workNames.random(),
                number = generateMobileNumber(),
                category = resolvedCategory
            )

            RandomCallerCategory.DELIVERY -> GeneratedCaller(
                name = deliveryNames.random(),
                number = generateMobileNumber(),
                category = resolvedCategory
            )

            RandomCallerCategory.FAMILY -> GeneratedCaller(
                name = familyNames.random(),
                number = generateMobileNumber(),
                category = resolvedCategory
            )

            RandomCallerCategory.LANDLINE -> {
                val (cityLabel, areaCode) = landlineEntries.random()
                GeneratedCaller(
                    name = cityLabel,
                    number = generateLandlineNumber(areaCode),
                    category = resolvedCategory
                )
            }
        }
    }

    private fun generateMobileNumber(): String {
        val prefix = mobilePrefixes.random()
        val suffix = buildString(8) {
            repeat(8) {
                append(Random.nextInt(0, 10))
            }
        }
        return "$prefix$suffix"
    }

    private fun generateLandlineNumber(areaCode: String): String {
        val firstPart = buildString(4) {
            append('8')
            repeat(3) {
                append(Random.nextInt(0, 10))
            }
        }
        val secondPart = buildString(4) {
            repeat(4) {
                append(Random.nextInt(0, 10))
            }
        }
        return "$areaCode-$firstPart $secondPart"
    }
}
