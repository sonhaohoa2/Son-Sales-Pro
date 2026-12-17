package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.domain.AuthDefaults
import com.example.domain.AuthSession
import com.example.domain.PasswordValidator
import com.example.ui.theme.AbGraphite
import com.example.ui.theme.AbThemeColors
import com.example.ui.theme.TABULAR_NUMS_FEATURE
import kotlinx.coroutines.launch

@Composable
fun AccountDialog(
    session: AuthSession,
    onChangePassword: suspend (currentPassword: String, newPassword: String) -> Result<String>,
    onResetPasswordToDefault: suspend () -> Result<String>,
    onLogout: () -> Unit,
    onDismiss: () -> Unit
) {
    val kpi = AbThemeColors.kpi
    val scope = rememberCoroutineScope()

    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    var showCurrentPwd by remember { mutableStateOf(false) }
    var showNewPwd by remember { mutableStateOf(false) }
    var showConfirmPwd by remember { mutableStateOf(false) }

    var isBusy by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    val validation = remember(newPassword) { PasswordValidator.validate(newPassword) }
    val passwordsMatch = newPassword.isNotEmpty() && newPassword == confirmPassword
    val canSubmitPasswordChange =
        !isBusy && currentPassword.isNotEmpty() && validation.isValid && passwordsMatch

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { if (!isBusy) showResetConfirmDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Icon(
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = "Xác nhận đặt lại mật khẩu",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = "Bạn có chắc chắn muốn đặt lại mật khẩu về mặc định ${AuthDefaults.DEFAULT_PASSWORD} không?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        isBusy = true
                        statusMessage = null
                        isError = false
                        scope.launch {
                            val result = onResetPasswordToDefault()
                            isBusy = false
                            showResetConfirmDialog = false
                            result.onSuccess { msg ->
                                currentPassword = ""
                                newPassword = ""
                                confirmPassword = ""
                                statusMessage = msg
                                isError = false
                            }.onFailure { err ->
                                statusMessage = err.message ?: "Không thể đặt lại mật khẩu."
                                isError = true
                            }
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_reset_password_button")
                ) {
                    Text("Xác nhận đặt lại", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetConfirmDialog = false },
                    enabled = !isBusy
                ) {
                    Text("Hủy")
                }
            }
        )
    }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Tài khoản & Bảo mật",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Signed-in Profile Header Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = kpi.headerBg,
                    border = BorderStroke(1.dp, kpi.goldAccent.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = kpi.goldAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = session.displayName,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = kpi.headerTitle
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = AbGraphite,
                                border = BorderStroke(1.dp, kpi.goldAccent)
                            ) {
                                Text(
                                    text = session.role.badgeLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = kpi.goldAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = "Mã TK: ${session.username} • ${session.role.levelLabel}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFeatureSettings = TABULAR_NUMS_FEATURE
                            ),
                            color = kpi.headerSubtitle
                        )
                        if (session.isUsingDefaultPassword) {
                            Text(
                                text = "Đang dùng mật khẩu mặc định (${AuthDefaults.DEFAULT_PASSWORD}). Khuyến nghị đổi mật khẩu mới.",
                                style = MaterialTheme.typography.labelSmall,
                                color = kpi.goldAccent
                            )
                        }
                    }
                }

                // Change Password Section
                Text(
                    text = "Đổi mật khẩu cá nhân",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = {
                        currentPassword = it
                        statusMessage = null
                    },
                    label = { Text("Mật khẩu hiện tại") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { showCurrentPwd = !showCurrentPwd }) {
                            Icon(
                                imageVector = if (showCurrentPwd) {
                                    Icons.Default.VisibilityOff
                                } else {
                                    Icons.Default.Visibility
                                },
                                contentDescription = if (showCurrentPwd) "Ẩn mật khẩu" else "Hiện mật khẩu"
                            )
                        }
                    },
                    visualTransformation = if (showCurrentPwd) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_pwd_current_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = newPassword,
                    onValueChange = {
                        newPassword = it
                        statusMessage = null
                    },
                    label = { Text("Mật khẩu mới") },
                    leadingIcon = { Icon(Icons.Default.Password, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { showNewPwd = !showNewPwd }) {
                            Icon(
                                imageVector = if (showNewPwd) {
                                    Icons.Default.VisibilityOff
                                } else {
                                    Icons.Default.Visibility
                                },
                                contentDescription = if (showNewPwd) "Ẩn mật khẩu" else "Hiện mật khẩu"
                            )
                        }
                    },
                    visualTransformation = if (showNewPwd) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_pwd_new_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                        statusMessage = null
                    },
                    label = { Text("Nhập lại mật khẩu mới") },
                    leadingIcon = { Icon(Icons.Default.Password, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { showConfirmPwd = !showConfirmPwd }) {
                            Icon(
                                imageVector = if (showConfirmPwd) {
                                    Icons.Default.VisibilityOff
                                } else {
                                    Icons.Default.Visibility
                                },
                                contentDescription = if (showConfirmPwd) "Ẩn mật khẩu" else "Hiện mật khẩu"
                            )
                        }
                    },
                    visualTransformation = if (showConfirmPwd) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    enabled = !isBusy,
                    isError = confirmPassword.isNotEmpty() && !passwordsMatch,
                    supportingText = if (confirmPassword.isNotEmpty() && !passwordsMatch) {
                        { Text("Mật khẩu xác nhận chưa khớp.") }
                    } else {
                        null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_pwd_confirm_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                // Explicit 5-rule live password checklist
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Yêu cầu độ mạnh mật khẩu mới:",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        PasswordRuleCheckRow("Tối thiểu 8 ký tự", validation.hasMinLength)
                        PasswordRuleCheckRow("Ít nhất 1 chữ HOA (A-Z)", validation.hasUppercase)
                        PasswordRuleCheckRow("Ít nhất 1 chữ thường (a-z)", validation.hasLowercase)
                        PasswordRuleCheckRow("Ít nhất 1 chữ số (0-9)", validation.hasDigit)
                        PasswordRuleCheckRow("Ít nhất 1 ký tự đặc biệt (!@#$...)", validation.hasSpecialChar)
                    }
                }

                if (statusMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isError) {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.1f)
                        } else {
                            kpi.goldTint
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isError) {
                                MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                            } else {
                                kpi.goldAccent.copy(alpha = 0.6f)
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusMessage!!,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isError) MaterialTheme.colorScheme.error else kpi.standardCase,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        isBusy = true
                        statusMessage = null
                        isError = false
                        scope.launch {
                            val res = onChangePassword(currentPassword, newPassword)
                            isBusy = false
                            res.onSuccess { msg ->
                                currentPassword = ""
                                newPassword = ""
                                confirmPassword = ""
                                statusMessage = msg
                                isError = false
                            }.onFailure { err ->
                                statusMessage = err.message ?: "Không thể đổi mật khẩu."
                                isError = true
                            }
                        }
                    },
                    enabled = canSubmitPasswordChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("save_new_password_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Lưu mật khẩu mới", fontWeight = FontWeight.Bold)
                }

                // Logout Button
                OutlinedButton(
                    onClick = onLogout,
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("logout_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Đăng xuất", fontWeight = FontWeight.SemiBold)
                }

                // Visually Isolated Reset Password Section (far from Save button to prevent misclicks)
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.05f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Khôi phục mật khẩu mặc định",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "Khu vực tách biệt để tránh thao tác nhầm. Sẽ yêu cầu xác nhận trước khi đưa về ${AuthDefaults.DEFAULT_PASSWORD}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { showResetConfirmDialog = true },
                            enabled = !isBusy && !session.isUsingDefaultPassword,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reset_password_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reset password", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy
            ) {
                Text("Đóng")
            }
        }
    )
}

@Composable
private fun PasswordRuleCheckRow(
    label: String,
    satisfied: Boolean
) {
    val color = if (satisfied) {
        AbThemeColors.kpi.disOnePlus
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = if (satisfied) {
                Icons.Default.CheckCircle
            } else {
                Icons.Default.RadioButtonUnchecked
            },
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (satisfied) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = color
        )
    }
}
