//import android.util.Log
//import androidx.lifecycle.ViewModel
//import kotlinx.coroutines.flow.MutableStateFlow
//import kotlinx.coroutines.flow.StateFlow
//import kotlinx.coroutines.flow.asStateFlow
//
//class MainViewModel : ViewModel() {
//    private val _hasMediaPermission = MutableStateFlow(false)
//    val hasMediaPermission: StateFlow<Boolean> = _hasMediaPermission.asStateFlow()
//
//    fun updateMediaPermission(hasPermission: Boolean) {
//        _hasMediaPermission.value = hasPermission
//        Log.d("MainViewModel", "Updated media permission state to: $hasPermission")
//    }
//}