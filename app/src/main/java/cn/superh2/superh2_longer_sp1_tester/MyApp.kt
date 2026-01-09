package cn.superh2.superh2_longer_sp1_tester

import android.app.Application
import cn.superh2.superh2_longer_sp1_tester.myException.MyCrashHandler

/**
 * Description:
 * Author: liu_ja
 * Created On: 2019/7/17 15:14
 */
class MyApp: Application()
{
    override fun onCreate()
    {
        super.onCreate()
        // 处理非捕获性异常
        var handler = MyCrashHandler()
        Thread.setDefaultUncaughtExceptionHandler(handler)
    }
}