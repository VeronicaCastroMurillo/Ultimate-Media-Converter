package com.github.khangnt.mcp.ui.jobmanager

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import android.view.Menu
import android.view.MenuItem
import android.view.View
import com.github.khangnt.mcp.R
import com.github.khangnt.mcp.SingletonInstances
import com.github.khangnt.mcp.annotation.JobStatus
import com.github.khangnt.mcp.ui.BaseActivity
import com.github.khangnt.mcp.util.toast
import com.github.khangnt.mcp.worker.makeWorkingPaths
import io.reactivex.Observable
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.Disposable
import io.reactivex.schedulers.Schedulers
import com.github.khangnt.mcp.databinding.ActivityJobLogsBinding
import timber.log.Timber


private const val EXTRA_JOB_ID = "JobLogsActivity:jobId"
private const val EXTRA_JOB_TITLE = "JobLogsActivity:jobTitle"

class JobLogsActivity : BaseActivity() {
    private val binding by lazy { ActivityJobLogsBinding.inflate(layoutInflater) }


    companion object {
        fun launch(context: Context, jobId: Long, jobTitle: String) {
            context.startActivity(Intent(context, JobLogsActivity::class.java)
                    .putExtra(EXTRA_JOB_ID, jobId)
                    .putExtra(EXTRA_JOB_TITLE, jobTitle))
        }
    }

    private var jobId: Long = -1
    private var jobTitle: String? = null
    private var disposable: Disposable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setHomeButtonEnabled(true)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowTitleEnabled(false)
        title = ""

        val jobIdExtra = intent.getLongExtra(EXTRA_JOB_ID, -1)
        val jobTitleExtra = intent.getStringExtra(EXTRA_JOB_TITLE) ?: ""
        setJobInfo(jobIdExtra, jobTitleExtra)

        binding.swipeRefreshLayout.setOnRefreshListener(this::reload)
        binding.tvJobTitle.setOnClickListener { switchJob() }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        val inflater = menuInflater
        inflater.inflate(R.menu.activity_job_logs_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_reload -> {
                reload()
                true
            }
            else -> {
                super.onOptionsItemSelected(item)
            }
        }
    }

    private fun setRefreshing(isRefreshing: Boolean) {
        binding.swipeRefreshLayout.post { binding.swipeRefreshLayout.isRefreshing = isRefreshing }
    }

    private fun setJobInfo(jobId: Long, jobTitle: String) {
        check(jobId > -1 && jobTitle.isNotEmpty(), { "Invalid job: $jobId - $jobTitle" })

        this.jobId = jobId
        this.jobTitle = jobTitle
        binding.tvJobTitle.text = jobTitle
        reload()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun reload() {
        setRefreshing(true)

        disposable?.dispose() // cancel previous loading if it still not finish
        disposable = Observable
                .fromCallable {
                    val workingPaths = makeWorkingPaths(this)
                    val logFile = workingPaths.getLogFileOfJob(jobId)
                    return@fromCallable logFile.readText()
                }
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .doFinally { setRefreshing(false) }
                .subscribe({ text ->
                    binding.tvLogs.clearFocus()
                    binding.tvLogs.text = text
                    binding.tvErrorMessage.visibility = View.GONE
                }, { error ->
                    Timber.d(error, "Error when load log of job $jobId")
                    binding.tvLogs.text = null
                    binding.tvErrorMessage.text = error.message
                    binding.tvErrorMessage.visibility = View.VISIBLE
                })
                .disposeOnDestroyed()
    }

    private fun switchJob() {
        binding.tvJobTitle.isEnabled = false // prevent use click when loading job list

        val selected = arrayOf(0)
        SingletonInstances.getJobRepository()
                .getJobsByStatus(JobStatus.RUNNING, JobStatus.COMPLETED, JobStatus.FAILED)
                .observeOn(AndroidSchedulers.mainThread())
                .doFinally { binding.tvJobTitle.isEnabled = true }
                .subscribe ({ jobList ->
                    val selectOptions = Array(jobList.size, { index -> jobList[index].title})
                    selected[0] = jobList.indexOfFirst { it.id == jobId }

                    AlertDialog.Builder(this)
                            .setSingleChoiceItems(selectOptions, selected[0], { _, which ->
                                selected[0] = which
                            })
                            .setTitle(getString(R.string.switch_job_dialog_title))
                            .setPositiveButton(R.string.action_ok, { _, _ ->
                                setJobInfo(jobList[selected[0]].id, selectOptions[selected[0]])
                            })
                            .setNegativeButton(R.string.action_cancel, null)
                            .show()
                }, { error ->
                    Timber.d(error)
                    toast(error.message)
                })
                .disposeOnPaused()
    }
}
