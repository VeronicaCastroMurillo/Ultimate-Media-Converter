package com.github.khangnt.mcp.view

import android.content.Context
import androidx.annotation.MainThread
import androidx.coordinatorlayout.widget.CoordinatorLayout
import com.google.android.material.snackbar.Snackbar
import androidx.recyclerview.widget.RecyclerView
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import com.github.khangnt.mcp.R
import com.github.khangnt.mcp.getKnownReasonOf
import com.github.khangnt.mcp.ui.common.Status
import com.github.khangnt.mcp.databinding.ViewRecyclerviewContainerBinding

class RecyclerViewContainer @JvmOverloads constructor(
        context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : CoordinatorLayout(context, attrs, defStyleAttr) {

    lateinit var onRefreshListener: (() -> Boolean)

    var showReloadOnEmpty: Boolean = true
    var loadingText: CharSequence? = null
    var emptyText: CharSequence? = null

    private var idleStatusPending = false
    private val updateIdleStatusRunnable = Runnable {
        if (idleStatusPending) {
            idleStatusPending = false
            setRefreshing(false)
            binding.messageTv.text = emptyText
            binding.reloadButton.visibility = View.VISIBLE
        }
    }

    // <merge> layout: inflate attaches its children directly to this view
    private val binding = ViewRecyclerviewContainerBinding.inflate(LayoutInflater.from(context), this)

    init {
        if (attrs != null) {
            val ta = context.theme.obtainStyledAttributes(attrs, R.styleable.RecyclerViewContainer,
                    defStyleAttr, 0)
            try {
                val rvPaddingVertical = ta.getDimensionPixelOffset(
                        R.styleable.RecyclerViewContainer_rv_paddingVertical, 0)
                val rvPaddingHorizontal = ta.getDimensionPixelOffset(
                        R.styleable.RecyclerViewContainer_rv_paddingHorizontal, 0)
                val rvClipToPadding = ta.getBoolean(
                        R.styleable.RecyclerViewContainer_rv_clipToPadding, false)
                binding.recyclerView.setPadding(rvPaddingHorizontal, rvPaddingVertical, rvPaddingHorizontal,
                        rvPaddingVertical)
                binding.recyclerView.clipToPadding = rvClipToPadding

                showReloadOnEmpty = ta.getBoolean(R.styleable.RecyclerViewContainer_rv_showReloadOnEmpty,
                        true)
                loadingText = ta.getText(R.styleable.RecyclerViewContainer_rv_loadingText)
                emptyText = ta.getText(R.styleable.RecyclerViewContainer_rv_emptyText)
            } finally {
                ta.recycle()
            }
        }
        binding.swipeRefreshLayout.setColorSchemeResources(R.color.red, R.color.green,
                R.color.yellow, R.color.blue)
        binding.swipeRefreshLayout.setOnRefreshListener {
            if (!onRefreshListener.invoke()) setRefreshing(false)
        }
        binding.reloadButton.setOnClickListener {
            if (onRefreshListener.invoke()) setRefreshing(true)
        }
    }

    fun setSwipeRefreshEnabled(enabled: Boolean) {
        binding.swipeRefreshLayout.isEnabled = enabled
    }

    fun getRecyclerView(): RecyclerView = binding.recyclerView

    fun setShowEmptyState(show: Boolean) {
        if (show) {
            binding.emptyStateLayout.visibility = View.VISIBLE
        } else {
            binding.emptyStateLayout.visibility = View.GONE
        }
    }

    fun setStatus(status: Status) {
        idleStatusPending = status == Status.Idle
        when (status) {
            Status.Idle -> {
                postDelayed(updateIdleStatusRunnable, 100)
                if (!showReloadOnEmpty) {
                    binding.reloadButton.visibility = View.GONE
                }
            }
            Status.Loading -> {
                setRefreshing(true)
                binding.messageTv.text = loadingText
                binding.reloadButton.visibility = View.GONE
            }
            is Status.Error -> {
                val errorMessage = getKnownReasonOf(status.throwable, context,
                        "${status.throwable.message}")
                setRefreshing(false)
                binding.messageTv.text = errorMessage
                binding.reloadButton.visibility = View.VISIBLE

                if (!status.handled && binding.emptyStateLayout.visibility == View.GONE) {
                    Snackbar.make(this, errorMessage, Snackbar.LENGTH_LONG).show()
                }
                status.handled = true
            }
        }
    }

    @MainThread
    private fun setRefreshing(refreshing: Boolean) {
        if (binding.swipeRefreshLayout.isRefreshing != refreshing) {
            binding.swipeRefreshLayout.isRefreshing = refreshing
        }
    }

    fun promptRefresh(message: String, onReloadClick: () -> Unit) {
        Snackbar.make(this, message, Snackbar.LENGTH_LONG)
                .setAction(R.string.reload, { onReloadClick() })
                .show()
    }

}