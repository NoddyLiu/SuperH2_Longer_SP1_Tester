package cn.superh2.superh2_longer_sp1_tester.protocol

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Description:OEM 客户端：收发、超时、解析、指令串执行
 * Author: liu_ja
 * Created On: 2026/1/5 13:52
 */
class Sp1OemClient(
    private val transport: ITransport,
    private val pumpAddrAscii: Char,          // '0'..'E'
    private val defaultTimeoutMs: Long = 1500,
                  )
{
    private val addr: Char = Sp1Oem.normalizePumpAddrAscii(pumpAddrAscii)
    // IO互斥锁
    private val ioMutex = Mutex()

    suspend fun open() = withContext(Dispatchers.IO) { transport.open() }
    suspend fun close() = withContext(Dispatchers.IO) { transport.close() }

    /**
     * 发送 OEM dataBlock（ASCII 命令串），等待一帧合法回复
     */
    suspend fun request(dataBlockAscii: String, timeoutMs: Long = defaultTimeoutMs): OemResponse = ioMutex.withLock {
        withContext(Dispatchers.IO) {
            val frame = OemFrame(pumpAddrAscii = addr, seqAscii = '1', dataBlockAscii = dataBlockAscii)
            val bytes = OemCodec.encode(frame)
            transport.write(bytes)
            awaitOneResponse(timeoutMs)
        }
    }

    /**
     * 发送“指令串”并默认追加 R 执行（你也可以自己传入已带 R 的串）
     * 文档：除“报告类指令”外，多数动作需 R 执行。:contentReference[oaicite:6]{index=6}
     */
    suspend fun executeChain(chainAscii: String, autoAppendR: Boolean = true, timeoutMs: Long = defaultTimeoutMs): OemResponse
    {
        val normalized = if (autoAppendR && !chainAscii.endsWith("R")) chainAscii + "R" else chainAscii
        return request(normalized, timeoutMs)
    }

    /**
     * 常用：查询（? 系列 / Q 等），通常不需要 R
     */
    suspend fun query(queryAscii: String, timeoutMs: Long = defaultTimeoutMs): OemResponse = request(queryAscii, timeoutMs)

    /**
     * 查询错误码和状态字
     * 直接从响应帧的 statusByte 获取状态
     */
    suspend fun queryStatusWord(timeoutMs: Long = defaultTimeoutMs): Sp1StatusWord?
    {
        return try
        {
            val resp = request(Sp1Cmd.qErrorAndStatusWord(), timeoutMs)

            // 状态字已经在响应帧中解析好了
            val raw = resp.statusByte
            val isIdle = resp.isIdle
            val errCode = resp.errorCode

            Sp1StatusWord(raw = raw, isIdle = isIdle, errorCode = errCode, error = Sp1ErrorCode.from(errCode))
        }
        catch (e: Exception)
        {
            null
        }
    }

    private suspend fun awaitOneResponse(timeoutMs: Long): OemResponse
    {
        val start = System.currentTimeMillis()
        var buffer = ByteArray(0)
        var cursor = 0

        while (System.currentTimeMillis() - start < timeoutMs)
        {
            val chunk = transport.read(maxLen = 256, timeoutMs = 120)
            if (chunk.isNotEmpty())
            {
                buffer += chunk
                // 尝试从 cursor 开始解一帧
                while (true)
                {
                    val (resp, next) = OemCodec.tryDecodeOne(buffer, cursor)
                    if (resp != null) return resp
                    if (next <= cursor) break
                    cursor = next
                    if (cursor >= buffer.size) break
                }

                // 防止 buffer 无限制增长（保留尾部一些数据）
                if (buffer.size > 4096)
                {
                    buffer = buffer.copyOfRange(buffer.size - 1024, buffer.size)
                    cursor = 0
                }
            }
            else
            {
                delay(10)
            }
        }
        throw RuntimeException("OEM response timeout: ${timeoutMs}ms")
    }
}