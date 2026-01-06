package cn.superh2.longer_sp1_tester

import android.Manifest
import android.content.Context
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import cn.superh2.incubator.protocol.TtySConfig
import cn.superh2.incubator.protocol.TtySTransport
import cn.superh2.longer_sp1_tester.protocol.Sp1OemClient
import cn.superh2.longer_sp1_tester.protocol.WorkflowRunner
import cn.superh2.longer_sp1_tester.protocol.workflow
import cn.superh2.longer_sp1_tester.utils.LogHelper
import cn.superh2.longer_sp1_tester.utils.ViewUtils
import cn.superh2.superh2_longer_sp1_tester.R
import cn.superh2.superh2_longer_sp1_tester.databinding.ActivityMainBinding
import pub.devrel.easypermissions.EasyPermissions
import java.util.*

class MainActivity : AppCompatActivity()
{
    companion object
    {
        lateinit var mContext: Context

        // 视图绑定类
        lateinit var binding: ActivityMainBinding

        // 注射泵
        lateinit var sp1OemClient:Sp1OemClient
        lateinit var workflowRunner:WorkflowRunner

    }

    override fun onCreate(savedInstanceState: Bundle?)
    {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        mContext = this

        //  动态请求权限
        requestPermission()

        // 注射泵连接
        val transport = TtySTransport(TtySConfig(portName = "ttyS0", baudRate = 38400, parity = 'n', block = false))
        sp1OemClient = Sp1OemClient(transport, pumpAddrAscii = '1')
        sp1OemClient.open()
        workflowRunner = WorkflowRunner(sp1OemClient) { msg -> println(msg) }
        demo()

        supportFragmentManager.beginTransaction().replace(R.id.framelayout_container, FragmentMain.newInstance(), "FragmentMain").commit()
    }

    override fun onResume()
    {
        super.onResume()
    }

    override fun onDestroy()
    {
        super.onDestroy()

        sp1OemClient.close()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean)
    {
        super.onWindowFocusChanged(hasFocus)

        // 任何时候都隐藏navigation bar
        ViewUtils.fullScreen(this)
        ViewUtils.hideSoftKeyboard(this)
    }

    private suspend fun demo()
    {
        val steps = workflow {
            initZ(1)
            valveOut()
            moveAbs(6000)
            executeNow("init + out + abs")   // 自动补 R

            awaitIdle()
            ensureNoError("after moveAbs")

            // 再来一次吸吐
            valveOut()
            pull(300)
            valveIn()
            dispense(300)
            executeNow("aspirate/dispense")

            awaitIdle()
            ensureNoError("after asp/disp")
        }

        // 执行
        workflowRunner.run(steps)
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