package cz.tomasjanicek.investment_tracker.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Verze 2 → 3: metadata aktiv (měna, burza, poznámka).
 * Explicitní migrace zachová uživatelova data – destruktivní fallback by je smazal.
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE assets ADD COLUMN currency TEXT NOT NULL DEFAULT 'CZK'")
        db.execSQL("ALTER TABLE assets ADD COLUMN exchange TEXT")
        db.execSQL("ALTER TABLE assets ADD COLUMN note TEXT")
    }
}
