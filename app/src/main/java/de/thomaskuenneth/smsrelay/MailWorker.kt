package de.thomaskuenneth.smsrelay

import android.content.Context
import android.util.Log
import androidx.annotation.StringRes
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

const val KEY_KIND = "kind"
const val KEY_ADDRESS = "address"
const val KEY_TEXT = "text"
const val KIND_MESSAGE = "message"
const val KIND_CALL = "call"

class MailWorker(
    context: Context, parameters: WorkerParameters, private val mailer: Mailer
) : CoroutineWorker(context, parameters) {

    constructor(context: Context, parameters: WorkerParameters) : this(
        context, parameters, JavaMailMailer
    )

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val address = inputData.getString(KEY_ADDRESS)
        if (address.isNullOrEmpty()) {
            Log.e(TAG, "doWork(): no address")
            return@withContext Result.failure()
        }
        applicationContext.mail(
            mailer = mailer,
            subject = applicationContext.getSubject(
                subjectOf(inputData.getString(KEY_KIND)), address
            ),
            text = inputData.getString(KEY_TEXT).orEmpty(),
            images = emptyList()
        )
    }

    @StringRes
    private fun subjectOf(kind: String?) =
        if (kind == KIND_CALL) R.string.subject_missed_call else R.string.subject_new_message

    companion object {
        val TAG: String = MailWorker::class.java.simpleName
    }
}

class MmsMailWorker(
    context: Context, parameters: WorkerParameters, private val mailer: Mailer
) : CoroutineWorker(context, parameters) {

    constructor(context: Context, parameters: WorkerParameters) : this(
        context, parameters, JavaMailMailer
    )

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        var result: Result = Result.failure()
        applicationContext.getLatestMMS { subject, text, images ->
            result = applicationContext.mail(mailer, subject, text, images)
        }
        result
    }
}

fun Context.mail(
    mailer: Mailer, subject: String, text: String, images: List<Pair<ByteArray, String>>
): ListenableWorker.Result {
    val settings = EncryptedSettingsRepository(this).read()
    if (!settings.isComplete) {
        Log.e(MailWorker.TAG, "mail(): the SMTP settings are incomplete")
        return ListenableWorker.Result.failure()
    }
    return if (mailer.send(settings, subject, text, images)) {
        ListenableWorker.Result.success()
    } else {
        ListenableWorker.Result.retry()
    }
}

fun Context.enqueueMail(kind: String, address: String, text: String) {
    WorkManager.getInstance(this).enqueue(
        OneTimeWorkRequestBuilder<MailWorker>().setInputData(
            workDataOf(KEY_KIND to kind, KEY_ADDRESS to address, KEY_TEXT to text)
        ).setConstraints(whenConnected).setExpedited(
            OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST
        ).setBackoffCriteria(
            BackoffPolicy.EXPONENTIAL, WorkRequest.MIN_BACKOFF_MILLIS, TimeUnit.MILLISECONDS
        ).build()
    )
}

fun Context.enqueueMmsMail() {
    WorkManager.getInstance(this).enqueue(
        OneTimeWorkRequestBuilder<MmsMailWorker>().setConstraints(whenConnected).setInitialDelay(
            WAIT_FOR_THE_MESSAGE, TimeUnit.MILLISECONDS
        ).setBackoffCriteria(
            BackoffPolicy.EXPONENTIAL, WorkRequest.MIN_BACKOFF_MILLIS, TimeUnit.MILLISECONDS
        ).build()
    )
}

private const val WAIT_FOR_THE_MESSAGE = 3000L

private val whenConnected =
    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
