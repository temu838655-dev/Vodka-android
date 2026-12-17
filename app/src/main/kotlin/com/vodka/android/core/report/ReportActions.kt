package com.vodka.android.core.report

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.vodka.android.R
import com.vodka.android.core.model.DeviceReport

@Stable
class ReportActions(
    val save: () -> Unit,
    val share: () -> Unit,
)

@Composable
fun rememberReportActions(report: DeviceReport?): ReportActions {
    val context = LocalContext.current
    val currentReport by rememberUpdatedState(report)

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val target = currentReport
        if (uri != null && target != null) {
            try {
                ReportIo.write(context, uri, ReportJson.encode(target))
                AppLog.i("Report", "Đã lưu báo cáo JSON")
                Toast.makeText(context, R.string.report_saved, Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                AppLog.e("Report", "Lưu báo cáo thất bại: ${e.message}")
                Toast.makeText(context, R.string.report_save_failed, Toast.LENGTH_LONG).show()
            }
        }
    }

    return remember(launcher, context) {
        ReportActions(
            save = {
                currentReport?.let { launcher.launch(ReportJson.fileName(it.generatedAtEpochMs)) }
            },
            share = {
                currentReport?.let {
                    ReportIo.share(
                        context = context,
                        chooserTitle = context.getString(R.string.report_share_chooser),
                        subject = context.getString(R.string.report_share_subject),
                        text = ReportJson.encode(it),
                    )
                    AppLog.i("Report", "Đã mở hộp thoại chia sẻ báo cáo")
                }
            },
        )
    }
}
