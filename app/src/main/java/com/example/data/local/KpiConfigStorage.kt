package com.example.data.local

import android.content.Context
import com.example.domain.KpiConfigRecord
import org.json.JSONArray
import org.json.JSONObject

class KpiConfigStorage(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveConfigs(records: List<KpiConfigRecord>) {
        val arr = JSONArray()
        for (r in records) {
            arr.put(
                JSONObject().apply {
                    put("yyyymm", r.yyyymm)
                    put("maM1", r.maM1)
                    put("tenM1", r.tenM1)
                    put("maM2", r.maM2)
                    put("maM3", r.maM3)
                    put("targetVol", r.targetVol)
                    put("targetDis", r.targetDis)
                    put("w1Vol", r.w1Vol)
                    put("w2Vol", r.w2Vol)
                    put("w3Vol", r.w3Vol)
                    put("w4Vol", r.w4Vol)
                    put("w1Dis", r.w1Dis)
                    put("w2Dis", r.w2Dis)
                    put("w3Dis", r.w3Dis)
                    put("w4Dis", r.w4Dis)
                }
            )
        }
        prefs.edit().putString(KEY_KPI_CONFIG_JSON, arr.toString()).apply()
    }

    fun loadConfigs(): List<KpiConfigRecord> {
        val raw = prefs.getString(KEY_KPI_CONFIG_JSON, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val result = ArrayList<KpiConfigRecord>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                result.add(
                    KpiConfigRecord(
                        yyyymm = obj.optInt("yyyymm", 0),
                        maM1 = obj.optString("maM1", ""),
                        tenM1 = obj.optString("tenM1", ""),
                        maM2 = obj.optString("maM2", ""),
                        maM3 = obj.optString("maM3", ""),
                        targetVol = obj.optInt("targetVol", 0),
                        targetDis = obj.optInt("targetDis", 0),
                        w1Vol = obj.optInt("w1Vol", 0),
                        w2Vol = obj.optInt("w2Vol", 0),
                        w3Vol = obj.optInt("w3Vol", 0),
                        w4Vol = obj.optInt("w4Vol", 0),
                        w1Dis = obj.optInt("w1Dis", 0),
                        w2Dis = obj.optInt("w2Dis", 0),
                        w3Dis = obj.optInt("w3Dis", 0),
                        w4Dis = obj.optInt("w4Dis", 0)
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        private const val PREFS_NAME = "son_sales_kpi_prefs"
        private const val KEY_KPI_CONFIG_JSON = "kpi_config_json"
    }
}
