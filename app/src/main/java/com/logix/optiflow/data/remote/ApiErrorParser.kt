package com.logix.optiflow.data.remote

import com.logix.optiflow.data.remote.dto.ApiErrorDto
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.IOException
import retrofit2.HttpException
import com.logix.optiflow.i18n.tr
import com.logix.optiflow.R

/**
 * El backend responde los errores en inglés; aquí se pasan al español. Los mensajes que el paciente
 * ve en los flujos principales tienen su propio texto y el resto se explica según el código HTTP.
 */
private val knownMessages =
    mapOf(
        "The credentials are invalid." to tr(R.string.incorrectEmailOrPassword),
        "A patient with this email is already registered." to tr(R.string.anAccountWithThisEmailAlreadyExists),
        "The selected time slot is no longer available." to tr(R.string.thatTimeIsNoLongerAvailableChoose),
        "The optical store is not available." to tr(R.string.theStoreIsNotAvailableRightNow),
        "This patient has already rated this optical store." to tr(R.string.youAlreadyRatedThisStore),
        "This email is already registered as staff." to tr(R.string.thatEmailBelongsToAStaffAccount),
        "Email address is invalid." to tr(R.string.theEmailIsNotValid),
        "A cancelled appointment cannot be registered." to tr(R.string.theAppointmentWasCancelledItCannotBe),
        "The patient must be examined before generating a prescription." to tr(R.string.firstRecordThePatientSExam),
        "A closed clinical record cannot be modified." to tr(R.string.theClinicalRecordIsAlreadyClosed),
        "The clinical record has no optical prescription yet." to tr(R.string.thePatientDoesNotHaveAPrescription),
        "Only a draft quotation can be modified." to tr(R.string.onlyADraftQuotationCanBeChanged),
        "A percentage discount cannot exceed 100." to tr(R.string.theDiscountCannotExceed100),
        "The discount cannot exceed the quotation subtotal." to tr(R.string.theDiscountCannotBeGreaterThanThe),
        "A rejection reason is required." to tr(R.string.writeTheRejectionReason),
        "Only an approved quotation can generate a sale." to tr(R.string.thePatientMustApproveTheQuotationFirst),
        "This quotation already has a sale." to tr(R.string.thisQuotationAlreadyHasASale),
        "A payment was already recorded for this sale." to tr(R.string.thisSaleAlreadyHasARecordedPayment),
        "Only a paid sale can be closed." to tr(R.string.firstRecordTheSalePayment),
        "The payment gateway is not available. Try again later." to tr(R.string.onlinePaymentIsNotAvailableRightNow),
        "The payment gateway is not available." to tr(R.string.onlinePaymentIsNotAvailableRightNow),
        "All lenses must be completed before quality control." to tr(R.string.firstMarkAllLensesAsMade),
        "Lenses can only be completed while the work order is in the workshop." to tr(R.string.lensesAreMarkedWhenTheOrderIs),
        "A finished work order can no longer be reassigned." to tr(R.string.theOrderIsAlreadyFinishedItCannot),
        "Only a pending or in-workshop work order can be sent to a laboratory." to tr(R.string.onlyAPendingOrInWorkshopOrder),
        "A delivered work order cannot be delayed." to tr(R.string.theOrderWasAlreadyDelivered),
        "A delivered work order cannot change its status." to tr(R.string.theOrderWasAlreadyDelivered),
        "A delay reason is required." to tr(R.string.enterTheReasonForTheDelay),
        "A frame model with this SKU already exists." to tr(R.string.aFrameWithThatSkuAlreadyExists),
        "Frame model was not found." to tr(R.string.thereIsNoFrameWithThatSku),
        "This optical store has no inventory." to tr(R.string.yourStoreDoesNotHaveInventoryYet),
        "Supplier was not found." to tr(R.string.theSupplierNoLongerExistsChooseAnother),
        "Price must be greater than zero." to tr(R.string.thePriceMustBeGreaterThanZero),
        "Price is too high." to tr(R.string.thePriceIsTooHigh),
        "Minimum stock cannot be negative." to tr(R.string.theMinimumStockCannotBeNegative),
        "Moved quantity must be greater than zero." to tr(R.string.theQuantityMustBeGreaterThanZero),
        "You cannot deactivate your own account." to tr(R.string.youCannotDeactivateYourOwnAccount),
        "A staff member with this email is already registered." to tr(R.string.thereIsAlreadyAStaffMemberWith),
        "This email is already registered as a patient." to tr(R.string.thatEmailAlreadyBelongsToAPatient),
        "Staff members cannot have the PATIENT role." to tr(R.string.staffMembersCannotHaveThePatientRole),
        "Time slots cannot overlap." to tr(R.string.thereAreAlreadyOpenTimeSlotsInThat),
        "Time slot end must be after its start." to tr(R.string.theEndTimeMustBeLaterThanThe),
        "The start date must not be after the end date." to tr(R.string.theStartDateCannotBeAfterThe),
        "The payment gateway is not configured." to tr(R.string.onlinePaymentIsNotAvailableRightNow),
        "The token has expired." to tr(R.string.yourSessionExpiredLogInAgain),
        "The token is invalid." to tr(R.string.yourSessionIsNotValidLogIn),
        "Authentication is required." to tr(R.string.logInToContinue),
    )

private val errorAdapter =
    Moshi.Builder().add(KotlinJsonAdapterFactory()).build().adapter(ApiErrorDto::class.java)

private fun messageForStatus(code: Int): String =
    when (code) {
        400 -> tr(R.string.checkTheDataYouEntered)
        401 -> tr(R.string.logInToContinue)
        403 -> tr(R.string.youDoNotHavePermissionToDo)
        404 -> tr(R.string.weCouldNotFindWhatYouAre)
        409 -> tr(R.string.theActionCouldNotBeCompletedBecause)
        in 500..599 -> tr(R.string.theServerHadAProblemTryAgain)
        else -> tr(R.string.theRequestCouldNotBeCompletedCode, code)
    }

fun Throwable.toUserMessage(): String {
    if (this is HttpException) {
        val body = response()?.errorBody()?.string()
        val apiMessage =
            body?.takeIf { it.isNotBlank() }?.let {
                runCatching { errorAdapter.fromJson(it) }.getOrNull()?.message
            }
        return apiMessage?.let { knownMessages[it.trim()] } ?: messageForStatus(code())
    }
    val raw = message.orEmpty()
    if (raw.contains("10.0.2.2", ignoreCase = true)) {
        return tr(R.string.couldNotConnectToTheServerIf) +
            tr(R.string.otherwiseInAndroidStudioChooseBuildVariants)
    }
    if (this is IOException) {
        // Sin internet la operación no llega al servidor (US20, escenario 2).
        return tr(R.string.noInternetConnectionThisActionNeedsA)
    }
    return raw.ifBlank { tr(R.string.unexpectedErrorTryAgain) }
}
