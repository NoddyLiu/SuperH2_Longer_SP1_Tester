package cn.superh2.superh2_longer_sp1_tester

import android.os.Process
import android.view.View
import android.view.View.OnClickListener
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import cn.superh2.superh2_longer_sp1_tester.protocol.Sp1Cmd
import cn.superh2.superh2_longer_sp1_tester.protocol.workflow
import cn.superh2.superh2_longer_sp1_tester.utils.ViewUtils.exitCurrentLauncher
import cn.superh2.superh2_longer_sp1_tester.databinding.FragmentMainBinding
import cn.superh2.superh2_longer_sp1_tester.utils.ViewUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 *@Description 主界面
 *@Author  Noddy
 *@CreateDate 2023/03/23 11:02
 */
class FragmentMain : FragmentBase<FragmentMainBinding>(FragmentMainBinding::inflate), OnClickListener, View.OnLongClickListener
{
    private val TAG = "FragmentMain"
    private val dateFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    companion object
    {
        fun newInstance() = FragmentMain()
        fun getInstance() = this
    }

    override fun initWidget()
    {
        refreshControls()
        controlEvent()
        setupLogCallback()
    }

    /**
     * 设置日志回调
     */
    private fun setupLogCallback()
    {
        // 日志回调
        MainActivity.logCallback = { msg ->
            activity?.runOnUiThread {
                appendLog(msg)
            }
        }

        // 连接状态变化回调
        MainActivity.connectionStateCallback = { connected ->
            activity?.runOnUiThread {
                updateStatus(if (connected) "已连接" else "未连接")
            }
        }
    }

    /**
     * 刷新控件
     */
    private fun refreshControls()
    {
        // 初始状态显示"连接中..."，等待回调更新
        updateStatus("连接中...")
    }

    /**
     * 控件事件
     */
    private fun controlEvent()
    {
        val viewExit: View = mActivity?.findViewById(R.id.view_exit)!!
        viewExit.isEnabled = true
        viewExit.setOnLongClickListener(this)
        (mActivity?.findViewById<Button>(R.id.btn_return)!!).visibility = View.GONE

        val imgLogo: ImageView = mActivity?.findViewById(R.id.img_logo)!!
        imgLogo.setOnLongClickListener(this)
        imgLogo.isEnabled = true

        // 初始化
        viewBinding.btnInit.setOnClickListener(this)
        viewBinding.btnQueryVersion.setOnClickListener(this)

        // 阀门控制
        viewBinding.btnValveIn.setOnClickListener(this)
        viewBinding.btnValveOut.setOnClickListener(this)
        viewBinding.btnValveBypass.setOnClickListener(this)
        viewBinding.btnValveExtra.setOnClickListener(this)

        // 活塞运动
        viewBinding.btnMoveAbs.setOnClickListener(this)
        viewBinding.btnQueryPos.setOnClickListener(this)
        viewBinding.btnPull.setOnClickListener(this)
        viewBinding.btnDispense.setOnClickListener(this)

        // 速度控制
        viewBinding.btnSpeedTable.setOnClickListener(this)
        viewBinding.btnSpeedHz.setOnClickListener(this)
        viewBinding.btnQuerySpeed.setOnClickListener(this)

        // 斜率/回程/微步
        viewBinding.btnSlope.setOnClickListener(this)
        viewBinding.btnBacklash.setOnClickListener(this)
        viewBinding.btnMicrostep.setOnClickListener(this)

        // 原始命令
        viewBinding.btnRawExecute.setOnClickListener(this)
        viewBinding.btnRawQuery.setOnClickListener(this)

        // 执行控制
        viewBinding.btnTerminate.setOnClickListener(this)
        viewBinding.btnPause.setOnClickListener(this)
        viewBinding.btnResume.setOnClickListener(this)
        viewBinding.btnQueryStatus.setOnClickListener(this)
        viewBinding.btnQueryError.setOnClickListener(this)
        viewBinding.btnDemoWorkflow.setOnClickListener(this)
    }

