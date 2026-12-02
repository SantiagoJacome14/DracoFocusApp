package co.edu.unab.dracofocusapp.core.common

import kotlinx.coroutines.CancellationException

/**
 * Contenedor estándar de resultados para aislar fallos de red, disco o servicios externos
 * sin propagar excepciones no controladas a la UI.
 */
sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(
        val message: String,
        val cause: Throwable? = null,
    ) : AppResult<Nothing>
}

inline fun <T> AppResult<T>.getOrNull(): T? = when (this) {
    is AppResult.Success -> data
    is AppResult.Error -> null
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(data))
    is AppResult.Error -> this
}

inline fun <T> AppResult<T>.onSuccess(action: (T) -> Unit): AppResult<T> {
    if (this is AppResult.Success) action(data)
    return this
}

inline fun <T> AppResult<T>.onError(action: (AppResult.Error) -> Unit): AppResult<T> {
    if (this is AppResult.Error) action(this)
    return this
}

/**
 * Ejecuta un bloque suspendido capturando cualquier fallo recuperable y respetando
 * [CancellationException] para no romper la cancelación estructurada de corrutinas.
 */
suspend inline fun <T> safeSuspendCall(
    fallbackMessage: String = "Ocurrió un error inesperado",
    crossinline block: suspend () -> T,
): AppResult<T> {
    return try {
        AppResult.Success(block())
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        val detail = t.localizedMessage?.takeIf { it.isNotBlank() } ?: fallbackMessage
        AppResult.Error(message = detail, cause = t)
    }
}
