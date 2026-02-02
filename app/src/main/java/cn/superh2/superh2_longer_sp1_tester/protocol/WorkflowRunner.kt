package cn.superh2.superh2_longer_sp1_tester.protocol

import kotlinx.coroutines.delay

/**
 * Description:工作流执行器
 * Author: liu_ja
 * Created On: 2026/1/6 10:55
 */
class WorkflowRunner(private val client: Sp1OemClient, private val log: (String) -> Unit = {})
{
    suspend fun run(steps: List<Step>)
    {
        for (s in steps)
        {
            when (s)
            {
                is Step.Send ->
                {
                    log("SEND ${s.note}: ${s.chainAscii}")
                    client.executeChain(s.chainAscii)
                }

                is Step.Sleep ->
                {
                    log("SLEEP ${s.note}: ${s.ms}ms")
                    delay(s.ms)
                }

                is Step.AwaitIdle ->
                {
                    val start = System.currentTimeMillis()
                    while (System.currentTimeMillis() - start < s.timeoutMs)
                    {
                        val st = client.queryStatusWord()
                        if (st?.isIdle == true) break // 设备空闲才退出
                        delay(s.pollMs) // 否则继续轮询
                    }
                }

                is Step.EnsureNoError ->
                {
                    val st = client.queryStatusWord() ?: error("Q parse failed")
                    if (st.errorCode != 0)
                    {
                        error("Pump error=${st.errorCode} raw=${st.raw} (${s.note})")
                    }
                }
            }
        }
    }
}

/**
 * 步骤
 */
sealed class Step
{
    data class Send(val chainAscii: String, val note: String = "") : Step()
    data class Sleep(val ms: Long, val note: String = "") : Step()
    data class AwaitIdle(val timeoutMs: Long = 8000, val pollMs: Long = 80) : Step()
    data class EnsureNoError(val note: String = "") : Step()
}

@DslMarker
annotation class Sp1WorkflowDsl

/**
 * 工作流构建
 */
@Sp1WorkflowDsl
class WorkflowBuilder
{
    private val steps = mutableListOf<Step>()
    private val cmdBuf = StringBuilder()

    /** —— 命令拼接区：这些函数只往 cmdBuf 里追加 ASCII 片段 —— */
    private fun add(part: String)
    {
        cmdBuf.append(part)
    }

    fun raw(ascii: String) = add(Sp1Cmd.raw(ascii))

    fun initZ(p: Int) = add(Sp1Cmd.initZ(p))
    fun initY(p: Int) = add(Sp1Cmd.initY(p))
    fun initW(p: Int) = add(Sp1Cmd.initW(p))

    fun valveIn() = add(Sp1Cmd.valveIn())
    fun valveOut() = add(Sp1Cmd.valveOut())
    fun valveBypass() = add(Sp1Cmd.valveBypass())
    fun valveExtra() = add(Sp1Cmd.valveExtra())

    fun moveAbs(steps: Int) = add(Sp1Cmd.moveAbs(steps))
    fun pull(steps: Int) = add(Sp1Cmd.pull(steps))
    fun dispense(steps: Int) = add(Sp1Cmd.dispense(steps))

    fun speedStartHz(hz: Int) = add(Sp1Cmd.speedStartHz(hz))
    fun speedRunHz(hz: Int) = add(Sp1Cmd.speedRunHz(hz))
    fun speedStopHz(hz: Int) = add(Sp1Cmd.speedStopHz(hz))
    fun slope(n: Int) = add(Sp1Cmd.slope(n))
    fun backlash(n: Int) = add(Sp1Cmd.backlash(n))
    fun microstep(n: Int) = add(Sp1Cmd.microstep(n))

    fun loopBegin() = add(Sp1Cmd.loopBegin())
    fun loop(times: Int) = add(Sp1Cmd.loop(times))
    fun delayCmd(n: Int) = add(Sp1Cmd.delay(n))
    fun hold(n: Int) = add(Sp1Cmd.hold(n))

    fun pauseCmd() = add(Sp1Cmd.pause())
    fun resumeCmd() = add(Sp1Cmd.resume())
    fun terminateCmd() = add(Sp1Cmd.terminate())

    fun eepromSave(slot: Int) = add(Sp1Cmd.eepromSave(slot))
    fun eepromExec(slot: Int) = add(Sp1Cmd.eepromExec(slot))

    /**
     * 将当前 cmdBuf 作为一条“发送步骤”加入流程，并清空 cmdBuf。
     * @param autoAppendR 是否自动在末尾追加 R（执行）
     */
    fun executeNow(note: String = "", autoAppendR: Boolean = true)
    {
        if (cmdBuf.isEmpty()) return
        val chain = if (autoAppendR && !cmdBuf.endsWith("R")) cmdBuf.toString() + "R" else cmdBuf.toString()
        steps += Step.Send(chain, note)
        cmdBuf.clear()
    }

    /** —— 流程控制区：直接加入 steps —— */

    fun sleep(ms: Long, note: String = "")
    {
        // 发送前若还有未 flush 的命令，建议先执行
        steps += Step.Sleep(ms, note)
    }

    fun awaitIdle(timeoutMs: Long = 8000, pollMs: Long = 80)
    {
        steps += Step.AwaitIdle(timeoutMs, pollMs)
    }

    fun ensureNoError(note: String = "")
    {
        steps += Step.EnsureNoError(note)
    }

    internal fun build(): List<Step>
    {
        // 如果用户忘了 executeNow()，这里可以选择自动 flush（我默认不自动，避免误发）
        return steps.toList()
    }
}

fun workflow(block: WorkflowBuilder.() -> Unit): List<Step> = WorkflowBuilder().apply(block).build()