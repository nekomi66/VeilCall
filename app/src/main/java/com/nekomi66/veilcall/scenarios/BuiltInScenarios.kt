package com.nekomi66.veilcall.scenarios

object BuiltInScenarios {

    val all: List<CallScenario> = listOf(
        CallScenario(
            id = "boss_urgent",
            title = "老板急电",
            subtitle = "客户临时加急，线上突发状况",
            category = ScenarioCategory.WORK,
            callerName = "张总",
            callerNumber = "13800138001",
            delaySeconds = 5,
            ttsScript = "喂，你在哪呢？刚才客户临时发来一个紧急需求，线上出了点状况，你现在方便赶紧回公司或者找个地方开电脑处理一下吗？很急！",
            repeatTts = false,
            speakerDefault = false,
            isBuiltIn = true
        ),
        CallScenario(
            id = "delivery_arrived",
            title = "快递到了",
            subtitle = "重要包裹需本人下楼签收",
            category = ScenarioCategory.LIFE,
            callerName = "顺丰快递",
            callerNumber = "95338",
            delaySeconds = 5,
            ttsScript = "您好，顺丰快递，您有一个需要本人签收的重要包裹，我已经到您楼下了，请问现在方便下来拿一下吗？",
            repeatTts = false,
            speakerDefault = false,
            isBuiltIn = true
        ),
        CallScenario(
            id = "takeout_call",
            title = "外卖送达",
            subtitle = "外卖已放楼下外卖柜，速去取餐",
            category = ScenarioCategory.LIFE,
            callerName = "外卖骑手",
            callerNumber = "10105757",
            delaySeconds = 3,
            ttsScript = "您好，您的外卖已经送到楼下外卖柜了，麻烦您下来取一下餐，谢谢！",
            repeatTts = false,
            speakerDefault = false,
            isBuiltIn = true
        ),
        CallScenario(
            id = "family_urgent",
            title = "家人急事",
            subtitle = "家里找不到钥匙，催你早点回家",
            category = ScenarioCategory.FAMILY,
            callerName = "妈妈",
            callerNumber = "13912345678",
            delaySeconds = 10,
            ttsScript = "喂，你在外面忙吗？家里有点急事，钥匙找不到了，你现在方不方便早点回来一趟呀？",
            repeatTts = false,
            speakerDefault = false,
            isBuiltIn = true
        ),
        CallScenario(
            id = "move_car",
            title = "物业挪车",
            subtitle = "车辆挡住通道，物业催促下楼挪车",
            category = ScenarioCategory.LIFE,
            callerName = "小区物业",
            callerNumber = "010-82886600",
            delaySeconds = 5,
            ttsScript = "您好，这里是物业服务中心，刚才有业主反映您的车稍微挡住通道了，麻烦您现在方便下来挪一下车吗？非常感谢！",
            repeatTts = false,
            speakerDefault = false,
            isBuiltIn = true
        ),
        CallScenario(
            id = "friend_sos",
            title = "朋友救急",
            subtitle = "忘带钥匙被锁门外，急需支援",
            category = ScenarioCategory.FAMILY,
            callerName = "林浩",
            callerNumber = "18600228899",
            delaySeconds = 5,
            ttsScript = "喂！救命啊，我出门忘带钥匙被锁门外了，手机也没电了，你现在在哪呢，能不能赶紧过来帮帮我？",
            repeatTts = false,
            speakerDefault = false,
            isBuiltIn = true
        ),
        CallScenario(
            id = "meeting_reminder",
            title = "重要会议",
            subtitle = "评审会提前开始，全员等你发言",
            category = ScenarioCategory.WORK,
            callerName = "项目助理",
            callerNumber = "13501234567",
            delaySeconds = 15,
            ttsScript = "您好，提醒一下，十分钟后的线上评审会议提前开始了，大家都在会议室等您发言呢，麻烦您尽快上线！",
            repeatTts = false,
            speakerDefault = false,
            isBuiltIn = true
        ),
        CallScenario(
            id = "hospital_followup",
            title = "医院回访",
            subtitle = "复诊时间确认，礼貌离场接听",
            category = ScenarioCategory.LIFE,
            callerName = "市立医院预约中心",
            callerNumber = "021-62489999",
            delaySeconds = 10,
            ttsScript = "您好，这里是市立医院预约中心，跟您确认一下明天上午的复诊时间，请问您方便接听确认一下吗？",
            repeatTts = false,
            speakerDefault = false,
            isBuiltIn = true
        )
    )

    fun findById(id: String): CallScenario? = all.firstOrNull { it.id == id }
}
