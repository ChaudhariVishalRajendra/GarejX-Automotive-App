package com.scet.garagex_application.ui.vehicles

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.scet.garagex_application.data.local.OfflineCache
import com.scet.garagex_application.data.remote.RetrofitClient
import com.scet.garagex_application.data.remote.dto.CreateVehicleRequest
import com.scet.garagex_application.data.remote.dto.UpdateVehicleRemindersRequest
import com.scet.garagex_application.data.remote.dto.VehicleDto
import com.scet.garagex_application.ui.utils.FormValidators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject

data class VehicleUiState(
    val vehicles: List<VehicleDto> = emptyList(),
    val activeVehicleId: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,

    val isAddDialogVisible: Boolean = false,
    val newPlate: String = "",
    val newBrand: String = "",
    val newModel: String = "",
    val newFuelType: String = "PETROL",
    val newYear: String = "2022",
    val newKm: String = "10000",
    val isSubmitting: Boolean = false,
    val formError: String? = null
)

class VehicleViewModel(application: Application) : AndroidViewModel(application) {

    private val apiService = RetrofitClient.getApiService(application.applicationContext)

    private val _uiState = MutableStateFlow(VehicleUiState())
    val uiState: StateFlow<VehicleUiState> = _uiState.asStateFlow()

    init {

        loadVehicles()
    }

    fun loadVehicles() {
        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            try {
                val profileRes = apiService.getProfile()
                val activeId = profileRes.body()?.user?.activeVehicle

                val response = apiService.getVehicles()
                if (response.isSuccessful && response.body() != null) {
                    val vehiclesList = response.body()!!.vehicles
                    OfflineCache.saveVehicles(getApplication(), vehiclesList)
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        vehicles = vehiclesList,
                        activeVehicleId = activeId ?: vehiclesList.lastOrNull()?.getEffectiveId()
                    )
                } else {
                    val cached = OfflineCache.loadVehicles(getApplication())
                    val message = extractErrorMessage(response.errorBody()?.string())
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        vehicles = cached,
                        errorMessage = if (cached.isEmpty()) message else null
                    )
                }
            } catch (e: Exception) {
                val cached = OfflineCache.loadVehicles(getApplication())
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    vehicles = cached,
                    errorMessage = if (cached.isEmpty()) "Network error: Unable to load vehicles." else null
                )
            }
        }
    }

    fun setActiveVehicle(vehicleId: String) {
        viewModelScope.launch {
            try {
                apiService.updateActiveVehicle(
                    com.scet.garagex_application.data.remote.dto.UpdateActiveVehicleRequest(vehicleId)
                )
                _uiState.value = _uiState.value.copy(activeVehicleId = vehicleId)
            } catch (e: Exception) {

            }
        }
    }

    fun updateVehicleReminders(
        vehicleId: String,
        insuranceDate: String?,
        pucDate: String?,
        nextServiceDate: String?,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            try {
                val req = UpdateVehicleRemindersRequest(
                    insuranceExpiryDate = insuranceDate?.takeIf { it.isNotBlank() },
                    pucExpiryDate = pucDate?.takeIf { it.isNotBlank() },
                    nextServiceDate = nextServiceDate?.takeIf { it.isNotBlank() }
                )
                val res = apiService.updateVehicleReminders(vehicleId, req)
                if (res.isSuccessful) {
                    loadVehicles()
                    onDone()
                }
            } catch (_: Exception) {
            }
        }
    }

    fun onPlateChange(v: String) { _uiState.value = _uiState.value.copy(newPlate = v.uppercase(), formError = null) }
    fun onBrandChange(v: String) { _uiState.value = _uiState.value.copy(newBrand = v, formError = null) }
    fun onModelChange(v: String) { _uiState.value = _uiState.value.copy(newModel = v, formError = null) }
    fun onFuelTypeChange(v: String) { _uiState.value = _uiState.value.copy(newFuelType = v) }
    fun onYearChange(v: String) { _uiState.value = _uiState.value.copy(newYear = v.filter { it.isDigit() }.take(4), formError = null) }
    fun onKmChange(v: String) { _uiState.value = _uiState.value.copy(newKm = v.filter { it.isDigit() }.take(7), formError = null) }

    fun openAddDialog() {
        _uiState.value = _uiState.value.copy(
            isAddDialogVisible = true,
            newPlate = "",
            newBrand = "",
            newModel = "",
            newFuelType = "PETROL",
            newYear = "2022",
            newKm = "10000",
            formError = null
        )
    }

    fun closeAddDialog() {
        _uiState.value = _uiState.value.copy(isAddDialogVisible = false, formError = null)
    }

    fun submitNewVehicle() {
        val s = _uiState.value
        val plate = s.newPlate.trim().uppercase()
        val brand = s.newBrand.trim()
        val model = s.newModel.trim()

        if (!FormValidators.isValidIndianPlate(plate)) {
            _uiState.value = s.copy(formError = "Enter a valid Indian registration plate (e.g. MH12AB1234)")
            return
        }
        if (brand.length < 2) {
            _uiState.value = s.copy(formError = "Please enter vehicle brand (at least 2 characters)")
            return
        }
        if (model.isEmpty()) {
            _uiState.value = s.copy(formError = "Please enter vehicle model (e.g. Swift, Creta)")
            return
        }
        if (!FormValidators.isValidYear(s.newYear)) {
            _uiState.value = s.copy(formError = "Enter a valid manufacturing year (1980 or later)")
            return
        }
        val kmInt = s.newKm.trim().toIntOrNull()
        if (kmInt == null || kmInt < 0 || kmInt > 2000000) {
            _uiState.value = s.copy(formError = "Odometer must be between 0 and 20,00,000 km")
            return
        }
        val yearInt = s.newYear.trim().toInt()

        _uiState.value = s.copy(isSubmitting = true, formError = null)

        viewModelScope.launch {
            try {
                val req = CreateVehicleRequest(
                    vehicleNumber = plate,
                    brand = brand,
                    model = model,
                    fuelType = s.newFuelType,
                    manufacturingYear = yearInt,
                    kilometers = kmInt
                )
                val response = apiService.createVehicle(req)
                if (response.isSuccessful && response.body()?.success == true) {

                    closeAddDialog()
                    loadVehicles()
                } else {
                    val errorMsg = extractErrorMessage(response.errorBody()?.string())
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        formError = errorMsg
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSubmitting = false,
                    formError = "Network error: Unable to save vehicle"
                )
            }
        }
    }

    fun deleteVehicle(vehicleId: String) {
        viewModelScope.launch {
            try {
                val response = apiService.deleteVehicle(vehicleId)
                if (response.isSuccessful) {

                    loadVehicles()
                }
            } catch (e: Exception) {

            }
        }
    }

    private fun extractErrorMessage(errorBody: String?): String {
        return try {
            if (!errorBody.isNullOrEmpty()) {
                JSONObject(errorBody).getString("message")
            } else {
                "Operation failed"
            }
        } catch (e: Exception) {
            "An error occurred"
        }
    }
}
