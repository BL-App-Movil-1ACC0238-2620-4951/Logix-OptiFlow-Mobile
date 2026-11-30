package com.logix.optiflow.domain.usecase.searchbooking

import com.logix.optiflow.domain.repository.searchbooking.OpticalStoreRepository
import com.logix.optiflow.domain.repository.searchbooking.PatientRepository
import java.util.UUID
import javax.inject.Inject
import com.logix.optiflow.i18n.tr
import com.logix.optiflow.R

class RateOpticalStoreUseCase @Inject constructor(
    private val opticalStoreRepository: OpticalStoreRepository,
    private val patientRepository: PatientRepository,
) {
    suspend operator fun invoke(opticalStoreId: UUID, score: Int, comment: String?): Result<Double?> {
        val session = patientRepository.getSession()
            ?: return Result.failure(IllegalStateException(tr(R.string.logInToRateTheStore)))
        return opticalStoreRepository.rateOpticalStore(opticalStoreId, session.patientId, score, comment)
    }
}