    override fun onClick(v: View)
    {
        ViewUtils.fullScreen(activity)

        // 检查连接状态（终止按钮除外）
        if (v.id != R.id.btn_terminate && !checkConnection())
        {
            return
        }

        when (v.id)
        {
            // ========== 初始化 ==========
            R.id.btn_init -> handleInit()
            R.id.btn_query_version -> executeQuery("查询版本", Sp1Cmd.qVersion())

            // ========== 阀门控制 ==========
            R.id.btn_valve_in -> executeCommand("阀门进", Sp1Cmd.valveIn())
            R.id.btn_valve_out -> executeCommand("阀门出", Sp1Cmd.valveOut())
            R.id.btn_valve_bypass -> executeCommand("阀门旁路", Sp1Cmd.valveBypass())
            R.id.btn_valve_extra -> executeCommand("阀门扩展", Sp1Cmd.valveExtra())

            // ========== 活塞运动 ==========
            R.id.btn_move_abs -> handleMoveAbs()
            R.id.btn_query_pos -> executeQuery("查询位置", Sp1Cmd.qCurrentPos())
            R.id.btn_pull -> handlePull()
            R.id.btn_dispense -> handleDispense()

            // ========== 速度控制 ==========
            R.id.btn_speed_table -> handleSpeedTable()
            R.id.btn_speed_hz -> handleSpeedHz()
            R.id.btn_query_speed -> executeQuery("查询速度", Sp1Cmd.qRunSpeed())

            // ========== 斜率/回程/微步 ==========
            R.id.btn_slope -> handleSlope()
            R.id.btn_backlash -> handleBacklash()
            R.id.btn_microstep -> handleMicrostep()

            // ========== 原始命令 ==========
            R.id.btn_raw_execute -> handleRawExecute()
            R.id.btn_raw_query -> handleRawQuery()

            // ========== 执行控制 ==========
            R.id.btn_terminate -> executeCommand("终止", Sp1Cmd.terminate())
            R.id.btn_pause -> executeCommand("暂停", Sp1Cmd.pause())
            R.id.btn_resume -> executeCommand("恢复", Sp1Cmd.resume())
            R.id.btn_query_status -> queryStatusWord()
            R.id.btn_query_error -> executeQuery("查询错误", Sp1Cmd.qErrorCode())
            R.id.btn_demo_workflow -> runDemoWorkflow()
        }
    }

    override fun onLongClick(v: View): Boolean
    {
        when (v.id)
        {
            // 长按左上角退出程序
            R.id.view_exit ->
            {
                exitCurrentLauncher(activity)
                Process.killProcess(Process.myPid())
            }
        }
        return true
    }

    /**
     * 检查连接状态
     */
    private fun checkConnection(): Boolean
    {
        if (!MainActivity.isConnected)
        {
            showToast("注射泵未连接")
            appendLog("! !! 注射泵未连接，请检查连接")
            return false
        }
        return true
    }

    // ==================== 参数处理方法 ====================
    private fun handleInit()
    {
        val param = viewBinding.etInitParam.text.toString().toIntOrNull() ?: 1
        val initType = viewBinding.spinnerInitType.selectedItemPosition
        val (name, cmd) = when (initType)
        {
            0 -> "初始化Z($param)" to Sp1Cmd.initZ(param)
            1 -> "初始化Y($param)" to Sp1Cmd.initY(param)
            2 -> "初始化W($param)" to Sp1Cmd.initW(param)
            else -> "初始化Z($param)" to Sp1Cmd.initZ(param)
        }
        executeCommand(name, cmd)
    }

    private fun handleMoveAbs()
    {
        val pos = viewBinding.etMoveAbs.text.toString().toIntOrNull()
        if (pos == null || pos !in 0..6150)
        {
            showToast("位置范围:  0-6150")
            return
        }
        executeCommand("移至$pos", Sp1Cmd.moveAbs(pos))
    }

    private fun handlePull()
    {
        val steps = viewBinding.etSteps.text.toString().toIntOrNull()
        if (steps == null || steps !in 0..6000)
        {
            showToast("步数范围: 0-6000")
            return
        }
        executeCommand("抽取$steps", Sp1Cmd.pull(steps))
    }

    private fun handleDispense()
    {
        val steps = viewBinding.etSteps.text.toString().toIntOrNull()
        if (steps == null || steps !in 0..6000)
        {
            showToast("步数范围: 0-6000")
            return
        }
        executeCommand("分配$steps", Sp1Cmd.dispense(steps))
    }

