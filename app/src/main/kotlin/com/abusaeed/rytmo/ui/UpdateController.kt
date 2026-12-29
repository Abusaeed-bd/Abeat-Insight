package com.abusaeed.rytmo.ui

import android.content.Context
import android.util.Log
import com.abusaeed.rytmo.data.AppUpdate
import com.abusaeed.rytmo.data.NewVersion
import com.abusaeed.rytmo.data.RefusedException
import com.abusaeed.rytmo.data.Settings
import com.abusaeed.rytmo.data.WrongFileException
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class UpdateProblem { NO_CONNECTION, REFUSED, UNREADABLE, WRONG_FILE, NO_INSTALLER }

data class UpdateState(
    val version: String = "",
    val automatic: Boolean = true,
    val checking: Boolean = false,
    /** Looked for successfully since the app was opened. */
    val checked: Boolean = false,
    val found: NewVersion? = null,
    /** 0 to 100 while the file is on its way. */
    val percent: Int? = null,
    val ready: Boolean = false,
    val problem: UpdateProblem? = null,
    /** GitHub's answer when the problem is [UpdateProblem.REFUSED]. */
    val code: Int = 0,
)

/** Looks for a new version of the app, once a day by itself if that is on, and fetches it when asked. */
class UpdateController(context: Context, private val scope: CoroutineScope) {
    private val source = AppUpdate(context)
    private val settings = Settings(context)
    private val mutable = MutableStateFlow(UpdateState(source.current, settings.updateCheck))
    val state = mutable.asStateFlow()
    private var job: Job? = null

    init {
        val now = System.currentTimeMillis()
        // A version found earlier is looked up again at once, so that it does not vanish for a day.
        val due = now - settings.updateCheckedAt > DAY_MS || settings.updateFound
        if (settings.updateCheck && due) look(quiet = true) else clear()
    }

    fun automatic(on: Boolean) {
        settings.updateCheck = on
        mutable.update { it.copy(automatic = on) }
    }

    /** A failed look that nobody asked for says nothing. */
    fun look(quiet: Boolean = false) {
        if (job?.isActive == true) return
        job = scope.launch {
            mutable.update { it.copy(checking = true, problem = null) }
            try {
                val found = source.check()
                settings.updateCheckedAt = System.currentTimeMillis()
                settings.updateFound = found != null
                if (found == null) clear()
                mutable.update { it.copy(checking = false, checked = true, found = found, ready = it.ready && found == it.found) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("Rytmo", "No answer about updates: ${e.javaClass.simpleName}")
                mutable.update { it.copy(checking = false) }
                if (!quiet) tell(e)
            }
        }
    }

    /** Fetches the file and opens Android's installer; once it is here, only opens the installer. */
    fun update() {
        val version = mutable.value.found ?: return
        if (mutable.value.ready) return install()
        if (job?.isActive == true) return
        job = scope.launch {
            mutable.update { it.copy(percent = 0, problem = null) }
            try {
                source.download(version) { percent -> mutable.update { it.copy(percent = percent) } }
                mutable.update { it.copy(percent = null, ready = true) }
                install()
            } catch (e: CancellationException) {
                throw e
            } catch (e: WrongFileException) {
                mutable.update { it.copy(percent = null, problem = UpdateProblem.WRONG_FILE) }
            } catch (e: IOException) {
                mutable.update { it.copy(percent = null) }
                tell(e)
            }
        }
    }

    private fun tell(e: Exception) {
        val problem = when (e) {
            is RefusedException -> UpdateProblem.REFUSED
            is IOException -> UpdateProblem.NO_CONNECTION
            else -> UpdateProblem.UNREADABLE
        }
        mutable.update { it.copy(problem = problem, code = (e as? RefusedException)?.code ?: 0) }
    }

    /** A file that has been installed is not kept. */
    private fun clear() {
        scope.launch(Dispatchers.IO) { source.clear() }
    }

    private fun install() {
        try {
            source.install()
        } catch (e: Exception) {
            // The file may have been cleared away, or the phone may not allow installing at all.
            Log.w("Rytmo", "The installer did not open: ${e.javaClass.simpleName}")
            mutable.update { it.copy(ready = false, problem = UpdateProblem.NO_INSTALLER) }
        }
    }

    private companion object {
        const val DAY_MS = 24 * 60 * 60 * 1000L
    }
}
