package com.aroet.deenalislam.managers;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import com.aroet.deenalislam.database.ZakatDatabase;
import com.aroet.deenalislam.database.ZakatRecord;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ZakatHistoryManager {
    private final ZakatDatabase db;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public ZakatHistoryManager(Context context) {
        db = ZakatDatabase.getInstance(context);
    }

    public interface OnOperationCallback { void onSuccess(); void onError(String error); }
    public interface OnHistoryCallback { void onSuccess(List<ZakatRecord> records); void onError(String error); }
    public interface OnSingleRecordCallback { void onSuccess(ZakatRecord record); void onError(String error); }

    public void saveCalculation(ZakatRecord r, OnOperationCallback callback) {
        executor.execute(() -> {
            r.timestamp = System.currentTimeMillis();
            db.zakatDao().insert(r);
            if (callback != null) mainHandler.post(callback::onSuccess);
        });
    }

    public void getAllRecords(OnHistoryCallback callback) {
        executor.execute(() -> {
            List<ZakatRecord> list = db.zakatDao().getAll();
            mainHandler.post(() -> callback.onSuccess(list));
        });
    }

    public void getRecordById(int id, OnSingleRecordCallback callback) {
        executor.execute(() -> {
            ZakatRecord r = db.zakatDao().getById(id);
            mainHandler.post(() -> callback.onSuccess(r));
        });
    }

    public void deleteRecord(int id, OnOperationCallback callback) {
        executor.execute(() -> {
            ZakatRecord r = db.zakatDao().getById(id);
            if (r != null) db.zakatDao().delete(r);
            if (callback != null) mainHandler.post(callback::onSuccess);
        });
    }

    public void shutdown() {
        executor.shutdown();
    }
}
