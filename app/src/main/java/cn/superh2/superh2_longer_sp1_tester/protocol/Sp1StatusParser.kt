package cn.superh2.superh2_longer_sp1_tester.protocol

/**
 * Description:错误码和状态字解析器
 * Author: liu_ja
 * Created On: 2026/1/6 10:20
 */
/**
 * 错误码解析
 * 状态字低 4 bit
 */
enum class Sp1ErrorCode(val code: Int, val descZh: String)
{
    NONE(0, "无错误"),
    INIT_FAILED(1, "初始化错误（致命）"),
    UNKNOWN_CMD(2, "未知指令"),
    BAD_PARAM(3, "参数错误"),
    BAD_SEQUENCE(4, "非法指令序列"),
    RESERVED_5(5, "保留"),
    RESERVED_6(6, "保留/EEPROM失败（以设备实际为准）"),
    NOT_INITIALIZED(7, "泵未初始化"),
    PISTON_OVERLOAD(9, "活塞过载（致命）"),
    VALVE_OVERLOAD(10, "阀过载（致命）"),
    PISTON_MOVE_NOT_ALLOWED(11, "当前状态不允许活塞移动"),
    CMD_OVERFLOW(15, "指令溢出（长度/时序不合法）");

    companion object
    {
        fun from(code: Int): Sp1ErrorCode? = values().firstOrNull { it.code == code }
    }
}

/**
 * 状态字解析
 */
data class Sp1StatusWord(val raw: Int, val isIdle: Boolean, val errorCode: Int, val error: Sp1ErrorCode?)
{
    val isBusy: Boolean get() = !isIdle
    val hasError: Boolean get() = errorCode != 0
}