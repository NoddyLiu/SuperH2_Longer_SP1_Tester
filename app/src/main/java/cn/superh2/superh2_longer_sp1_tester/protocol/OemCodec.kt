package cn.superh2.superh2_longer_sp1_tester.protocol

import android.util.Log

/**
 * Description: 发送帧
 * 格式:  STX + 地址 + 序号 + 数据 + ETX + BCC
 * Author: liu_ja
 * Created On: 2026/1/5 11:56
 */
data class OemFrame(val pumpAddrAscii: Char, val seqAscii: Char = '1', val dataBlockAscii: String)

/**
 * Description: 接收帧（响应）
 * 格式: STX + 地址 + 状态字 + 数据 + ETX + BCC
 * Author: liu_ja
 * Created On: 2026/1/5 11:58
 */
data class OemResponse(val rawFrame: ByteArray, val pumpAddrAscii: Char, val statusByte: Int, val dataBlockAscii: String)
{
    /** 空闲标志 (bit5 = 1) */
    val isIdle: Boolean get() = ((statusByte shr 5) and 0x01) == 1

    /** 忙碌标志 */
    val isBusy: Boolean get() = !isIdle

    /** 错误码 (bit0-3) */
    val errorCode: Int get() = statusByte and 0x0F

    /** 是否有错误 */
    val hasError: Boolean get() = errorCode != 0

    override fun equals(other: Any?): Boolean
    {
        if (this === other) return true
        if (other !is OemResponse) return false
        return rawFrame.contentEquals(other.rawFrame)
    }

    override fun hashCode(): Int = rawFrame.contentHashCode()

    override fun toString(): String
    {
        return "OemResponse(addr=$pumpAddrAscii, status=0x${statusByte.toString(16)}, data='$dataBlockAscii', isIdle=$isIdle, errCode=$errorCode)"
    }
}

/**
 * Description:帧编码、解码
 * Author: liu_ja
 * Created On: 2026/1/5 13:45
 */
object OemCodec
{
    private const val TAG = "OemCodec"

    /**
     * 编码发送帧
     */
    fun encode(frame: OemFrame): ByteArray
    {
        val addr = Sp1Oem.normalizePumpAddrAscii(frame.pumpAddrAscii)
        require(frame.seqAscii == '1') { "OEM seq must be ASCII '1'" }

        val payloadAscii = buildString {
            append(addr)
            append(frame.seqAscii)
            append(frame.dataBlockAscii)
        }
        val payloadBytes = payloadAscii.toByteArray(Sp1Oem. ASCII)

        val bytesWithoutBcc = ByteArray(1 + payloadBytes.size + 1)
        bytesWithoutBcc[0] = Sp1Oem.STX
        System.arraycopy(payloadBytes, 0, bytesWithoutBcc, 1, payloadBytes.size)
        bytesWithoutBcc[bytesWithoutBcc.lastIndex] = Sp1Oem. ETX

        var bcc:  Byte = 0
        for (b in bytesWithoutBcc) {
            bcc = (bcc. toInt() xor (b. toInt() and 0xFF)).toByte()
        }

        val result = bytesWithoutBcc + byteArrayOf(bcc)
        Log.i(TAG, "encode: ${result.toHexString()}")
        return result
    }

    /**
     * 解析响应帧
     * 响应格式:  STX(1) + 地址(1) + 状态字(1) + 数据(0~N) + ETX(1) + BCC(1)
     * 例如: 02 30 60 31 39 37 33 03 5D
     *       │  │  │  └─────────┘  │  │
     *       │  │  │     数据      │  └─ BCC
     *       │  │  │  "1973"       └─ ETX
     *       │  │  └─ 状态字 0x60
     *       │  └─ 地址 '0'
     *       └─ STX
     */
    fun tryDecodeOne(buffer: ByteArray, startIndex: Int = 0): Pair<OemResponse?, Int>
    {
        var i = startIndex

        // 1. 找 STX
        while (i < buffer. size && buffer[i] != Sp1Oem.STX) i++
        if (i >= buffer.size) return null to buffer.size

        val stxIndex = i

        // 2. 找 ETX
        var etxIndex = -1
        i = stxIndex + 1
        while (i < buffer.size)
        {
            if (buffer[i] == Sp1Oem.ETX)
            {
                etxIndex = i
                break
            }
            i++
        }
        if (etxIndex < 0) return null to stxIndex // 等更多数据

        // 3. 检查 BCC 是否存在
        if (etxIndex + 1 >= buffer.size) return null to stxIndex // 缺 BCC

        val bcc = buffer[etxIndex + 1]

        // 4. 验证 BCC (XOR from STX to ETX inclusive)
        var calc:  Byte = 0
        for (k in stxIndex.. etxIndex) {
            calc = (calc.toInt() xor (buffer[k].toInt() and 0xFF)).toByte()
        }
        if (calc != bcc)
        {
            Log.w(TAG, "BCC mismatch: calculated=0x${String. format("%02X", calc)}, received=0x${String.format("%02X", bcc)}")
            Log.w(TAG, "Frame: ${buffer.copyOfRange(stxIndex, etxIndex + 2).toHexString()}")
            return null to (stxIndex + 1)
        }

        // 5. 提取 payload (STX 和 ETX 之间的内容)
        val payload = buffer.copyOfRange(stxIndex + 1, etxIndex)
        val raw = buffer.copyOfRange(stxIndex, etxIndex + 2)

        Log.d(TAG, "Frame: ${raw.toHexString()}")
        Log.d(TAG, "Payload: ${payload.toHexString()}")

        // 6. 解析 payload:  地址(1) + 状态字(1) + 数据(0~N)
        if (payload.size < 2) {
            Log.w(TAG, "Payload too short: ${payload.size} bytes")
            return null to (etxIndex + 2)
        }

        val addr = payload[0].toInt().toChar()
        val statusByte = payload[1].toInt() and 0xFF

        // 数据从索引 2 开始
        val dataBlock = if (payload.size > 2) {
            String(payload, 2, payload. size - 2, Sp1Oem. ASCII)
        } else {
            ""
        }

        Log.d(TAG, "Decoded: addr='$addr', statusByte=0x${String.format("%02X", statusByte)}, data='$dataBlock'")

        return OemResponse(
            rawFrame = raw,
            pumpAddrAscii = addr,
            statusByte = statusByte,
            dataBlockAscii = dataBlock
                          ) to (etxIndex + 2)
    }

    /**
     * ByteArray 转十六进制字符串
     */
    private fun ByteArray. toHexString(): String =
        joinToString(" ") { String.format("%02X", it) }
}