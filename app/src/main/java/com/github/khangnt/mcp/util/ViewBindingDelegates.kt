package com.github.khangnt.mcp.util

import android.view.View
import androidx.fragment.app.Fragment
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.viewbinding.ViewBinding
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KProperty

/**
 * View binding for a fragment's view, created on first access after onCreateView and dropped when
 * the view is destroyed, so a fragment on the back stack doesn't hold on to its old views.
 */
fun <T : ViewBinding> Fragment.viewBinding(bind: (View) -> T): ReadOnlyProperty<Fragment, T> =
        FragmentViewBindingDelegate(bind)

private class FragmentViewBindingDelegate<T : ViewBinding>(
        private val bind: (View) -> T
) : ReadOnlyProperty<Fragment, T> {
    private var binding: T? = null

    override fun getValue(thisRef: Fragment, property: KProperty<*>): T {
        binding?.let { return it }

        val newBinding = bind(thisRef.requireView())
        val viewLifecycle = thisRef.viewLifecycleOwner.lifecycle
        // in onDestroyView the view is still there but its lifecycle is already destroyed: don't cache
        if (viewLifecycle.currentState != Lifecycle.State.DESTROYED) {
            binding = newBinding
            viewLifecycle.addObserver(object : DefaultLifecycleObserver {
                override fun onDestroy(owner: LifecycleOwner) {
                    binding = null
                }
            })
        }
        return newBinding
    }
}
