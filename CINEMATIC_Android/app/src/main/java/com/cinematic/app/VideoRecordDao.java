package com.cinematic.app;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

@Dao public interface VideoRecordDao {
    @Query("SELECT * FROM video_records WHERE videoKey = :key LIMIT 1") VideoRecord get(String key);
    @Insert(onConflict = OnConflictStrategy.REPLACE) void put(VideoRecord record);
    @Query("SELECT * FROM video_records ORDER BY updatedAt DESC") java.util.List<VideoRecord> all();
    @Query("DELETE FROM video_records WHERE videoKey = :key") void delete(String key);
}
