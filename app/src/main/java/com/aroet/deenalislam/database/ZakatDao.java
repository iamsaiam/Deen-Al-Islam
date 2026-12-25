package com.aroet.deenalislam.database;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import java.util.List;

@Dao
public interface ZakatDao {
    @Insert
    long insert(ZakatRecord record);

    @Update
    void update(ZakatRecord record);

    @Delete
    void delete(ZakatRecord record);

    @Query("SELECT * FROM zakat_history ORDER BY timestamp DESC")
    List<ZakatRecord> getAll();

    @Query("SELECT * FROM zakat_history WHERE id = :id LIMIT 1")
    ZakatRecord getById(int id);

    @Query("DELETE FROM zakat_history")
    void deleteAll();
}
