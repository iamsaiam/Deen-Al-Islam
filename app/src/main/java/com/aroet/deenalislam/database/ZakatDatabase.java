package com.aroet.deenalislam.database;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {ZakatRecord.class}, version = 2, exportSchema = false)
public abstract class ZakatDatabase extends RoomDatabase {
    private static ZakatDatabase instance;
    public abstract ZakatDao zakatDao();

    public static synchronized ZakatDatabase getInstance(Context context) {
        if (instance == null) {
            instance = Room.databaseBuilder(context.getApplicationContext(),
                    ZakatDatabase.class, "zakat_db")
                    .fallbackToDestructiveMigration()
                    .build();
        }
        return instance;
    }
}
