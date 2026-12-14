package com.github.khangnt.mcp.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.transition.Fade
import androidx.transition.Slide
import androidx.transition.TransitionManager
import androidx.transition.TransitionSet
import androidx.core.graphics.drawable.DrawableCompat
import android.view.Gravity
import android.view.View
import android.widget.ScrollView
import com.github.khangnt.mcp.*
import com.github.khangnt.mcp.util.*
import de.psdev.licensesdialog.LicensesDialog
import com.github.khangnt.mcp.databinding.ActivityAboutBinding

class AboutActivity : BaseActivity() {
    private val binding by lazy { ActivityAboutBinding.inflate(layoutInflater) }


    companion object {
        fun launch(context: Context) {
            context.startActivity(Intent(context, AboutActivity::class.java))
        }

        private const val KEY_CURRENT_TAB = "AboutActivity.currentTab"
        private const val KEY_CARD_FEEDBACK_VISIBILITY = "AboutActivity.cardFbVisibility"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)

        val device = DeviceInfo(this)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val scrollRange by lazy {
            // decrease scrim visible height (-1/4)
            binding.collapsingToolbar.scrimVisibleHeightTrigger =
                    binding.collapsingToolbar.scrimVisibleHeightTrigger * 3 / 4
            binding.appBarLayout.totalScrollRange
        }

        binding.appBarLayout.addOnOffsetChangedListener { _, offset ->
            if (scrollRange + offset == 0) {
                binding.toolbar.navigationIcon?.let { DrawableCompat.setTint(it, Color.WHITE) }
            } else if (offset == 0) {
                binding.toolbar.navigationIcon?.let { DrawableCompat.setTint(it, Color.BLACK) }
            }
        }

        binding.tvAppVersion.text = getString(R.string.app_version_format, BuildConfig.VERSION_NAME)

        binding.changelog.setOnClickListener{
            viewChangelog(this)
        }

        binding.rateUs.setOnClickListener {
            openPlayStore(this, PLAY_STORE_PACKAGE)
        }

        binding.forkOnGithub.setOnClickListener {
            openUrl(this, GITHUB_REPO, getString(R.string.open_github))
        }

        binding.licenses.setOnClickListener {
            LicensesDialog.Builder(this)
                    .setNotices(R.raw.licenses)
                    .build()
                    .show()
        }

        binding.privacyPolicy.setOnClickListener {
            openUrl(this, PRIVACY_POLICY_URL, getString(R.string.privacy_policy))
        }

        binding.contact.setOnClickListener {
            sendEmail(this)
        }

        binding.translate.setOnClickListener {
            openUrl(this, TRANSLATE_PAGE, getString(R.string.open_translate_page))
        }

        binding.bugReport.setOnClickListener {
            // copy device info to clipboard
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("Device Info", device.toMarkdown())
            clipboard.setPrimaryClip(clip)
            toast(getString(R.string.prompt_device_info_copied))

            openUrl(this, GITHUB_NEW_ISSUE_URL, getString(R.string.open_github_issues))
        }

        binding.emailFeedback.setOnClickListener {
            toggleFeedbackCard()
        }

        binding.btnSendFb.setOnClickListener {
            toggleFeedbackCard()

            val feedBackType = when (binding.tabLayout.selectedTabPosition) {
                0 -> getString(R.string.feature_request)
                1 -> getString(R.string.bug_report)
                2 -> getString(R.string.question)
                else -> null
            }

            sendEmail(
                    this,
                    "$feedBackType from ${device.getModel()} Android ${device.getAndroidVersion()}",
                    "${binding.edFeedbackDetails.text}\n\n\n\n$device"
            )
        }

        binding.edFeedbackDetails.setOnFocusChangeListener { _, focused ->
            if (focused) {
                binding.scrollView.post({ binding.scrollView.fullScroll(ScrollView.FOCUS_DOWN) })
            }
        }

    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun toggleFeedbackCard() {
        val transition = TransitionSet()
        transition.addTransition(Fade())
        transition.addTransition(Slide(Gravity.START))
        TransitionManager.beginDelayedTransition(binding.transitionsContainer, transition)

        if (binding.cardFeedback.visibility == View.GONE) {
            binding.cardFeedback.visibility = View.VISIBLE
            binding.scrollView.post({ binding.scrollView.fullScroll(ScrollView.FOCUS_DOWN) })
        } else {
            binding.cardFeedback.visibility = View.GONE
        }
    }

    public override fun onSaveInstanceState(savedInstanceState: Bundle) {
        super.onSaveInstanceState(savedInstanceState)
        savedInstanceState.putInt(KEY_CURRENT_TAB, binding.tabLayout.selectedTabPosition)
        savedInstanceState.putInt(KEY_CARD_FEEDBACK_VISIBILITY, binding.cardFeedback.visibility)
    }

    public override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        val currentTab = savedInstanceState.getInt(KEY_CURRENT_TAB)
        binding.tabLayout.getTabAt(currentTab)?.select()
        binding.cardFeedback.visibility = savedInstanceState.getInt(KEY_CARD_FEEDBACK_VISIBILITY)
    }

}