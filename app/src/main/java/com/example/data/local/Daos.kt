package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface MasterCustomerDao {
    @Query("SELECT * FROM master_kh ORDER BY ten_m1 ASC, ten_kh ASC")
    fun observeAll(): Flow<List<MasterCustomerEntity>>

    @Query("SELECT COUNT(*) FROM master_kh")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(customers: List<MasterCustomerEntity>)

    @Query("DELETE FROM master_kh")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(customers: List<MasterCustomerEntity>) {
        deleteAll()
        if (customers.isNotEmpty()) {
            insertAll(customers)
        }
    }
}

@Dao
interface SellOutHistoryDao {
    @Query("SELECT * FROM sell_out_history ORDER BY ngay_ban_hang DESC, stt DESC")
    fun observeAll(): Flow<List<SellOutOrderEntity>>

    @Query("SELECT COALESCE(MAX(stt), 0) FROM sell_out_history")
    suspend fun getMaxStt(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(order: SellOutOrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(orders: List<SellOutOrderEntity>)

    @Query("DELETE FROM sell_out_history")
    suspend fun deleteAll()

    @Query("DELETE FROM sell_out_history WHERE stt = :stt")
    suspend fun deleteByStt(stt: Int)

    @Transaction
    suspend fun replaceAll(orders: List<SellOutOrderEntity>) {
        deleteAll()
        if (orders.isNotEmpty()) {
            insertAll(orders)
        }
    }
}
