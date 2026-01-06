package cn.superh2.longer_sp1_tester

import android.os.Process
import android.view.View
import android.view.View.OnClickListener
import cn.superh2.longer_sp1_tester.utils.ViewUtils.exitCurrentLauncher
import cn.superh2.superh2_longer_sp1_tester.R
import cn.superh2.superh2_longer_sp1_tester.databinding.FragmentMainBinding

/**
 *@Description 主界面
 *@Author  Noddy
 *@CreateDate 2023/03/23 11:02
 */
class FragmentMain : FragmentBase<FragmentMainBinding>(FragmentMainBinding::inflate), OnClickListener, View.OnLongClickListener
{
    private val TAG = "FragmentMain"

    companion object
    {
        fun newInstance() = FragmentMain()

        fun getInstance() = this
    }

    override fun initWidget()
    {
        refreshControls()
        controlEvent()
    }

    /**
     * 刷新控件
     */
    private fun refreshControls()
    {

    }

    /**
     * 控件事件
     */
    private fun controlEvent()
    {

    }

    override fun onClick(v: View)
    {
        when (v.id)
        {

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
}

