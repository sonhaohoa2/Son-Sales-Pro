package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.domain.AuthDefaults
import com.example.domain.UserAuthRecord
import org.json.JSONArray
import org.json.JSONObject

class AuthStorage(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getPasswordForUser(username: String): String {
        val norm = AuthDefaults.normalizeCode(username)
        val map = loadPasswordMap()
        return map[norm]?.takeIf { it.isNotEmpty() } ?: AuthDefaults.DEFAULT_PASSWORD
    }

    fun savePasswordForUser(username: String, password: String) {
        val norm = AuthDefaults.normalizeCode(username)
        if (norm.isEmpty()) return
        val map = loadPasswordMap().toMutableMap()
        if (password == AuthDefaults.DEFAULT_PASSWORD) {
            map.remove(norm)
        } else {
            map[norm] = password
        }
        persistPasswordMap(map)
        if (getRememberedUsername() == norm && isRememberMeEnabled()) {
            prefs.edit().putString(KEY_REMEMBERED_PASSWORD, password).apply()
        }
    }

    fun getRemoteRecords(): List<UserAuthRecord> {
        val raw = prefs.getString(KEY_REMOTE_RECORDS_JSON, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val u = AuthDefaults.normalizeCode(obj.optString("username", ""))
                    if (u.isEmpty()) continue
                    add(
                        UserAuthRecord(
                            username = u,
                            password = obj.optString("password", ""),
                            displayName = obj.optString("displayName", ""),
                            roleHint = obj.optString("roleHint", ""),
                            updatedAt = obj.optString("updatedAt", "")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun mergeRemoteRecords(records: List<UserAuthRecord>) {
        if (records.isEmpty()) return
        val map = loadPasswordMap().toMutableMap()
        val arr = JSONArray()
        for (rec in records) {
            val u = AuthDefaults.normalizeCode(rec.username)
            if (u.isEmpty()) continue
            val pwd = rec.password
            if (pwd.isNotEmpty() && pwd != AuthDefaults.DEFAULT_PASSWORD) {
                map[u] = pwd
            } else if (pwd == AuthDefaults.DEFAULT_PASSWORD) {
                map.remove(u)
            }
            arr.put(
                JSONObject().apply {
                    put("username", u)
                    put("password", pwd)
                    put("displayName", rec.displayName)
                    put("roleHint", rec.roleHint)
                    put("updatedAt", rec.updatedAt)
                }
            )
        }
        persistPasswordMap(map)
        prefs.edit().putString(KEY_REMOTE_RECORDS_JSON, arr.toString()).apply()
    }

    fun saveLoginSession(username: String, password: String, rememberMe: Boolean) {
        val norm = AuthDefaults.normalizeCode(username)
        val editor = prefs.edit()
        if (rememberMe) {
            editor.putBoolean(KEY_REMEMBER_ME, true)
            editor.putString(KEY_REMEMBERED_USERNAME, norm)
            editor.putString(KEY_REMEMBERED_PASSWORD, password)
            editor.putString(KEY_AUTO_LOGIN_USERNAME, norm)
        } else {
            editor.putBoolean(KEY_REMEMBER_ME, false)
            editor.remove(KEY_REMEMBERED_USERNAME)
            editor.remove(KEY_REMEMBERED_PASSWORD)
            editor.remove(KEY_AUTO_LOGIN_USERNAME)
        }
        editor.apply()
    }

    fun clearSessionOnLogout() {
        val editor = prefs.edit()
        editor.remove(KEY_AUTO_LOGIN_USERNAME)
        if (!isRememberMeEnabled()) {
            editor.remove(KEY_REMEMBERED_USERNAME)
            editor.remove(KEY_REMEMBERED_PASSWORD)
        }
        editor.apply()
    }

    fun getAutoLoginUsername(): String? {
        if (!isRememberMeEnabled()) return null
        val user = prefs.getString(KEY_AUTO_LOGIN_USERNAME, null).orEmpty()
        return user.takeIf { it.isNotBlank() }?.let { AuthDefaults.normalizeCode(it) }
    }

    fun isRememberMeEnabled(): Boolean = prefs.getBoolean(KEY_REMEMBER_ME, false)

    fun getRememberedUsername(): String =
        prefs.getString(KEY_REMEMBERED_USERNAME, "").orEmpty()

    fun getRememberedPassword(): String =
        prefs.getString(KEY_REMEMBERED_PASSWORD, "").orEmpty()

    private fun loadPasswordMap(): Map<String, String> {
        val raw = prefs.getString(KEY_PASSWORD_MAP_JSON, null) ?: return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val result = LinkedHashMap<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optString(k, "")
                if (v.isNotEmpty()) {
                    result[AuthDefaults.normalizeCode(k)] = v
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun persistPasswordMap(map: Map<String, String>) {
        val obj = JSONObject()
        for ((k, v) in map) {
            obj.put(k, v)
        }
        prefs.edit().putString(KEY_PASSWORD_MAP_JSON, obj.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "son_sales_pro_auth"
        private const val KEY_PASSWORD_MAP_JSON = "password_map_json"
        private const val KEY_REMOTE_RECORDS_JSON = "remote_auth_records_json"
        private const val KEY_REMEMBER_ME = "remember_me"
        private const val KEY_REMEMBERED_USERNAME = "remembered_username"
        private const val KEY_REMEMBERED_PASSWORD = "remembered_password"
        private const val KEY_AUTO_LOGIN_USERNAME = "auto_login_username"
    }
}
