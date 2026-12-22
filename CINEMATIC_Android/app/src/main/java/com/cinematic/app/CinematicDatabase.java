package com.cinematic.app;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {VideoRecord.class}, version = 1, exportSchema = false)
public abstract class CinematicDatabase extends RoomDatabase {
    public abstract VideoRecordDao records();
    private static volatile CinematicDatabase INSTANCE;
    public static CinematicDatabase get(Context context) {
        if (INSTANCE == null) synchronized (CinematicDatabase.class) {
            if (INSTANCE == null) INSTANCE = Room.databaseBuilder(context.getApplicationContext(), CinematicDatabase.class, "cinematic_library.db").build();
        }
        return INSTANCE;
    }
}
