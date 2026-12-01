package lopez.villanueva.components

import android.content.Context
import androidx.annotation.StringRes
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

object AppSnackbar {
    private val messages = Channel<String>(capacity = Channel.BUFFERED)
    internal val messageFlow = messages.receiveAsFlow()

    fun show(context: Context, @StringRes messageResId: Int, vararg formatArgs: Any) {
        val message = context.getString(messageResId, *formatArgs)
        check(messages.trySend(message).isSuccess) {
            "The global Snackbar message could not be queued."
        }
    }
}