    private fun handleSpeedTable()
    {
        val index = viewBinding.etSpeedTable.text.toString().toIntOrNull()
        if (index == null || index !in 0..40)
        {
            showToast("速度档位范围: 0-40")
            return
        }
        executeCommand("速度档位$index", Sp1Cmd.speedTable(index))
    }

    private fun handleSpeedHz()
    {
        val hz = viewBinding.etSpeedHz.text.toString().toIntOrNull()
        if (hz == null || hz <= 0)
        {
            showToast("请输入有效的Hz值")
            return
        }
        executeCommand("运行速度${hz}Hz", Sp1Cmd.speedRunHz(hz))
    }

    private fun handleSlope()
    {
        val slope = viewBinding.etSlope.text.toString().toIntOrNull()
        if (slope == null || slope !in 1..20)
        {
            showToast("斜率范围:  1-20")
            return
        }
        executeCommand("斜率$slope", Sp1Cmd.slope(slope))
    }

    private fun handleBacklash()
    {
        val backlash = viewBinding.etBacklash.text.toString().toIntOrNull()
        if (backlash == null || backlash !in 0..31)
        {
            showToast("回程范围: 0-31")
            return
        }
        executeCommand("回程$backlash", Sp1Cmd.backlash(backlash))
    }

    private fun handleMicrostep()
    {
        val mode = viewBinding.spinnerMicrostep.selectedItemPosition
        executeCommand("微步模式$mode", Sp1Cmd.microstep(mode))
    }

    private fun handleRawExecute()
    {
        val cmd = viewBinding.etRawCmd.text.toString().trim()
        if (cmd.isEmpty())
        {
            showToast("请输入命令")
            return
        }
        executeCommand("原始命令", cmd)
    }

    private fun handleRawQuery()
    {
        val cmd = viewBinding.etRawCmd.text.toString().trim()
        if (cmd.isEmpty())
        {
            showToast("请输入查询命令")
            return
        }
        executeQuery("原始查询", cmd)
    }

    // ==================== 命令执行方法 ====================

    /**
     * 执行命令（自动追加R）
     */
    private fun executeCommand(name: String, cmdAscii: String)
    {
        appendLog(">>> $name:  $cmdAscii")
        updateStatus("执行中:  $name")
        setControlsEnabled(false)

        CoroutineScope(Dispatchers.Main).launch {
            try
            {
                val response = withContext(Dispatchers.IO) {
                    MainActivity.sp1OemClient.executeChain(cmdAscii)
                }
                appendLog("<<<响应 状态字: 0x${response.statusByte.toString(16).uppercase()}, 数据: '${response.dataBlockAscii}'")
                updateStatus("完成: $name")
            }
            catch (e: Exception)
            {
                appendLog("! !! 错误: ${e.message}")
                updateStatus("错误: $name")
            }
            finally
            {
                setControlsEnabled(true)
            }
        }
    }

    /**
     * 执行查询命令
     */
    private fun executeQuery(name: String, queryAscii: String)
    {
        appendLog(">>> $name:  $queryAscii")
        updateStatus("查询中:  $name")

        CoroutineScope(Dispatchers.Main).launch {
            try
            {
                val response = withContext(Dispatchers.IO) {
                    MainActivity.sp1OemClient.query(queryAscii)
                }

                // 显示完整信息
                appendLog("<<<响应 状态字: 0x${response.statusByte.toString(16).uppercase()}, 数据: '${response.dataBlockAscii}'")
                updateStatus("完成:  $name")

                // 如果是位置查询，更新位置显示
                if (queryAscii == Sp1Cmd.qCurrentPos())
                {
                    updatePosition(response.dataBlockAscii)
                }
            }
            catch (e: Exception)
            {
                appendLog("! !! 错误:  ${e.message}")
                updateStatus("查询错误:  $name")
            }
        }
    }

