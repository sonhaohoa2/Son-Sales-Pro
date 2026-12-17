package com.example.domain

import com.example.data.local.MasterCustomerEntity
import com.example.data.local.SellOutOrderEntity
import java.util.Locale

enum class UserRole(val levelLabel: String, val badgeLabel: String) {
    ADMIN("Admin tối cao", "ADMIN"),
    M3("Quản lý cấp M3", "M3"),
    M2("Quản lý cấp M2", "M2"),
    M1("NV bán hàng (M1)", "M1")
}

data class UserAuthRecord(
    val username: String,
    val password: String,
    val displayName: String = "",
    val roleHint: String = "",
    val updatedAt: String = ""
)

data class AuthAccountInfo(
    val username: String,
    val displayName: String,
    val role: UserRole
)

data class AuthSession(
    val username: String,
    val displayName: String,
    val role: UserRole,
    val isUsingDefaultPassword: Boolean,
    val rememberMe: Boolean
) {
    val canSwitchRep: Boolean get() = role != UserRole.M1
}

data class PasswordValidationResult(
    val hasMinLength: Boolean,
    val hasUppercase: Boolean,
    val hasLowercase: Boolean,
    val hasDigit: Boolean,
    val hasSpecialChar: Boolean
) {
    val isValid: Boolean
        get() = hasMinLength && hasUppercase && hasLowercase && hasDigit && hasSpecialChar
}

object PasswordValidator {
    const val MIN_LENGTH = 8

    fun validate(password: String): PasswordValidationResult {
        return PasswordValidationResult(
            hasMinLength = password.length >= MIN_LENGTH,
            hasUppercase = password.any { it.isLetter() && it.isUpperCase() },
            hasLowercase = password.any { it.isLetter() && it.isLowerCase() },
            hasDigit = password.any { it.isDigit() },
            hasSpecialChar = password.any { !it.isLetterOrDigit() && !it.isWhitespace() }
        )
    }
}

object AuthDefaults {
    const val SUPREME_ADMIN_CODE = "ABISF00084"
    const val SUPREME_ADMIN_NAME = "HOÀNG VĂN SƠN"
    const val DEFAULT_PASSWORD = "1!zxcvbnml"

    fun normalizeCode(raw: String): String {
        return raw.trim().replace(Regex("\\s+"), "").uppercase(Locale.US)
    }

    fun isAbisfCode(code: String): Boolean {
        val norm = normalizeCode(code)
        return norm.startsWith("ABISF") && norm.length > 5
    }
}

object AuthScopeHelper {

    fun buildAccountDirectory(
        customers: List<MasterCustomerEntity>,
        orders: List<SellOutOrderEntity>,
        remoteAuthRecords: List<UserAuthRecord> = emptyList()
    ): Map<String, AuthAccountInfo> {
        val m3Names = mutableMapOf<String, String>()
        val m2Names = mutableMapOf<String, String>()
        val m1Names = mutableMapOf<String, String>()

        fun recordName(target: MutableMap<String, String>, rawCode: String, rawName: String) {
            val code = AuthDefaults.normalizeCode(rawCode)
            if (!AuthDefaults.isAbisfCode(code)) return
            val cleanName = rawName.trim()
            if (cleanName.isNotEmpty() || !target.containsKey(code)) {
                if (cleanName.isNotEmpty()) {
                    target[code] = cleanName
                } else if (!target.containsKey(code)) {
                    target[code] = ""
                }
            }
        }

        for (c in customers) {
            recordName(m3Names, c.maM3, c.tenM3)
            recordName(m2Names, c.maM2, c.tenM2)
            recordName(m1Names, c.maM1, c.tenM1)
        }
        for (o in orders) {
            recordName(m3Names, o.maM3, o.tenM3)
            recordName(m2Names, o.maM2, o.tenM2)
            recordName(m1Names, o.maM1, o.tenM1.ifBlank { o.nvBanHang })
        }
        for (rec in remoteAuthRecords) {
            val code = AuthDefaults.normalizeCode(rec.username)
            if (!AuthDefaults.isAbisfCode(code)) continue
            when (rec.roleHint.trim().uppercase(Locale.US)) {
                "M3" -> recordName(m3Names, code, rec.displayName)
                "M2" -> recordName(m2Names, code, rec.displayName)
                "M1" -> recordName(m1Names, code, rec.displayName)
                else -> {
                    if (!m3Names.containsKey(code) && !m2Names.containsKey(code) && !m1Names.containsKey(code)) {
                        recordName(m1Names, code, rec.displayName)
                    }
                }
            }
        }

        val allCodes = (m3Names.keys + m2Names.keys + m1Names.keys + AuthDefaults.SUPREME_ADMIN_CODE)
            .toSet()

        val result = LinkedHashMap<String, AuthAccountInfo>(allCodes.size)
        for (code in allCodes) {
            val role = when {
                code == AuthDefaults.SUPREME_ADMIN_CODE -> UserRole.ADMIN
                code in m3Names -> UserRole.M3
                code in m2Names -> UserRole.M2
                else -> UserRole.M1
            }
            val displayName = when (role) {
                UserRole.ADMIN -> m2Names[code]?.ifBlank { null }
                    ?: m3Names[code]?.ifBlank { null }
                    ?: m1Names[code]?.ifBlank { null }
                    ?: AuthDefaults.SUPREME_ADMIN_NAME
                UserRole.M3 -> m3Names[code]?.ifBlank { null } ?: code
                UserRole.M2 -> m2Names[code]?.ifBlank { null } ?: code
                UserRole.M1 -> m1Names[code]?.ifBlank { null } ?: code
            }
            result[code] = AuthAccountInfo(
                username = code,
                displayName = displayName,
                role = role
            )
        }
        return result
    }

    fun filterCustomersForSession(
        customers: List<MasterCustomerEntity>,
        session: AuthSession
    ): List<MasterCustomerEntity> {
        val code = AuthDefaults.normalizeCode(session.username)
        val display = session.displayName.trim()
        return when (session.role) {
            UserRole.ADMIN -> customers
            UserRole.M3 -> customers.filter { AuthDefaults.normalizeCode(it.maM3) == code }
            UserRole.M2 -> customers.filter {
                AuthDefaults.normalizeCode(it.maM2) == code ||
                    AuthDefaults.normalizeCode(it.maM1) == code
            }
            UserRole.M1 -> customers.filter { c ->
                val rowM1 = AuthDefaults.normalizeCode(c.maM1)
                rowM1 == code || (rowM1.isEmpty() && display.isNotEmpty() && c.tenM1.equals(display, ignoreCase = true))
            }
        }
    }

    fun filterOrdersForSession(
        orders: List<SellOutOrderEntity>,
        session: AuthSession
    ): List<SellOutOrderEntity> {
        val code = AuthDefaults.normalizeCode(session.username)
        val display = session.displayName.trim()
        return when (session.role) {
            UserRole.ADMIN -> orders
            UserRole.M3 -> orders.filter { AuthDefaults.normalizeCode(it.maM3) == code }
            UserRole.M2 -> orders.filter {
                AuthDefaults.normalizeCode(it.maM2) == code ||
                    AuthDefaults.normalizeCode(it.maM1) == code
            }
            UserRole.M1 -> orders.filter { o ->
                val rowM1 = AuthDefaults.normalizeCode(o.maM1)
                rowM1 == code ||
                    (rowM1.isEmpty() && display.isNotEmpty() &&
                        (o.tenM1.equals(display, ignoreCase = true) || o.nvBanHang.equals(display, ignoreCase = true)))
            }
        }
    }
}
