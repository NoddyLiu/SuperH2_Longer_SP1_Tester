package cn.superh2.longer_sp1_tester.protocol

/**
 * Description: 发送帧
 * Author: liu_ja
 * Created On: 2026/1/5 11:56
 */
data class OemFrame(
    val pumpAddrAscii: Char,     // '0'..'E'
    val seqAscii: Char = '1',    // 文档固定 '1'
    val dataBlockAscii: String   // 命令串/查询串，如 "?23" 或 "Z1V2000A6000R"
)

/**
 * Description: 接收帧
 * Author: liu_ja
 * Created On: 2026/1/5 11:58
 */
data class OemResponse(
    val rawFrame: ByteArray,
    val pumpAddrAscii: Char,
    val seqAscii: Char,
    val dataBlockAscii: String
)

/**
 * Description:帧编码、解码
 * Author: liu_ja
 * Created On: 2026/1/5 13:45
 */
object OemCodec
{
    fun encode(frame: OemFrame): ByteArray
    {
        val addr = Sp1Oem.normalizePumpAddrAscii(frame.pumpAddrAscii)
        require(frame.seqAscii == '1') { "OEM seq must be ASCII '1' per manual" }

        val payloadAscii = buildString {
            append(addr)
            append(frame.seqAscii)
            append(frame.dataBlockAscii)
        }
        val payloadBytes = payloadAscii.toByteArray(Sp1Oem.ASCII)

        // checksum XOR from STX..ETX inclusive
        val bytesWithoutBcc = ByteArray(1 + payloadBytes.size + 1) // STX + payload + ETX
        bytesWithoutBcc[0] = Sp1Oem.STX
        System.arraycopy(payloadBytes, 0, bytesWithoutBcc, 1, payloadBytes.size)
        bytesWithoutBcc[bytesWithoutBcc.lastIndex] = Sp1Oem.ETX

        var bcc: Byte = 0
        for (b in bytesWithoutBcc) bcc = (bcc.toInt() xor (b.toInt() and 0xFF)).toByte()

        // final: STX + payload + ETX + BCC
        return bytesWithoutBcc + byteArrayOf(bcc)
    }

    /**
     * 从连续字节流中切出一帧：STX ... ETX BCC
     * 规则：找到 STX，找到其后的 ETX，再取 ETX 后 1 字节为 BCC。
     */
    fun tryDecodeOne(buffer: ByteArray, startIndex: Int = 0): Pair<OemResponse?, Int>
    {
        var i = startIndex
        while (i < buffer.size && buffer[i] != Sp1Oem.STX) i++
        if (i >= buffer.size) return null to buffer.size

        val stxIndex = i
        var etxIndex = -1
        i = stxIndex + 1
        while (i < buffer.size)
        {
            if (buffer[i] == Sp1Oem.ETX)
            {
                etxIndex = i; break
            }
            i++
        }
        if (etxIndex < 0) return null to stxIndex // 等更多数据

        if (etxIndex + 1 >= buffer.size) return null to stxIndex // 缺 BCC
        val bcc = buffer[etxIndex + 1]

        // 验证 XOR（包含 STX..ETX）
        var calc: Byte = 0
        for (k in stxIndex..etxIndex) calc = (calc.toInt() xor (buffer[k].toInt() and 0xFF)).toByte()
        if (calc != bcc)
        { // 校验失败：跳过当前 STX，继续找下一帧
            return null to (stxIndex + 1)
        }

        val raw = buffer.copyOfRange(stxIndex, etxIndex + 2) // 含 BCC
        val payload = buffer.copyOfRange(stxIndex + 1, etxIndex) // addr + seq + dataBlock

        if (payload.size < 2) return null to (etxIndex + 2) // 至少 addr+seq

        val addr = payload[0].toInt().toChar()
        val seq = payload[1].toInt().toChar()
        val dataBlock = if (payload.size > 2) payload.copyOfRange(2, payload.size).toString(Sp1Oem.ASCII)
        else ""

        return OemResponse(rawFrame = raw, pumpAddrAscii = addr, seqAscii = seq, dataBlockAscii = dataBlock) to (etxIndex + 2)
    }
}