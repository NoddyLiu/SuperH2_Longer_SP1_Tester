package cn.superh2.superh2_longer_sp1_tester.protocol

import java.nio.charset.Charset

/**
 * Description:
 * OEM 协议关键字节：
 * STX=0x02, ETX=0x03
 * 校验：从 STX 到 ETX（包含）逐字节 XOR 得到 1 byte BCC。
 * Author: liu_ja
 * Created On: 2026/1/5 11:43
 */
object Sp1Oem
{
    const val STX: Byte = 0x02
    const val ETX: Byte = 0x03
    val ASCII: Charset = Charsets.US_ASCII

    /**
     * 文档：OEM 地址是 ASCII '0'..'E'，序号固定为 ASCII '1'
     */
    fun normalizePumpAddrAscii(addr: Char): Char {
        require(addr in '0'..'9' || addr in 'A'..'E') {
            "Pump address must be ASCII '0'..'9' or 'A'..'E'"
        }
        return addr
    }
}