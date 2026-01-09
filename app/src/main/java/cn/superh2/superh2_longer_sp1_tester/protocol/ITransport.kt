package cn.superh2.superh2_longer_sp1_tester.protocol

/**
 * Description:传输层接口(（可接任何串口实现）)
 * Author: liu_ja
 * Created On: 2026/1/5 13:50
 */
interface ITransport
{
    val isOpen: Boolean
    fun open()
    fun close()

    /** 写入完整字节 */
    fun write(data: ByteArray)

    /**
     * 读取一些字节（阻塞/非阻塞都行）
     * @return 实际读取到的字节（可能为空）
     */
    fun read(maxLen: Int = 256, timeoutMs: Long = 200): ByteArray
}