package com.example.c001apk.compose.util

import android.widget.ImageView
import coil.load
import coil.network.HttpException
import coil.request.ImageRequest
import com.example.c001apk.compose.BuildConfig
import com.example.c001apk.compose.R
import com.example.c001apk.compose.view.ImageFailureDrawable
import java.net.HttpURLConnection.HTTP_NOT_FOUND

private class ImageBinding(val key: Any, var open: (String) -> Unit) {
    var urlToOpen: String? = null
    var retry: () -> Unit = {}
}

/** Recomposition must not cancel and enqueue an unchanged image request. */
fun ImageView.bindRecoverableImage(
    url: String,
    key: Any,
    onOpen: (String) -> Unit,
    originalUrl: String? = null,
    configure: ImageRequest.Builder.() -> Unit = {},
) {
    val previous = getTag(R.id.image_request_binding) as? ImageBinding
    if (previous?.key == key) {
        previous.open = onOpen
        return
    }
    val binding = ImageBinding(key, onOpen)
    setTag(R.id.image_request_binding, binding)
    binding.retry = {
        binding.urlToOpen = url
        contentDescription = context.getString(R.string.image_loading)
        load(url) {
            configure()
            error(ImageFailureDrawable(context))
            fallback(ImageFailureDrawable(context))
            listener(
                onSuccess = { _, _ -> contentDescription = context.getString(R.string.image_view) },
                onError = { _, result ->
                    val error = result.throwable
                    if (originalUrl != null && (error as? HttpException)?.response?.code == HTTP_NOT_FOUND) {
                        binding.urlToOpen = originalUrl
                        setImageDrawable(null)
                        contentDescription = context.getString(R.string.image_view)
                    } else {
                        binding.urlToOpen = null
                        contentDescription = context.getString(R.string.image_retry_tap)
                    }
                    logImageFailure(error)
                },
            )
        }
    }
    setOnClickListener {
        val urlToOpen = binding.urlToOpen
        if (urlToOpen == null) binding.retry() else binding.open(urlToOpen)
    }
    binding.retry()
}

fun logImageFailure(error: Throwable) {
    if (!BuildConfig.DEBUG) return
    val reason =
        when (error) {
            is HttpException -> "HTTP ${error.response.code}"
            else -> error.javaClass.simpleName
        }
    android.util.Log.d("ImageLoad", "Image request failed: $reason")
}
