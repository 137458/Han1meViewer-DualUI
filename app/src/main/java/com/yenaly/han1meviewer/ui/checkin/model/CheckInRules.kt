package com.yenaly.han1meviewer.ui.checkin.model

/** 每日打卡次数上限：今日卡片与打卡弹窗共用，避免各自写死魔法数字。 */
const val CHECK_IN_MAX_PER_DAY = 20

/** 「成神」彩蛋对应的当日打卡次数。 */
const val CHECK_IN_GOD_EGG_THRESHOLD = 6

/** 「整十」彩蛋的步长。 */
const val CHECK_IN_ROUND_EGG_STEP = 10

/** 打卡彩蛋种类；文案由调用方按种类取对应字符串资源。 */
enum class CheckInEgg { NONE, THREE, FOUR, GOD, ROUND }

/**
 * 按「当日累计第几次打卡」判定彩蛋。
 *
 * @param totalCount 包含本次在内的当日打卡次数
 * @return 命中的彩蛋种类，未命中为 [CheckInEgg.NONE]
 */
fun checkInEggFor(totalCount: Int): CheckInEgg = when {
    totalCount == 3 -> CheckInEgg.THREE
    totalCount == 4 -> CheckInEgg.FOUR
    totalCount == CHECK_IN_GOD_EGG_THRESHOLD -> CheckInEgg.GOD
    totalCount > 0 && totalCount % CHECK_IN_ROUND_EGG_STEP == 0 -> CheckInEgg.ROUND
    else -> CheckInEgg.NONE
}
