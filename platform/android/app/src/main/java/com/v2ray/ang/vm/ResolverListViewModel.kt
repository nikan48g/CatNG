package com.v2ray.ang.vm

import android.app.Application
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.v2ray.ang.R
import com.v2ray.ang.core.ResolverList
import com.v2ray.ang.core.ResolverListStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** List of resolver lists for the Resolver sidebar screen. */
class ResolverListViewModel(application: Application) : BaseViewModel(application) {
    companion object {
        val Factory = viewModelFactory {
            initializer { ResolverListViewModel(checkNotNull(this[APPLICATION_KEY])) }
        }
    }

    private val _lists = MutableStateFlow<List<ResolverList>>(emptyList())
    val lists: StateFlow<List<ResolverList>> = _lists.asStateFlow()

    fun reload() {
        _lists.value = ResolverListStore.all()
    }

    fun delete(id: String) {
        if (ResolverListStore.delete(app, id)) {
            toastSuccess(R.string.toast_success)
            reload()
        } else {
            toastError(R.string.toast_failure)
        }
    }
}
