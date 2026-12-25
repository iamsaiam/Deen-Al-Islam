package com.aroet.deenalislam;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import com.readystatesoftware.sqliteasset.SQLiteAssetHelper;
import java.util.Calendar;

public class DatabaseHelper extends SQLiteAssetHelper {

    private static final String DATABASE_NAME = "quran.db";
    private static final int DATABASE_VERSION = 6;
    private static final Object DATABASE_OPEN_LOCK = new Object();

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
        // SQLiteAssetHelper upgrades the bundled database when this version changes.
    }

    @Override
    public SQLiteDatabase getReadableDatabase() {
        synchronized (DATABASE_OPEN_LOCK) {
            return super.getReadableDatabase();
        }
    }

    @Override
    public SQLiteDatabase getWritableDatabase() {
        synchronized (DATABASE_OPEN_LOCK) {
            return super.getWritableDatabase();
        }
    }

    public Cursor getSurahList() {
        try {
            SQLiteDatabase db = this.getReadableDatabase();
            // Optimization: Selecting only necessary columns and using a faster query if possible.
            // If the database has a 'surah' table, it should be used instead. 
            // Assuming current structure based on getSurahList implementation.
            return db.rawQuery(
                    "SELECT surah_number, surah_name_ar, surah_name_en, surah_meaning_en, origin, total_verses " +
                            "FROM quran GROUP BY surah_number ORDER BY surah_number ASC",
                    null
            );
        } catch (Exception e) {
            return null;
        }
    }

    public Cursor getAyatsBySurah(int surahNo) {
        try {
            SQLiteDatabase db = this.getReadableDatabase();
            return db.rawQuery(
                    "SELECT * FROM quran WHERE surah_number = ? ORDER BY ayat_number ASC",
                    new String[]{String.valueOf(surahNo)}
            );
        } catch (Exception e) {
            return null;
        }
    }

    public Cursor searchSurahs(String query) {
        try {
            SQLiteDatabase db = this.getReadableDatabase();
            String sqlQuery = "SELECT surah_number, surah_name_ar, surah_name_en, surah_meaning_en, origin, total_verses " +
                    "FROM quran WHERE surah_name_en LIKE ? OR surah_name_ar LIKE ? " +
                    "GROUP BY surah_number ORDER BY surah_number ASC";
            return db.rawQuery(sqlQuery, new String[]{"%" + query + "%", "%" + query + "%"});
        } catch (Exception e) {
            return null;
        }
    }

    /** Search across Quran Arabic, English and Bengali fields. */
    public Cursor searchQuran(String query) {
        try {
            if (query == null || query.trim().isEmpty()) return null;
            SQLiteDatabase db = this.getReadableDatabase();
            return db.rawQuery(
                    "SELECT q.* FROM quran q " +
                            "WHERE q.surah_name_ar LIKE ? OR q.surah_name_en LIKE ? " +
                            "OR q.arabic_ayat LIKE ? OR q.pronunciation_en LIKE ? " +
                            "OR q.pronunciation_bn LIKE ? OR q.meaning_en LIKE ? " +
                            "OR q.meaning_bn LIKE ? " +
                            "ORDER BY q.surah_number, q.ayat_number LIMIT 300",
                    new String[]{"%" + query.trim() + "%", "%" + query.trim() + "%",
                            "%" + query.trim() + "%", "%" + query.trim() + "%",
                            "%" + query.trim() + "%", "%" + query.trim() + "%",
                            "%" + query.trim() + "%"}
            );
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public synchronized void close() {
        super.close();
    }

    public Cursor getHadithBooksSummary() {
        try {
            SQLiteDatabase db = this.getReadableDatabase();
            return db.rawQuery(
                    "SELECT book_id, book_name, COUNT(*) as total_hadith " +
                            "FROM hadith GROUP BY book_id ORDER BY book_id ASC", null);
        } catch (Exception e) {
            return null;
        }
    }

    public Cursor getChapterList(int bookId) {
        try {
            SQLiteDatabase db = this.getReadableDatabase();
            return db.rawQuery(
                    "SELECT title, MIN(hadith_number) as start, MAX(hadith_number) as end_no " +
                            "FROM hadith WHERE book_id = ? GROUP BY title ORDER BY MIN(id) ASC",
                    new String[]{String.valueOf(bookId)});
        } catch (Exception e) {
            return null;
        }
    }

    public Cursor getHadithsByChapter(int bookId, String chapterTitle) {
        try {
            SQLiteDatabase db = this.getReadableDatabase();
            return db.rawQuery(
                    "SELECT * FROM hadith WHERE book_id = ? AND title = ? ORDER BY CAST(hadith_number AS INTEGER) ASC",
                    new String[]{String.valueOf(bookId), chapterTitle});
        } catch (Exception e) {
            return null;
        }
    }

    /** Search over Bengali, Arabic, narrator, title and book name. */
    public Cursor searchHadith(String query) {
        return searchHadith(query, null);
    }

    /** Same search restricted to one hadith book when bookId is non-null. */
    public Cursor searchHadith(String query, Integer bookId) {
        try {
            if (query == null || query.trim().isEmpty()) {
                return null;
            }

            SQLiteDatabase db = this.getReadableDatabase();
            StringBuilder sql = new StringBuilder(
                    "SELECT h.* FROM hadith h " +
                    "WHERE (h.book_name LIKE ? OR h.title LIKE ? OR h.narrator LIKE ? " +
                    "OR h.bn LIKE ? OR h.ar LIKE ? OR h.arabic_search LIKE ?)"
            );
            if (bookId != null) {
                sql.append(" AND h.book_id = ?");
            }
            sql.append(" ORDER BY h.book_id, CAST(h.hadith_number AS INTEGER), h.id LIMIT 200");

            String pattern = "%" + query.trim() + "%";

            if (bookId == null) {
                return db.rawQuery(sql.toString(), new String[]{pattern, pattern, pattern,
                        pattern, pattern, pattern});
            }
            return db.rawQuery(sql.toString(), new String[]{pattern, pattern, pattern,
                    pattern, pattern, pattern, String.valueOf(bookId)});
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Returns a curated beautiful verse based on the day of the year.
     */
    public Cursor getDailyVerse() {
        try {
            SQLiteDatabase db = this.getReadableDatabase();
            
            // List of beautiful short verses (Surah, Ayat)
            int[][] dailyVerses = {
                {2, 186}, {2, 286}, {3, 139}, {3, 159}, {3, 160},
                {8, 30}, {9, 40}, {9, 129}, {13, 28}, {14, 7},
                {15, 49}, {20, 25}, {21, 87}, {29, 69}, {39, 53},
                {40, 60}, {55, 60}, {65, 3}, {93, 3}, {94, 5},
                {94, 6}, {103, 3}, {2, 152}, {2, 153}, {2, 255},
                {3, 191}, {7, 156}, {25, 74}, {27, 62}, {33, 3}
            };

            Calendar cal = Calendar.getInstance();
            int dayOfYear = cal.get(Calendar.DAY_OF_YEAR);
            int hourOfDay = cal.get(Calendar.HOUR_OF_DAY);
            
            // 3 updates per day: 0-7 (Morning), 8-15 (Day), 16-23 (Night)
            int timeSlot = hourOfDay / 8; 
            
            int seed = dayOfYear + (timeSlot * 31);
            int index = seed % dailyVerses.length;
            
            int surah = dailyVerses[index][0];
            int ayat = dailyVerses[index][1];

            return db.rawQuery(
                "SELECT * FROM quran WHERE surah_number = ? AND ayat_number = ? LIMIT 1",
                new String[]{String.valueOf(surah), String.valueOf(ayat)}
            );
        } catch (Exception e) {
            return null;
        }
    }
}
