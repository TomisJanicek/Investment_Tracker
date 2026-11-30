package cz.tomasjanicek.investment_tracker.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "assets")
data class AssetEntity(
    @PrimaryKey
    val ticker: String,
    val name: String,
    val category: String = "STOCK",
    /** Nativní měna aktiva (ISO kód). Přidáno ve verzi DB 3. */
    @ColumnInfo(defaultValue = "CZK")
    val currency: String = "CZK",
    /** Burza / broker. Přidáno ve verzi DB 3. */
    val exchange: String? = null,
    /** Volná poznámka. Přidáno ve verzi DB 3. */
    val note: String? = null
)
