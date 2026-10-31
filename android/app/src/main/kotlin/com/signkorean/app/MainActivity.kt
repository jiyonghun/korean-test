package com.signkorean.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.signkorean.core.DocumentAccess
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    @Inject lateinit var documents: DocumentAccess
    private val vm: SignViewModel by viewModels()
    private val open =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null)
                lifecycleScope.launch {
                    try {
                        val bytes = documents.read(uri.toString())
                        vm.inspectImport(bytes)
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        vm.updateUi { it.copy(notice = "import_error") }
                    }
                }
        }
    private val save =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri
            ->
            if (uri != null)
                lifecycleScope.launch {
                    try {
                        val data = vm.exportProgress()
                        documents.write(uri.toString(), data)
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        vm.updateUi { it.copy(notice = "save_error") }
                    }
                }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SignApp(
                vm,
                {
                    open.launch(
                        arrayOf("application/json", "text/plain", "application/octet-stream")
                    )
                },
                { save.launch(exportFileName(java.time.LocalDate.now())) },
            )
        }
    }

    override fun onStop() {
        vm.stop()
        super.onStop()
    }
}
