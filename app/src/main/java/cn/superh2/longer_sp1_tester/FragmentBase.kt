package cn.superh2.longer_sp1_tester

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.viewbinding.ViewBinding
import cn.superh2.longer_sp1_tester.utils.ViewUtils.fullScreen
import cn.superh2.superh2_longer_sp1_tester.R

/**
 * Fragment 父类
 * A simple [Fragment] subclass.
 */
abstract class FragmentBase<VB : ViewBinding>(private val bindingInflater: (LayoutInflater, ViewGroup?, Boolean) -> VB) : Fragment()
{
    protected var mActivity: Activity? = null
    private var _binding: VB? = null
    protected val viewBinding get() = _binding!!

    companion object
    {
        private val TAG = "FragmentBase"
    }

    override fun onAttach(context: Context)
    {
        super.onAttach(context)
        mActivity = context as Activity
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View?
    {
        _binding = bindingInflater.invoke(inflater, container, false)
        return _binding!!.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?)
    {
        super.onViewCreated(view, savedInstanceState)

        fullScreen(mActivity)

        initWidget()
    }

    /**
     * 初始化控件
     */
    protected abstract fun initWidget()

    /**
     * 切换Fragment界面
     * @param newFragment 新Fragment
     * @param newFragmentTag Fragment Tag
     */
    fun replaceFragment(newFragment: Fragment, newFragmentTag: String)
    {
        requireActivity().supportFragmentManager.beginTransaction().replace(R.id.framelayout_container, newFragment, newFragmentTag).commit()
    }

    /**
     * 切换Fragment界面
     * @param newFragment 新Fragment
     * @param newFragmentTag Fragment Tag
     */
    fun replaceFragment(newFragment: Fragment, newFragmentTag: String, bundle: Bundle)
    {
        newFragment.arguments=bundle
        requireActivity().supportFragmentManager.beginTransaction().replace(R.id.framelayout_container, newFragment, newFragmentTag).commit()
    }

    /**
     * 切换Fragment界面
     * @param containerId 容器id
     * @param newFragment 新Fragment
     * @param newFragmentTag Fragment Tag
     */
    fun replaceFragment(containerId: Int, newFragment: Fragment, newFragmentTag: String)
    {
        requireActivity().supportFragmentManager.beginTransaction().replace(containerId, newFragment, newFragmentTag).commit()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
