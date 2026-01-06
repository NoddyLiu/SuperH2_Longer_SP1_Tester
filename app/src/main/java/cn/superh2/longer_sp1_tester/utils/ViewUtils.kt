package cn.superh2.longer_sp1_tester.utils

import android.R
import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import cn.superh2.incubator.MainActivity
import cn.superh2.longer_sp1_tester.MainActivity
import kotlin.jvm.java
import kotlin.jvm.javaClass
import kotlin.let
import kotlin.ranges.until

/**
 * @Description 界面工具类
 * @Author liu_ja
 * @CreateDate 2019/3/25 16:37
 */
object ViewUtils
{
    /**
     * 全屏（隐藏NavigationBar）
     */
    fun fullScreen(activity: Activity?)
    {
//        activity!!.window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_LOW_PROFILE or View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION)
//        activity!!.window.setSoftInputMode(
//            WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
//        )
//        activity!!.window.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN)

        activity?.let {
            it.window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_LOW_PROFILE or
                    View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION)
            it.window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
            it.window.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN)
        }
    }

    /**
     * 保持dialog不关闭
     * @param dialog
     */
    fun keepDialogOpen(dialog: AlertDialog)
    {
        try
        {
            val field = dialog.javaClass.superclass.getDeclaredField("mShowing")
            field.isAccessible = true
            field.set(dialog, false)
        }
        catch (e: Exception)
        {
            e.printStackTrace()
        }

    }

    /**
     * 关闭dialog
     * @param dialog
     */
    fun closeDialog(dialog: AlertDialog)
    {
        try
        {
            val field = dialog.javaClass.superclass.getDeclaredField("mShowing")
            field.isAccessible = true
            field.set(dialog, true)
        }
        catch (e: Exception)
        {
            e.printStackTrace()
        }
    }

    /**
     * 改变弹出框字体大小
     * @param dialog
     */
    fun changeAlertdialogTextSize(dialog: AlertDialog)
    {
        val btn_positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
        val btn_negative = dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
        val btn_neutral = dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
        try
        {
            val textView = dialog.findViewById(R.id.message) as TextView
            textView.textSize = 45f
        }
        catch (e: Exception)
        {
            e.printStackTrace()
        }

        try
        {
            btn_negative.textSize = 50f
            btn_neutral.textSize = 50f
            btn_positive.textSize = 50f
        }
        catch (e: Exception)
        {

        }
    }

    /**
     * 退出当前Launcher，但不会删除默认的Launcher
     * @param context
     */
    fun exitCurrentLauncher(context: Context?)
    {
        val pm = context!!.packageManager
        val mockUpComponent = ComponentName(MainActivity::class.java!!.getPackage().name, MainActivity::class.java!!.name)
        pm.setComponentEnabledSetting(mockUpComponent, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)

        val startMain = Intent(Intent.ACTION_MAIN)
        startMain.addCategory(Intent.CATEGORY_HOME)
        startMain.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        context!!.startActivity(startMain)

        pm.setComponentEnabledSetting(mockUpComponent, PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, PackageManager.DONT_KILL_APP)
    }

    /***
     * 设置布局下的所有控件是否可以点击
     * @param viewGroup 父布局
     * @param clickable 是否可以点击
     */
    fun setSubControlsClickable(viewGroup: ViewGroup, clickable: Boolean)
    {
        for (i in 0 until viewGroup.childCount)
        {
            val v = viewGroup.getChildAt(i)
            if (v is ViewGroup)
            {
                if (v is ListView)
                {
                    v.setClickable(clickable)
                    v.setEnabled(clickable)
                }
                else setSubControlsClickable(v, clickable)
            }
            else if (v is Button) v.isEnabled = clickable
            else if (v is EditText) v.isEnabled = clickable
        }
    }

    /** 隐藏软键盘
     * @param mActivity 当前Activity
     */
    fun hideSoftKeyboard(mActivity: Activity?)
    {
        val view = mActivity!!.currentFocus
        if (view != null)
        {
            val imm = mActivity.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.hideSoftInputFromWindow(view?.windowToken, 0)
        }
    }
}