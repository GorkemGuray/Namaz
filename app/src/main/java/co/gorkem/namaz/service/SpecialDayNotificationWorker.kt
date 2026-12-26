package co.gorkem.namaz.service

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import co.gorkem.namaz.data.local.datastore.UserPreferencesRepository
import co.gorkem.namaz.domain.model.SpecialDayType
import co.gorkem.namaz.domain.usecase.GetSpecialDayUseCase
import co.gorkem.namaz.util.DateTimeUtils
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.time.LocalDate

@HiltWorker
class SpecialDayNotificationWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val getSpecialDayUseCase: GetSpecialDayUseCase,
    private val preferencesRepository: UserPreferencesRepository
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        if (!preferencesRepository.preferences.first().notificationsEnabled) {
            return Result.success()
        }

        val scheduledDate = inputData.getString("date")?.let { raw ->
            try {
                LocalDate.parse(raw, DateTimeUtils.DATE_FORMATTER)
            } catch (_: Exception) {
                LocalDate.now()
            }
        } ?: LocalDate.now()

        val scheduledType = inputData.getString("special_day_type")?.let { name ->
            try {
                SpecialDayType.valueOf(name)
            } catch (_: Exception) {
                null
            }
        }

        val specialDay = getSpecialDayUseCase(scheduledDate) ?: return Result.success()
        if (scheduledType != null && specialDay.type != scheduledType) {
            return Result.success()
        }

        val title = applicationContext.getString(specialDay.titleRes)
        val message = applicationContext.getString(specialDay.messageRes)

        NotificationHelper.showSpecialDayNotification(
            context = applicationContext,
            title = title,
            message = message,
            notificationId = 9999
        )

        return Result.success()
    }
}