    /**
     * 查询状态字
     */
    private fun queryStatusWord()
    {
        appendLog(">>> 查询状态字 (Q)")
        updateStatus("查询状态中...")

        CoroutineScope(Dispatchers.Main).launch {
            try
            {
                val response = withContext(Dispatchers.IO) {
                    MainActivity.sp1OemClient.query(Sp1Cmd.qErrorAndStatusWord())
                }

                // 直接从响应帧获取状态信息
                val statusInfo = buildString {
                    append("状态字: 0x${response.statusByte.toString(16).uppercase()}")
                    append(", 空闲: ${response.isIdle}")
                    append(", 错误码: ${response.errorCode}")
                    if (response.dataBlockAscii.isNotEmpty())
                    {
                        append(", 附加数据: '${response.dataBlockAscii}'")
                    }
                }
                appendLog("<<< $statusInfo")

                val displayStatus = when
                {
                    response.hasError -> "错误(${response.errorCode})"
                    response.isBusy -> "忙碌"
                    response.isIdle -> "空闲"
                    else -> "0x${response.statusByte.toString(16)}"
                }
                updateStatus(displayStatus)

            }
            catch (e: Exception)
            {
                appendLog("! !! 错误:  ${e.message}")
                updateStatus("查询错误")
            }
        }
    }

    /**
     * 运行演示工作流
     */
    private fun runDemoWorkflow()
    {
        appendLog(">>> 开始演示工作流")
        updateStatus("演示运行中...")
        setControlsEnabled(false)

        CoroutineScope(Dispatchers.Main).launch {
            try
            {
                val steps = workflow {
                    // 初始化
                    initZ(1)
//                    valveOut()
//                    moveAbs(3000)
//                    executeNow("初始化+阀出+移至3000")
//
//                    awaitIdle()
//                    ensureNoError("moveAbs后检查")

                    // 吸吐测试
                    valveIn()
                    pull(1000)
                    valveOut()
                    dispense(1000)
                    executeNow("吸喷液")

                    awaitIdle()
                    ensureNoError("吸吐后检查")

                    // 回到起始位置
//                    valveOut()
                    moveAbs(0)
                    executeNow("回到起始位置")

                    awaitIdle()
                }

                withContext(Dispatchers.IO) {
                    MainActivity.workflowRunner.run(steps)
                }

                appendLog("<<< 演示工作流完成")
                updateStatus("演示完成")
            }
            catch (e: Exception)
            {
                appendLog("!!!  工作流错误:  ${e.message}")
                updateStatus("演示失败:  ${e.message}")
            }
            finally
            {
                setControlsEnabled(true)
            }
        }
    }

    // ==================== UI更新方法 ====================

    private fun updateStatus(status: String)
    {
        viewBinding.tvStatus.text = "状态: $status"
    }

    private fun updatePosition(position: String)
    {
        viewBinding.tvPosition.text = "位置: $position"
    }

    private fun appendLog(message: String)
    {
        val timestamp = dateFormat.format(Date())
        val currentLog = viewBinding.tvLog.text.toString()
        val newLog = "[$timestamp] $message\n$currentLog"
        val maxLength = 3000
        viewBinding.tvLog.text = if (newLog.length > maxLength)
        {
            newLog.substring(0, maxLength)
        }
        else
        {
            newLog
        }
    }

    private fun showToast(message: String)
    {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    private fun setControlsEnabled(enabled: Boolean)
    {
        // 终止按钮始终可用
        viewBinding.btnTerminate.isEnabled = true

        // 其他主要操作按钮
        viewBinding.btnInit.isEnabled = enabled
        viewBinding.btnMoveAbs.isEnabled = enabled
        viewBinding.btnPull.isEnabled = enabled
        viewBinding.btnDispense.isEnabled = enabled
        viewBinding.btnDemoWorkflow.isEnabled = enabled
        viewBinding.btnPause.isEnabled = enabled
        viewBinding.btnResume.isEnabled = enabled

        // 阀门按钮
        viewBinding.btnValveIn.isEnabled = enabled
        viewBinding.btnValveOut.isEnabled = enabled
        viewBinding.btnValveBypass.isEnabled = enabled
        viewBinding.btnValveExtra.isEnabled = enabled

        // 速度控制
        viewBinding.btnSpeedTable.isEnabled = enabled
        viewBinding.btnSpeedHz.isEnabled = enabled

        // 其他
        viewBinding.btnSlope.isEnabled = enabled
        viewBinding.btnBacklash.isEnabled = enabled
        viewBinding.btnMicrostep.isEnabled = enabled
        viewBinding.btnRawExecute.isEnabled = enabled
    }

    override fun onDestroyView()
    {
        super.onDestroyView()
        // 清除日志回调
        MainActivity.logCallback = null
    }
}

