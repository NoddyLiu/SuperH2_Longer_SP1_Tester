package cn.superh2.superh2_longer_sp1_tester.protocol

import android.util.Log
import android_serialport_api.Device
import android_serialport_api.SerialPort
import cn.superh2.superh2_longer_sp1_tester.protocol.ITransport
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.min

/**
 * ttys配置
 */
data class TtySConfig(
    val portName: String = "ttyS0",   // 例如 ttyS0
    val baudRate: Int = 9600,     // 9600 或 38400
    val dataBits: Int = 8,
    val stopBits: Int = 1,
    val parity: Char = 'n',        // 'n' / 'o' / 'e'，与 Device.parity 一致
    val block: Boolean = false
)

/**
 * Description:串口通信传输层实现
 * Author: liu_ja
 * Created On: 2026/1/5 17:10
 */
class TtySTransport(private val config: TtySConfig) : ITransport
{
    private val TAG = "TtySTransport"

    private var serialPort: SerialPort? = null
    private var input: InputStream? = null
    private var output: OutputStream? = null

    private val running = AtomicBoolean(false)
    private val readerExecutor = Executors.newSingleThreadExecutor()

    /**
     * 读线程把读到的 数据块chunk 投递到队列
     * OEM 解帧是“流式”，所以这里不做帧解析，只做字节搬运
     */
    private val rxQueue = LinkedBlockingQueue<ByteArray>(256)

    /**
     * 串口是否打开
     */
    override val isOpen: Boolean
        get() = running.get()

    /**
     * 打开串口
     */
    override fun open()
    {
        if (running.get()) return

        try
        {
            val dev = Device().apply {
                path = "/dev/${config.portName}"
                speed = config.baudRate
                dataBits = config.dataBits
                stopBits = config.stopBits
                parity = config.parity
                block = config.block
            }
            serialPort = SerialPort(dev)
            input = serialPort!!.inputStream
            output = serialPort!!.outputStream

            running.set(true)
            rxQueue.clear()

            readerExecutor.execute { readLoop() }

            Log.i(TAG, "Opened ${dev.path} @${config.baudRate}")
        }
        catch (e: Exception)
        {
            running.set(false)
            safeCloseInternal()
            Log.e(TAG, "Open failed:  ${e.message}", e)
            throw e
        }
    }

    /**
     * 线程不断读取数据
     */
    private fun readLoop()
    {
        Log. d(TAG, "readLoop started")
        val inS = input
        if (inS == null) {
            Log.e(TAG, "readLoop: input is null!")
            return
        }
        val buf = ByteArray(512)

        try
        {
            while (running.get() && !Thread.currentThread().isInterrupted)
            {
                val available = try
                {
                    inS.available()
                }
                catch (_: Exception)
                {
                    0
                }
                if (available > 0)
                {
                    val len = inS.read(buf, 0, min(available, buf.size))
                    if (len > 0)
                    {
                        val chunk = buf.copyOfRange(0, len)
                        // 队列满时丢最旧数据，避免卡死（调试时宁可丢也不要阻塞）
                        if (!rxQueue.offer(chunk))
                        {
                            rxQueue.poll()
                            rxQueue.offer(chunk)
                        }
                    }
                }
                else
                {
                    Thread.sleep(5)
                }
            }
        }
        catch (e: Exception)
        {
            Log.e(TAG, "readLoop error: ${e.message}")
        }
        finally
        {
            running.set(false)
        }
    }

    /**
     * 关闭串口
     */
    override fun close()
    {
        running.set(false)
        try
        {
            readerExecutor.shutdownNow()
        }
        catch (_: Exception)
        {
        }
        safeCloseInternal()
        rxQueue.clear()
    }

    /**
     * 写入数据
     * @param data 数据
     */
    override fun write(data: ByteArray)
    {
        val out = output ?: throw IllegalStateException("Transport not open")
        synchronized(out) {
            out.write(data)
            out.flush()
            Log.d(TAG, "write: ${data.size} bytes:  ${data.toHexString()}")
        }
    }

    /**
     * 读取数据
     * 在 timeoutMs 内尽量收集最多 maxLen 字节返回
     * - 如果队列里已有数据，会尽快返回（并尽量拼到 maxLen）
     * - 如果没数据，会等到 timeoutMs 或拿到第一段数据
     * @param maxLen 最大数据长度
     * @param timeoutMs 超时
     */
    override fun read(maxLen: Int, timeoutMs: Long): ByteArray
    {
        if (!running.get())
        {
            Log.w(TAG, "read: not running")
            return ByteArray(0)
        }

        val first = rxQueue.poll(timeoutMs, TimeUnit.MILLISECONDS)
        if (first == null) {
            Log. d(TAG, "read: timeout, no data")
            return ByteArray(0)
        }

        if (first.size >= maxLen) {
            Log.d(TAG, "read:  got ${first.size} bytes (truncated to $maxLen)")
            return first.copyOfRange(0, maxLen)
        }

        val merged = ArrayList<Byte>(min(maxLen, first.size + 64))
        merged.addAll(first.toList())

        // 再尽量“快速合并”一些后续 chunk（不再长等，避免卡住流程）
        while (merged.size < maxLen)
        {
            val next = rxQueue.poll(5, TimeUnit.MILLISECONDS) ?: break
            val remain = maxLen - merged.size
            if (next.size <= remain) merged.addAll(next.toList())
            else merged.addAll(next.copyOfRange(0, remain).toList())
        }

        val result = merged.toByteArray()
        Log.d(TAG, "read: returning ${result.size} bytes:  ${result.toHexString()}")
        return result
    }

    private fun safeCloseInternal()
    {
        try
        {
            input?.close()
        }
        catch (_: Exception)
        {
        }
        try
        {
            output?.close()
        }
        catch (_: Exception)
        {
        }
        try
        {
            serialPort?.close()
        }
        catch (_: Exception)
        {
        }
        input = null
        output = null
        serialPort = null
    }

    /**
     * 扩展函数：ByteArray 转 Hex 字符串（调试用）
     */
    private fun ByteArray.toHexString(): String {
        return joinToString(" ") { String.format("%02X", it) }
    }
}