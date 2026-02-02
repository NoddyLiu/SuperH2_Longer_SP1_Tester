package cn.superh2.superh2_longer_sp1_tester

import android.Manifest
import android.content.Context
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.util.Log
import androidx.lifecycle.lifecycleScope
import cn.superh2.superh2_longer_sp1_tester.protocol.Sp1OemClient
import cn.superh2.superh2_longer_sp1_tester.protocol.WorkflowRunner
import cn.superh2.superh2_longer_sp1_tester.utils.LogHelper
import cn.superh2.superh2_longer_sp1_tester.utils.ViewUtils
import cn.superh2.superh2_longer_sp1_tester.databinding.ActivityMainBinding
import cn.superh2.superh2_longer_sp1_tester.protocol.TtySConfig
import cn.superh2.superh2_longer_sp1_tester.protocol.TtySTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pub.devrel.easypermissions.EasyPermissions

class MainActivity : AppCompatActivity()
{
    private val TAG = "MainActivity"
    companion object
    {
        lateinit var mContext: Context

        // 视图绑定类
        lateinit var binding: ActivityMainBinding

        // 注射泵客户端
        lateinit var sp1OemClient: Sp1OemClient
        // 工作流执行器
        lateinit var workflowRunner: WorkflowRunner

        // 连接状态
        var isConnected = false

        // 日志回调（供Fragment使用）
        var logCallback: ((String) -> Unit)? = null
        // 连接状态变化回调
        var connectionStateCallback: ((Boolean) -> Unit)? = null
    }

    override fun onStart()
    {
        super.onStart()
    }

    override fun onCreate(savedInstanceState: Bundle?)
    {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        mContext = this

        //  动态请求权限
        requestPermission()

        // 初始化注射泵连接
        initPumpConnection()

        // 加载主界面Fragment
        supportFragmentManager.beginTransaction().replace(R.id.framelayout_container, FragmentMain.newInstance(), "FragmentMain").commit()
    }

    override fun onDestroy()
    {
        super.onDestroy()

        // 关闭连接
        lifecycleScope.launch {
            try {
                if (isConnected) {
                    withContext(Dispatchers.IO) {
                        sp1OemClient.close()
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "关闭连接失败: ${e.message}")
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean)
    {
        super.onWindowFocusChanged(hasFocus)

        // 任何时候都隐藏navigation bar
        ViewUtils.fullScreen(this)
        ViewUtils.hideSoftKeyboard(this)
    }

    /**
     * 初始化注射泵连接
     */
    private fun initPumpConnection()
    {
        lifecycleScope.launch {
            try
            {
                // 串口配置
                val transport = TtySTransport(TtySConfig(portName = "ttyS3", baudRate = 9600, parity = 'n', block = false))

                // 创建OEM客户端
                sp1OemClient = Sp1OemClient(transport, pumpAddrAscii = '1')

                // 打开连接
                withContext(Dispatchers.IO) {
                    sp1OemClient.open()
                }

                // 创建工作流执行器，日志输出到logCallback
                workflowRunner = WorkflowRunner(sp1OemClient) { msg ->
                    Log.d(TAG, "Workflow:  $msg")
                    logCallback?.invoke(msg)
                }

                isConnected = true
                Log.i(TAG, "注射泵连接成功")
                logCallback?.invoke("注射泵连接成功")
                // 通知状态变化
                connectionStateCallback?.invoke(true)
            }
            catch (e: Exception)
            {
                isConnected = false
                Log.e(TAG, "注射泵连接失败: ${e.message}")
                logCallback?.invoke("注射泵连接失败: ${e.message}")
                // 通知状态变化
                connectionStateCallback?.invoke(false)
            }
        }
    }

    /**
     * 重新连接注射泵
     */
    fun reconnectPump()
    {
        lifecycleScope.launch {
            try {
                if (isConnected) {
                    withContext(Dispatchers.IO) {
                        sp1OemClient.close()
                    }
                }
                isConnected = false
                connectionStateCallback?.invoke(false)
                logCallback?.invoke("正在重新连接...")

                initPumpConnection()

            } catch (e: Exception) {
                Log.e(TAG, "重新连接失败: ${e.message}")
                logCallback?.invoke("重新连接失败: ${e.message}")
            }
        }
    }

    /**
     * 动态请求权限
     * @author Liu
     */
    private fun requestPermission()
    {
        val permissionsPerms = arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE, Manifest.permission.READ_EXTERNAL_STORAGE)
        if (!EasyPermissions.hasPermissions(this, *permissionsPerms))
        {
            EasyPermissions.requestPermissions(this, getString(R.string.prompt_permission_write_external_storage), 0, *permissionsPerms)
        }
        else
        {
            // 配置日志
            LogHelper.configLog()
            LogHelper.init(this)
        }
    }
}