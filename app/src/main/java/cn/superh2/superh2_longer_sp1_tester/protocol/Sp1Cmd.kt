package cn.superh2.superh2_longer_sp1_tester.protocol

/**
 * Description:命令构造器
 * 片段可拼成指令串，例如： initZ(1) + speedV(2000) + moveAbs(6000) + valveOut()
 * Author: liu_ja
 * Created On: 2026/1/5 13:54
 */
object Sp1Cmd
{
    // -------- 执行/控制（指令串相关）--------
    fun run(): String = "R"
    fun runAgain(): String = "X"
    fun pause(): String = "h"
    fun resume(): String = "r"
    fun loop(times: Int): String = "G$times"     // times=0 无限循环
    fun loopBegin(): String = "g"
    fun delay(ms: Int): String = "M$ms"
    fun hold(n: Int): String = "H$n"
    fun terminate(): String = "T"                // 终止活塞相关运动

    // ---- 活塞运动 ----
    // A<n> 0..6000(部分可到6150)
    fun moveAbs(pos: Int): String
    {
        require(pos in 0..6150)
        return "A$pos"
    }
    // P<n> 向下/抽取
    fun pull(steps: Int): String
    {
        require(steps in 0..6000)
        return "P$steps"
    }
    // D<n> 向上/分配
    fun dispense(steps: Int): String
    {
        require(steps in 0..6000)
        return "D$steps"
    }

    // ---- 阀控制 ----
    fun valveIn(): String = "I"
    fun valveOut(): String = "O"
    fun valveBypass(): String = "B"
    fun valveExtra(): String = "E"

    // ---- 初始化 ----
    fun initZ(n: Int): String = "Z$n"
    fun initY(n: Int): String = "Y$n"
    fun initW(n: Int): String = "W$n"

    // ---- 速度/加减速/回退/微步 ----
    fun speedStartHz(hz: Int): String = "v$hz"
    fun speedRunHz(hz: Int): String = "V$hz"
    fun speedStopHz(hz: Int): String = "c$hz"
    fun speedTable(index: Int): String = "S$index"     // 0..40
    fun slope(index: Int): String = "L$index"          // 1..20
    fun backlash(steps: Int): String = "K$steps"       // 0..31
    fun microstep(mode: Int): String = "N$mode"        // 0整步 / 1微步

    // ---- 外控输出（OC 输出）----
    fun outMask(mask: Int): String = "J$mask"          // 0..7

    // ---- EEPROM 指令串（0..14）----
    fun eepromSave(slot: Int): String = "s$slot"
    fun eepromExec(slot: Int): String = "e$slot"

    // ---- 报告/查询 ----
    fun qTargetPos(): String = "?"
    fun qStartSpeed(): String = "?1"
    fun qRunSpeed(): String = "?2"
    fun qStopSpeed(): String = "?3"
    fun qCurrentPos(): String = "?4"
    fun qBufferState(): String = "?10"
    fun qBacklash(): String = "?12"
    fun qPumpAddr(): String = "?15"
    fun qErrorCode(): String = "?16"
    fun qVersion(): String = "?23"
    fun qErrorAndStatusWord(): String = "Q"

    // 兜底：允许你临时拼原始片段（调试期很有用）
    fun raw(ascii: String): String = ascii
}