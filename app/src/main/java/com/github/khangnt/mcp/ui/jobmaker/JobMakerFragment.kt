package com.github.khangnt.mcp.ui.jobmaker

import android.annotation.SuppressLint
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.github.khangnt.mcp.R
import com.github.khangnt.mcp.ui.BaseFragment
import com.github.khangnt.mcp.ui.jobmaker.JobMakerViewModel.Companion.STEP_ADVERTISEMENT
import com.github.khangnt.mcp.ui.jobmaker.JobMakerViewModel.Companion.STEP_CHOOSE_COMMAND
import com.github.khangnt.mcp.ui.jobmaker.JobMakerViewModel.Companion.STEP_SELECT_FILES
import com.github.khangnt.mcp.ui.jobmaker.selectfile.SelectedFilesFragment
import com.github.khangnt.mcp.ui.jobmaker.selectformat.ChooseCommandFragment
import com.github.khangnt.mcp.ui.jobmaker.selectoutput.ChooseOutputFragment
import com.github.khangnt.mcp.util.disableInHalfSecond
import com.github.khangnt.mcp.util.getViewModel
import com.github.khangnt.mcp.util.invisible
import com.github.khangnt.mcp.util.visible
import com.github.khangnt.mcp.databinding.FragmentJobMakerBinding
import com.github.khangnt.mcp.util.viewBinding


class JobMakerFragment : BaseFragment() {
    private val binding by viewBinding(FragmentJobMakerBinding::bind)


    /** Get shared view model via host activity **/
    private val jobMakerViewModel by lazy { requireActivity().getViewModel<JobMakerViewModel>() }
    private var nSelectedFiles = 0

    override fun onCreateView(
            inflater: LayoutInflater,
            container: ViewGroup?,
            savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.fragment_job_maker, container, false)

    @SuppressLint("SetTextI18n")
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        var currentStep = checkNotNull(jobMakerViewModel.getCurrentStep().value)
        jobMakerViewModel.getCurrentStep().observe { step ->
            showStep(step, currentStep == step + 1)
            currentStep = step
        }

        jobMakerViewModel.getSelectedFiles().observe {
            nSelectedFiles = it.size
            if (currentStep == STEP_SELECT_FILES || currentStep == STEP_CHOOSE_COMMAND) {
                showNumberSelectedFileTitle()
            }
        }

        jobMakerViewModel.onResetEvent().observe {
            jobMakerViewModel.setCurrentStep(STEP_SELECT_FILES)
            preventButtonClickToFast()
        }

        binding.ivBack.setOnClickListener {
            jobMakerViewModel.setCurrentStep(currentStep - 1)
            preventButtonClickToFast()
        }
        binding.ivNext.setOnClickListener {
            jobMakerViewModel.requestVisible()
            (childFragmentManager.findFragmentById(R.id.fragmentContainer) as? StepFragment)
                    ?.onGoToNextStep()
            preventButtonClickToFast()
        }
        binding.peakArea.setOnClickListener {
            jobMakerViewModel.requestVisible()
        }
    }

    private fun preventButtonClickToFast() {
        if (binding.ivBack.isEnabled) {
            binding.ivBack.disableInHalfSecond()
        }
        binding.ivNext.disableInHalfSecond()
    }

    private fun showNumberSelectedFileTitle() {
        binding.tvTitle.text = resources.getQuantityString(R.plurals.num_selected_file,
                nSelectedFiles, nSelectedFiles)
    }

    @SuppressLint("SetTextI18n")
    private fun showStep(step: Int, reverseAnim: Boolean) {
        binding.stepIndicator.setStep(step)
        when (step) {
            STEP_SELECT_FILES -> {
                binding.ivBack.visible()
                binding.ivBack.alpha = 0.3f
                binding.ivBack.isEnabled = false
            }
            STEP_ADVERTISEMENT -> binding.ivBack.invisible()
            else -> {
                binding.ivBack.visible()
                binding.ivBack.alpha = 1f
                binding.ivBack.isEnabled = true
            }
        }
        val tag = "step-$step"
        when (step) {
            JobMakerViewModel.STEP_SELECT_FILES -> {
                showNumberSelectedFileTitle()
                binding.ivNext.visible()
                showFragment(tag, reverseAnim) { SelectedFilesFragment() }
            }
            JobMakerViewModel.STEP_CHOOSE_COMMAND -> {
                showNumberSelectedFileTitle()
                binding.ivNext.invisible()
                showFragment(tag, reverseAnim) { ChooseCommandFragment() }
            }
            JobMakerViewModel.STEP_CONFIGURE_COMMAND -> {
                binding.tvTitle.text = jobMakerViewModel.getSelectCommand().getTitle(resources)
                binding.ivNext.visible()
                showFragment(tag, reverseAnim) { ConfigureCommandFragment() }
            }
            JobMakerViewModel.STEP_CHOOSE_OUTPUT_FOLDER_AND_REVIEW -> {
                binding.tvTitle.text = getString(R.string.title_configure_output)
                showFragment(tag, reverseAnim) { ChooseOutputFragment() }
            }
            JobMakerViewModel.STEP_ADVERTISEMENT -> {
                binding.tvTitle.text = getString(R.string.title_create_job_success)
                showFragment(tag, reverseAnim) { AdvertiseFragment() }
            }
        }
    }

    private fun showFragment(tag: String, reverseAnim: Boolean, createFragment: () -> Fragment) {
        val showingFragment = childFragmentManager.findFragmentById(R.id.fragmentContainer)
        if (showingFragment?.tag == tag) {
            return
        }
        childFragmentManager.beginTransaction().apply {
            if (reverseAnim) {
                setCustomAnimations(R.anim.slide_in_left, R.anim.slide_out_right)
            } else {
                setCustomAnimations(R.anim.slide_in_right, R.anim.slide_out_left)
            }
            val fragment = childFragmentManager.findFragmentByTag(tag) ?: createFragment()
            if (fragment.isDetached) {
                attach(fragment)
            } else {
                add(R.id.fragmentContainer, fragment, tag)
            }
            if (showingFragment != null) {
                detach(showingFragment)
            }
            commit()
        }
    }

}
