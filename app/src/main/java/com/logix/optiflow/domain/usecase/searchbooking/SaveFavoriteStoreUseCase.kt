package com.logix.optiflow.domain.usecase.searchbooking

import com.logix.optiflow.domain.repository.searchbooking.OpticalStoreRepository
import com.logix.optiflow.domain.repository.searchbooking.PatientRepository
import java.util.UUID
import javax.inject.Inject
import com.logix.optiflow.i18n.tr
import com.logix.optiflow.R

class SaveFavoriteStoreUseCase @Inject constructor(
    private val opticalStoreRepository: OpticalStoreRepository,
    private val patientRepository: PatientRepository,
) {
    suspend operator fun invoke(opticalStoreId: UUID): Result<Unit> {
        val session = patientRepository.getSession()
            ?: return Result.failure(IllegalStateException(tr(R.string.logInToSaveTheStore)))
        return opticalStoreRepository.saveFavoriteStore(opticalStoreId, session.patientId)
    }
}
